package elrh.softman.gui.tab;

import atlantafx.base.layout.InputGroup;
import atlantafx.base.theme.Styles;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.tile.BoxScoreTile;
import elrh.softman.gui.tile.LineupTile;
import elrh.softman.gui.tile.MatchHeaderTile;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.logic.Result;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.Match;
import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.enums.PlayerPosition;
import java.util.ArrayList;
import java.util.List;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

public class MatchTab extends BorderPane {

    private static MatchTab INSTANCE;

    private final MatchHeaderTile matchHeaderTile;
    private final LineupTile awayLineup;
    private final LineupTile homeLineup;
    private final BoxScoreTile boxScore;
    private final TextArea matchOverview;

    private final Button simButton;
    private final Button simInningButton;
    private final Button playButton;
    private final Button pitchButton;
    private final Label liveState = new Label();

    private final VBox substitutionBar;
    private final ComboBox<SpotItem> spotCB = new ComboBox<>();
    private final ComboBox<PlayerInfo> replacementCB = new ComboBox<>();
    private final ComboBox<PlayerPosition> positionCB = new ComboBox<>();
    private final CheckBox returnFlexCB = new CheckBox("Return FLEX");
    private final Button substituteButton = new Button("Substitute");
    private final Button changePositionButton = new Button("Change position");
    private final Button dpForFlexButton = new Button("DP for FLEX");
    private final Label substitutionInfo = new Label();

    private Match match;
    private MatchSimulator sim;
    private Lineup managedLineup;
    private boolean controlsDisabled;

    private record SpotItem(int batOrder, PlayerRecord current, int dpSpot, boolean startedWithDP, boolean flexInDpSpot) {
        @Override
        public String toString() {
            if (batOrder == Lineup.FLEX_SPOT) {
                return current == null ? "FLEX. (vacant)" : String.format("FLEX. %s (%s)", current, current.getPosition());
            }
            var base = String.format("%d. %s (%s)", batOrder, current, current.getPosition());
            if (startedWithDP && batOrder == dpSpot) {
                if (flexInDpSpot) {
                    return base + " [FLEX in DP]";
                }
                if (current.getPosition() != PlayerPosition.DESIGNATED_PLAYER) {
                    return base + " [DP spot]";
                }
            }
            return base;
        }
    }

    public static MatchTab getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new MatchTab();
        }
        return INSTANCE;
    }

    private MatchTab() {
        setPadding(Space.S.insets());
        double gap = Space.S.getPx();

        matchHeaderTile = new MatchHeaderTile();
        BorderPane.setMargin(matchHeaderTile, new Insets(0, 0, gap, 0));
        super.setTop(matchHeaderTile);

        awayLineup = new LineupTile(true, false);
        awayLineup.setMaxHeight(Region.USE_PREF_SIZE);
        BorderPane.setMargin(awayLineup, new Insets(0, gap, 0, 0));
        super.setLeft(awayLineup);

        homeLineup = new LineupTile(true, false);
        homeLineup.setMaxHeight(Region.USE_PREF_SIZE);
        BorderPane.setMargin(homeLineup, new Insets(0, 0, 0, gap));
        super.setRight(homeLineup);

        boxScore = new BoxScoreTile();

        matchOverview = new TextArea();
        matchOverview.getStyleClass().add(Tokens.MONO);
        matchOverview.setEditable(false);

        pitchButton = new Button("Simulate pitch", Icons.of(Feather.PLAY));
        pitchButton.getStyleClass().add(Styles.ACCENT);
        pitchButton.setOnAction(e -> simulatePitch());

        playButton = new Button("Simulate PA", Icons.of(Feather.PLAY));
        playButton.setOnAction(e -> playMatch());

        simInningButton = new Button("Simulate inning", Icons.of(Feather.SKIP_FORWARD));
        simInningButton.setOnAction(e -> simulateInning());

        simButton = new Button("Simulate game", Icons.of(Feather.FAST_FORWARD));
        simButton.setOnAction(e -> simulateMatch());

        var refreshButton = Icons.button(Feather.REFRESH_CW, "Refresh");
        refreshButton.setOnAction(e -> refreshMatch());

        var buttonBar = Layouts.row(Space.S, new InputGroup(pitchButton, playButton, simInningButton, simButton), Layouts.spacer(), refreshButton);

        spotCB.setPromptText("Lineup spot");
        replacementCB.setPromptText("Substitute");
        positionCB.setPromptText("Position");
        returnFlexCB.setTooltip(new Tooltip("Enter substitute as DP and place FLEX back into spot 10 (10-player lineup)"));
        returnFlexCB.setVisible(false);
        returnFlexCB.setManaged(false);
        returnFlexCB.selectedProperty().addListener((ov, oldValue, newValue) -> updatePositionAndToggleOptions());

        spotCB.valueProperty().addListener((ov, oldValue, newValue) -> updateSubstitutionOptions());
        replacementCB.valueProperty().addListener((ov, oldValue, newValue) -> updatePositionAndToggleOptions());
        positionCB.valueProperty().addListener((ov, oldValue, newValue) -> updateSubstitutionButtons());

        substituteButton.setGraphic(Icons.of(Feather.USER_PLUS));
        substituteButton.setOnAction(e -> substitute());
        changePositionButton.setGraphic(Icons.of(Feather.MOVE));
        changePositionButton.setOnAction(e -> changePosition());
        dpForFlexButton.setGraphic(Icons.of(Feather.USER_MINUS));
        dpForFlexButton.setTooltip(new Tooltip("DP plays defense for FLEX — FLEX leaves the game and lineup drops to 9"));
        dpForFlexButton.setVisible(false);
        dpForFlexButton.setManaged(false);
        dpForFlexButton.setOnAction(e -> dpPlayDefenseForFlex());

        var selectorsRow = Layouts.row(Space.S, spotCB, replacementCB, positionCB, returnFlexCB);
        var actionsRow = Layouts.row(Space.S, substituteButton, changePositionButton, dpForFlexButton);
        substitutionBar = Layouts.column(Space.XS, selectorsRow, actionsRow);
        substitutionInfo.getStyleClass().add(Tokens.CAPTION);

        var controls = Cards.plain(Layouts.column(Space.S, buttonBar, new Separator(), substitutionBar, substitutionInfo));

        var playByPlay = Cards.titled("Play-by-play", matchOverview);

        super.setCenter(Layouts.column(Space.S, boxScore, liveState, Layouts.grow(playByPlay), controls));

    }

    public void setMatch(Match match) {
        // the live simulator is owned by the session, it holds the game state (inning, outs, runners)
        if (this.match != match || sim == null) {
            this.match = match;
            this.sim = Softman.getWorld().getLiveSimulator(match.getId());
            spotCB.setValue(null);
        }
        matchHeaderTile.setMatch(match);

        refreshMatch();
    }

    private void playMatch() {
        handleResult(Softman.getWorld().execute(new Command.PlayMatch(match.getId(), Command.PlayMatch.Scope.PLAY)));
    }

    private void simulatePitch() {
        handleResult(Softman.getWorld().execute(new Command.PlayMatch(match.getId(), Command.PlayMatch.Scope.PITCH)));
    }

    // during auto-simulation the substitution strategy settles the defense
    private void simulateMatch() {
        handleResult(Softman.getWorld().execute(new Command.PlayMatch(match.getId(), Command.PlayMatch.Scope.MATCH)));
    }

    private void simulateInning() {
        handleResult(Softman.getWorld().execute(new Command.PlayMatch(match.getId(), Command.PlayMatch.Scope.INNING)));
    }

    private void refreshMatch() {
        managedLineup = findManagedLineup();
        matchOverview.setText(match.getPlayByPlayText(Softman.getWorld()));

        // ensure text area scrolls down to appended text
        matchOverview.positionCaret(matchOverview.getLength());
        Platform.runLater(() -> matchOverview.setScrollTop(Double.MAX_VALUE));

        boxScore.loadBoxScore(match);

        if (match.getAwayLineup() != null) {
            awayLineup.fillLineup(match.getAwayLineup());
        } else {
            awayLineup.clear(GUIUtils.getMatchTeamName(match, true));
        }
        if (match.getHomeLineup() != null) {
            homeLineup.fillLineup(match.getHomeLineup());
        } else {
            homeLineup.clear(GUIUtils.getMatchTeamName(match, false));
        }

        boolean todayMatch = Softman.getWorld().isTodayMatch(match);
        boolean finishedMatch = match.isFinished();
        controlsDisabled = !todayMatch || finishedMatch;
        simButton.setDisable(controlsDisabled);
        simInningButton.setDisable(controlsDisabled);
        playButton.setDisable(controlsDisabled);
        pitchButton.setDisable(controlsDisabled);
        liveState.setText(match.isActive() ? String.format("%s %d | %d outs | %d-%d | 1B: %s | 2B: %s | 3B: %s",
            sim.isTop() ? "Top" : "Bottom", sim.getInning(), sim.getOuts(), sim.getBalls(), sim.getStrikes(),
            runnerName(sim.getBase1()), runnerName(sim.getBase2()), runnerName(sim.getBase3())) : "");

        refreshSubstitutions();

        ClubTab.getInstance().refreshSchedule();
    }

    private String runnerName(PlayerRecord runner) {
        return runner == null ? "-" : runner.toString();
    }

    private Lineup findManagedLineup() {
        var user = Softman.getWorld().getUser();
        var info = match.getMatchInfo();
        if (user.userManagesTeam(info.getAwayTeamId())) {
            return match.getAwayLineup();
        } else if (user.userManagesTeam(info.getHomeTeamId())) {
            return match.getHomeLineup();
        }
        return null;
    }

    private boolean userManagesMatch() {
        var user = Softman.getWorld().getUser();
        var info = match.getMatchInfo();
        return user.userManagesTeam(info.getAwayTeamId()) || user.userManagesTeam(info.getHomeTeamId());
    }

    private void refreshSubstitutions() {
        boolean enabled = managedLineup != null && match.isActive() && !controlsDisabled && !sim.isPlateAppearanceInProgress();
        substitutionBar.setDisable(!enabled);
        if (!enabled) {
            spotCB.setValue(null);
            spotCB.getItems().clear();
            dpForFlexButton.setVisible(false);
            dpForFlexButton.setManaged(false);
            returnFlexCB.setVisible(false);
            returnFlexCB.setManaged(false);
            substitutionInfo.setText(userManagesMatch() && match.isScheduled() ? "Substitutions are available once the game starts"
                : userManagesMatch() && match.isActive() && sim.isPlateAppearanceInProgress()
                    ? "Substitutions are available between plate appearances" : "");
            return;
        }

        boolean batting = sim.isBatting(managedLineup);
        int dpSpot = managedLineup.getDpSpot();
        boolean startedWithDP = managedLineup.startedWithDP();
        boolean flexInDpSpot = managedLineup.isFlexInDpSpot();

        dpForFlexButton.setVisible(startedWithDP);
        dpForFlexButton.setManaged(startedWithDP);
        dpForFlexButton.setDisable(batting || !managedLineup.canDpPlayDefenseForFlex());

        var selectedOrder = spotCB.getValue() != null ? spotCB.getValue().batOrder() : 0;
        var items = new ArrayList<SpotItem>();
        for (int i = 1; i <= Lineup.BATTING_SPOTS; i++) {
            var current = managedLineup.getCurrentBatter(i);
            if (current != null && (!batting || sim.getOffensiveRole(managedLineup, i) != null)) {
                items.add(new SpotItem(i, current, dpSpot, startedWithDP, flexInDpSpot));
            }
        }
        if (!batting) {
            if (managedLineup.isFlexActive()) {
                items.add(new SpotItem(Lineup.FLEX_SPOT, managedLineup.getCurrentBatter(Lineup.FLEX_SPOT), dpSpot, startedWithDP, flexInDpSpot));
            } else if (startedWithDP && !flexInDpSpot) {
                // 3.2.4(b)(iv): vacant FLEX spot can be re-filled on defense to revert to 10 players
                items.add(new SpotItem(Lineup.FLEX_SPOT, null, dpSpot, startedWithDP, flexInDpSpot));
            }
        }
        spotCB.getItems().setAll(items);
        spotCB.setValue(items.stream().filter(item -> item.batOrder() == selectedOrder).findFirst().orElse(null));
        updateSubstitutionOptions();

        var prefix = "";
        if (startedWithDP) {
            prefix = managedLineup.isFlexActive() ? "[10 players] "
                : flexInDpSpot ? "[9 players — FLEX in DP spot] "
                : "[9 players — FLEX out] ";
        }
        if (batting) {
            substitutionInfo.setText(prefix + "On offense: replace the upcoming batter (PH) or a runner (PR)");
        } else {
            var check = sim.checkDefense(managedLineup);
            substitutionInfo.setText(check.ok()
                ? prefix + "On defense: substitute players or change their positions"
                : prefix + "Defense not ready: " + check.message());
        }
    }

    private void updateSubstitutionOptions() {
        var item = spotCB.getValue();
        if (item == null || managedLineup == null) {
            replacementCB.setValue(null);
            replacementCB.getItems().clear();
            replacementCB.setDisable(true);
            positionCB.setValue(null);
            positionCB.getItems().clear();
            positionCB.setDisable(true);
            returnFlexCB.setVisible(false);
            returnFlexCB.setManaged(false);
            updateSubstitutionButtons();
            return;
        }

        boolean batting = sim.isBatting(managedLineup);
        var replacements = managedLineup.getAvailableReplacements(item.batOrder(), batting);
        replacementCB.setValue(null);
        replacementCB.getItems().setAll(replacements);
        replacementCB.setDisable(replacements.isEmpty());
        // default to returning FLEX to spot 10 when opening the DP spot while FLEX is batting there
        returnFlexCB.setSelected(true);
        updatePositionAndToggleOptions();
    }

    private void updatePositionAndToggleOptions() {
        var item = spotCB.getValue();
        if (item == null || managedLineup == null) {
            positionCB.getItems().clear();
            returnFlexCB.setVisible(false);
            returnFlexCB.setManaged(false);
            updateSubstitutionButtons();
            return;
        }

        boolean batting = sim.isBatting(managedLineup);
        var replacement = replacementCB.getValue();
        int dpSpot = managedLineup.getDpSpot();
        boolean isDpSpot = managedLineup.startedWithDP() && item.batOrder() == dpSpot;

        returnFlexCB.setVisible(false);
        returnFlexCB.setManaged(false);

        if (batting) {
            var role = sim.getOffensiveRole(managedLineup, item.batOrder());
            if (isDpSpot && managedLineup.isFlexActive() && managedLineup.isCurrentFlex(replacement)) {
                var flexPos = managedLineup.getCurrentBatter(Lineup.FLEX_SPOT).getPosition();
                positionCB.getItems().setAll(flexPos);
                positionCB.setValue(flexPos);
            } else if (isDpSpot && managedLineup.isFlexInDpSpot() && role != null) {
                returnFlexCB.setVisible(true);
                returnFlexCB.setManaged(true);
                if (replacement != null && managedLineup.isStartingDp(replacement)) {
                    returnFlexCB.setSelected(true);
                    returnFlexCB.setDisable(true);
                } else if (replacement != null && managedLineup.isStartingFlex(replacement)) {
                    returnFlexCB.setSelected(false);
                    returnFlexCB.setDisable(true);
                } else {
                    returnFlexCB.setDisable(false);
                }
                var shown = returnFlexCB.isSelected() ? PlayerPosition.DESIGNATED_PLAYER : role;
                positionCB.getItems().setAll(shown);
                positionCB.setValue(shown);
            } else {
                positionCB.getItems().setAll(role != null ? List.of(role) : List.of());
                positionCB.setValue(role);
            }
            positionCB.setDisable(true);
        } else {
            var previousPos = positionCB.getValue();
            List<PlayerPosition> allowed;
            if (isDpSpot && managedLineup.isFlexInDpSpot() && replacement != null) {
                if (managedLineup.isStartingDp(replacement)) {
                    allowed = List.of(PlayerPosition.DESIGNATED_PLAYER);
                } else if (managedLineup.canEnterAsDp(replacement)) {
                    allowed = PlayerPosition.getAvailablePositions(true, false);
                } else {
                    allowed = managedLineup.getDefensivePositions(item.batOrder());
                }
            } else {
                allowed = managedLineup.getDefensivePositions(item.batOrder());
            }
            positionCB.getItems().setAll(allowed);
            if (previousPos != null && allowed.contains(previousPos)) {
                positionCB.setValue(previousPos);
            } else if (isDpSpot && managedLineup.isFlexInDpSpot() && replacement != null && managedLineup.canEnterAsDp(replacement)) {
                positionCB.setValue(PlayerPosition.DESIGNATED_PLAYER);
            } else if (item.current() != null && allowed.contains(item.current().getPosition())) {
                positionCB.setValue(item.current().getPosition());
            } else {
                positionCB.setValue(null);
            }
            positionCB.setDisable(false);
        }
        updateSubstitutionButtons();
    }

    private void updateSubstitutionButtons() {
        var item = spotCB.getValue();
        var position = positionCB.getValue();
        boolean batting = managedLineup != null && sim.isBatting(managedLineup);
        substituteButton.setDisable(item == null || replacementCB.getValue() == null || position == null);
        changePositionButton.setDisable(item == null || item.current() == null || batting || position == null
            || position == item.current().getPosition()
            || !managedLineup.getDefensivePositions(item.batOrder()).contains(position));
    }

    private void substitute() {
        var item = spotCB.getValue();
        if (item != null && managedLineup != null) {
            var teamId = managedLineup.getLineupInfo().getTeamId();
            boolean batting = sim.isBatting(managedLineup);
            boolean returnFlex = managedLineup.isFlexInDpSpot() && item.batOrder() == managedLineup.getDpSpot()
                && (batting ? returnFlexCB.isSelected() : positionCB.getValue() == PlayerPosition.DESIGNATED_PLAYER);
            handleResult(Softman.getWorld().execute(new Command.Substitute(match.getId(), teamId, item.batOrder(),
                replacementCB.getValue(), positionCB.getValue(), returnFlex)));
        }
    }

    private void changePosition() {
        var item = spotCB.getValue();
        if (item != null && managedLineup != null) {
            var teamId = managedLineup.getLineupInfo().getTeamId();
            handleResult(Softman.getWorld().execute(new Command.ChangePosition(match.getId(), teamId, item.batOrder(),
                positionCB.getValue())));
        }
    }

    private void dpPlayDefenseForFlex() {
        if (managedLineup != null) {
            var teamId = managedLineup.getLineupInfo().getTeamId();
            handleResult(Softman.getWorld().execute(new Command.DpPlayDefenseForFlex(match.getId(), teamId)));
        }
    }

    private void handleResult(Result result) {
        if (!result.ok()) {
            InfoUtils.showMessage(result.message());
        }
        refreshMatch();
    }
}
