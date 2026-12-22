package elrh.softman.gui.tile;

import atlantafx.base.theme.Styles;
import elrh.softman.Softman;
import elrh.softman.gui.frame.ContentFrame;
import elrh.softman.gui.frame.ContentFrame.Screen;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Images;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.tab.ClubTab;
import elrh.softman.gui.tab.MatchTab;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.core.Match;
import elrh.softman.logic.core.stats.BoxScore;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.feather.Feather;

public class ScheduleRowTile extends HBox {

    private final ImageView awayImage = Images.rounded(2.5);
    private final ImageView homeImage = Images.rounded(2.5);
    private final Label awayLabel = new Label();
    private final Label homeLabel = new Label();
    private final Label titleLabel = new Label("Match");
    private final Label detailLabel = new Label();

    private final Button simButton = Icons.button(Feather.ZAP, "Simulate match");
    private final Button playButton = Icons.button(Feather.PLAY, "Play match");

    private Match match;

    public ScheduleRowTile() {
        super(Space.M.getPx());
        getStyleClass().add(Tokens.LIST_ROW);
        setAlignment(Pos.CENTER_LEFT);

        awayLabel.getStyleClass().add(Styles.TEXT_BOLD);
        homeLabel.getStyleClass().add(Styles.TEXT_BOLD);
        titleLabel.getStyleClass().add(Tokens.TITLE);
        detailLabel.getStyleClass().add(Tokens.CAPTION);

        var away = Layouts.row(Space.S, awayImage, awayLabel);
        var home = Layouts.row(Space.S, homeLabel, homeImage);
        home.setAlignment(Pos.CENTER_RIGHT);
        // zero pref width + grow on both sides keeps the score centred
        for (var side : new HBox[] {away, home}) {
            Layouts.grow(side);
            side.setPrefWidth(0);
        }

        var center = Layouts.column(Space.XS, titleLabel, detailLabel);
        center.setAlignment(Pos.CENTER);
        center.setMinWidth(Layouts.em(8));

        simButton.setOnAction(e -> simulateMatch());
        playButton.setOnAction(e -> playMatch(match));
        var viewButton = Icons.button(Feather.EYE, "View match");
        viewButton.setOnAction(e -> viewMatch(match));

        getChildren().addAll(away, center, home, Layouts.row(Space.XS, simButton, playButton, viewButton));
    }

    public void setMatch(Match match) {
        this.match = match;
        refreshMatch();
    }

    public void refreshMatch() {
        if (match != null) {
            var world = Softman.getWorld();
            boolean todayMatch = world.isTodayMatch(match);
            simButton.setDisable(!todayMatch);
            playButton.setDisable(!todayMatch);

            Images.setScaledImage(awayImage, GUIUtils.getMatchTeamLogo(match, true));
            awayLabel.setText(GUIUtils.getMatchTeamName(match, true));

            Images.setScaledImage(homeImage, GUIUtils.getMatchTeamLogo(match, false));
            homeLabel.setText(GUIUtils.getMatchTeamName(match, false));

            switch (match.getMatchInfo().getStatus()) {
                case SCHEDULED -> {
                    titleLabel.setText("@");
                    detailLabel.setText(match.getMatchInfo().getStadium());
                }
                case ACTIVE -> {
                    titleLabel.setText("LIVE");
                    detailLabel.setText(match.getMatchInfo().getStadium());
                }
                case FINISHED -> {
                    BoxScore score = match.getBoxScore();
                    titleLabel.setText(score.getTotalPoints(true) + " : " + score.getTotalPoints(false));
                    detailLabel.setText("Final, " + score.getInnings() + " inn");
                    simButton.setDisable(true);
                    playButton.setDisable(true);
                }
            }
        }
    }

    private void simulateMatch() {
        var result = Softman.getWorld().execute(new Command.PlayMatch(match.getId(), Command.PlayMatch.Scope.MATCH));
        if (!result.ok()) {
            InfoUtils.showMessage(result.message());
        }
        ClubTab.getInstance().refreshSchedule();
    }

    static void playMatch(Match match) {
        var result = Softman.getWorld().execute(new Command.StartMatch(match.getId()));
        if (!result.ok()) {
            InfoUtils.showMessage(result.message());
            return;
        }
        viewMatch(match);
    }

    static void viewMatch(Match match) {
        MatchTab.getInstance().setMatch(match);
        ContentFrame.getInstance().switchTo(Screen.MATCH);
    }

}
