package elrh.softman.gui.tile;

import atlantafx.base.controls.Card;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.core.Match;
import elrh.softman.logic.core.Team;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javafx.geometry.HPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

/**
 * Month view of the current season for the focused team, weeks starting on Monday.
 * Free days are plain; matches are coloured by home or away and show the opponent; a click selects a day,
 * which can then get a training or have it cancelled via the buttons below the grid.
 */
public class MonthCalendarTile extends Card {

    private final Label monthLabel = new Label();
    private final Button prevButton = Icons.button(Feather.CHEVRON_LEFT, "Previous month");
    private final Button nextButton = Icons.button(Feather.CHEVRON_RIGHT, "Next month");
    private final Button scheduleButton = new Button("Schedule training", Icons.of(Feather.PLUS));
    private final Button cancelButton = new Button("Cancel training", Icons.of(Feather.X));
    private final GridPane grid = new GridPane();
    private final Map<LocalDate, Node> dayCells = new HashMap<>();

    private Long teamId;
    private int month;
    private LocalDate selectedDay;

    public MonthCalendarTile() {
        monthLabel.getStyleClass().add(Tokens.CARD_TITLE);
        prevButton.setOnAction(e -> shiftMonth(-1));
        nextButton.setOnAction(e -> shiftMonth(1));
        scheduleButton.setOnAction(e -> changeTraining(true));
        cancelButton.setOnAction(e -> changeTraining(false));
        month = Softman.getWorld().getClock().getCurrentDate().getMonthValue();

        setHeader(Layouts.row(Space.S, Cards.title("Calendar"), Layouts.spacer(),
            prevButton, monthLabel, nextButton));

        var body = new VBox(Space.S.getPx(), grid, Layouts.row(Space.S, scheduleButton, cancelButton));
        setBody(body);
        grid.setHgap(Space.XS.getPx());
        grid.setVgap(Space.XS.getPx());
        grid.widthProperty().addListener((obs, oldWidth, newWidth) -> sizeRows());
        for (int i = 0; i < 7; i++) {
            var column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 7);
            column.setHgrow(Priority.ALWAYS);
            column.setHalignment(HPos.CENTER);
            grid.getColumnConstraints().add(column);
        }
    }

    /**
     * Fixes the height of the week rows to two thirds of the day cell width, so the calendar keeps its shape
     * without depending on grid height-for-width passes. The header row (row 0) keeps its natural height.
     */
    private void sizeRows() {
        var cellWidth = (grid.getWidth() - Space.XS.getPx() * 6) / 7;
        var height = Math.max(0, cellWidth * 2.0 / 3);
        var constraints = grid.getRowConstraints();
        for (int i = 1; i < constraints.size(); i++) {
            constraints.get(i).setMinHeight(height);
            constraints.get(i).setPrefHeight(height);
            constraints.get(i).setMaxHeight(height);
        }
        // the grid is laid out inside its parent's pass; ask the parent to place the buttons again below the new rows
        grid.getParent().requestLayout();
    }

    /**
     * Shows the calendar of the given team; a null team shows only the empty calendar.
     *
     * @param team team whose matches and trainings are displayed
     */
    public void setTeam(Team team) {
        teamId = team != null ? team.getId() : null;
        selectedDay = null;
        refresh();
    }

    /** Jumps to the current month after the day advanced; the selection is dropped with it. */
    public void focusCurrentMonth() {
        month = Softman.getWorld().getClock().getCurrentDate().getMonthValue();
        selectedDay = null;
        refresh();
    }

    /** Redraws the current month from the world state, e.g. after the day advanced or a training changed. */
    public void refresh() {
        var world = Softman.getWorld();
        var today = world.getClock().getCurrentDate();
        var year = world.getClock().getYear();
        var first = LocalDate.of(year, month, 1);
        monthLabel.setText(Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + year);
        prevButton.setDisable(month == 1);
        nextButton.setDisable(month == 12);

        var matches = teamMatchesByDay(year);
        var trainings = teamId != null ? world.getTrainingDays(teamId) : Set.<LocalDate>of();
        updateButtons();
        grid.getChildren().clear();
        grid.getRowConstraints().clear();
        dayCells.clear();
        for (var day : DayOfWeek.values()) {
            var label = new Label(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()));
            label.getStyleClass().addAll(Tokens.CAPTION, Tokens.CAL_WEEKDAY);
            grid.add(label, day.getValue() - 1, 0);
        }
        var rows = (first.getDayOfWeek().getValue() - 1 + first.lengthOfMonth() + 6) / 7;
        for (int i = 0; i <= rows; i++) {
            grid.getRowConstraints().add(new RowConstraints());
        }
        sizeRows();

        for (int i = 0; i < first.lengthOfMonth(); i++) {
            var date = first.plusDays(i);
            var index = first.getDayOfWeek().getValue() - 1 + i;
            var cell = dayCell(date, today, matches.get(date), trainings.contains(date));
            dayCells.put(date, cell);
            grid.add(cell, index % 7, index / 7 + 1);
        }
    }

    private Map<LocalDate, Match> teamMatchesByDay(int year) {
        var result = new HashMap<LocalDate, Match>();
        if (teamId == null) {
            return result;
        }
        Softman.getWorld().getMatchesForTeam(teamId).stream()
            .filter(m -> m.getMatchInfo().getMatchDay() != null && m.getMatchInfo().getMatchDay().getYear() == year)
            .forEach(m -> result.putIfAbsent(m.getMatchInfo().getMatchDay(), m));
        return result;
    }

    private javafx.scene.Node dayCell(LocalDate date, LocalDate today, Match match, boolean training) {
        var cell = new VBox(new Label(String.valueOf(date.getDayOfMonth())));
        cell.setMaxWidth(Double.MAX_VALUE);
        cell.getStyleClass().add(Tokens.CAL_CELL);
        if (date.isBefore(today)) {
            cell.getStyleClass().add(Tokens.CAL_PAST);
        }
        if (date.equals(today)) {
            cell.getStyleClass().add(Tokens.CAL_TODAY);
        }
        if (match != null) {
            var home = teamId.equals(match.getMatchInfo().getHomeTeamId());
            cell.getStyleClass().add(home ? Tokens.CAL_HOME : Tokens.CAL_AWAY);
            cell.getChildren().add(opponentLogo(match, home));
        }
        if (training) {
            cell.getStyleClass().add(Tokens.CAL_TRAINING);
            cell.getChildren().add(caption("Training"));
        }
        if (teamId != null) {
            cell.getStyleClass().add(Tokens.CAL_CLICKABLE);
            cell.setOnMouseClicked(e -> selectDay(date));
        }
        if (date.equals(selectedDay)) {
            cell.getStyleClass().add(Tokens.CAL_SELECTED);
        }
        return cell;
    }

    // a home team's opponent is the away side of the match, and vice versa; the name shows on hover
    private FitImage opponentLogo(Match match, boolean home) {
        var logo = new FitImage(GUIUtils.getMatchTeamLogo(match, home),
            GUIUtils.getMatchTeamName(match, home));
        VBox.setVgrow(logo, Priority.ALWAYS);
        return logo;
    }

    /** Image scaled to fit, and centred, in the space the parent gives it; it requests no space itself. */
    private static final class FitImage extends Region {

        private final ImageView view = new ImageView();
        private final String source;
        private final Image original;

        FitImage(String source, String name) {
            this.source = source;
            original = GUIUtils.getImageOrDefault(source);
            view.setSmooth(true);
            // hidden until sized, so the natural image size never flashes before the first layout pass
            view.setVisible(false);
            getChildren().add(view);
            Tooltip.install(this, new Tooltip(name));
        }

        @Override
        protected double computeMinWidth(double height) {
            return 0;
        }

        @Override
        protected double computeMinHeight(double width) {
            return 0;
        }

        @Override
        protected double computePrefWidth(double height) {
            return 0;
        }

        @Override
        protected double computePrefHeight(double width) {
            return 0;
        }

        @Override
        protected void layoutChildren() {
            if (original.getWidth() <= 0 || original.getHeight() <= 0 || getWidth() <= 0 || getHeight() <= 0) {
                view.setVisible(false);
                return;
            }
            var ratio = Math.min(getWidth() / original.getWidth(), getHeight() / original.getHeight());
            var width = original.getWidth() * ratio;
            var height = original.getHeight() * ratio;
            view.setImage(GUIUtils.getImageOrDefault(source, width, height));
            view.setFitWidth(width);
            view.setFitHeight(height);
            view.resizeRelocate((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
            view.setVisible(true);
        }
    }

    private Label caption(String text) {
        var label = new Label(text);
        label.getStyleClass().add(Tokens.CAPTION);
        return label;
    }

    private void selectDay(LocalDate date) {
        var previous = selectedDay != null ? dayCells.get(selectedDay) : null;
        if (previous != null) {
            previous.getStyleClass().remove(Tokens.CAL_SELECTED);
        }
        selectedDay = date;
        dayCells.get(date).getStyleClass().add(Tokens.CAL_SELECTED);
        updateButtons();
    }

    private void updateButtons() {
        var world = Softman.getWorld();
        var today = world.getClock().getCurrentDate();
        var matches = teamMatchesByDay(world.getClock().getYear());
        var trainings = teamId != null ? world.getTrainingDays(teamId) : Set.<LocalDate>of();
        var editable = teamId != null && selectedDay != null && !selectedDay.isBefore(today);
        var scheduled = selectedDay != null && trainings.contains(selectedDay);
        var matchDay = selectedDay != null && matches.containsKey(selectedDay);
        scheduleButton.setDisable(!editable || scheduled || matchDay);
        cancelButton.setDisable(!editable || !scheduled);
    }

    private void changeTraining(boolean schedule) {
        if (teamId == null || selectedDay == null) {
            return;
        }
        var command = schedule
            ? new Command.ScheduleTraining(teamId, selectedDay)
            : new Command.CancelTraining(teamId, selectedDay);
        var result = Softman.getWorld().execute(command);
        if (!result.ok()) {
            InfoUtils.showMessage(result.message());
        }
        refresh();
    }

    private void shiftMonth(int delta) {
        month += delta;
        selectedDay = null;
        refresh();
    }
}
