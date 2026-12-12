package elrh.softman.gui;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import elrh.softman.Softman;
import elrh.softman.gui.frame.ActionFrame;
import elrh.softman.gui.frame.ContentFrame;
import elrh.softman.gui.frame.ContentFrame.Screen;
import elrh.softman.gui.frame.FocusFrame;
import elrh.softman.gui.frame.MenuFrame;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Images;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Ratings;
import elrh.softman.gui.kit.Tables;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.tab.LineupTab;
import elrh.softman.gui.tab.PlayerTab;
import elrh.softman.gui.tile.BoxScoreTile;
import elrh.softman.gui.tile.CalendarTile;
import elrh.softman.gui.tile.ClubInfoTile;
import elrh.softman.gui.tile.DefenseTile;
import elrh.softman.gui.tile.LineupRowTile;
import elrh.softman.gui.tile.LineupTile;
import elrh.softman.gui.tile.MatchHeaderTile;
import elrh.softman.gui.tile.PlayerAttributesTile;
import elrh.softman.gui.tile.PlayerInfoTile;
import elrh.softman.gui.tile.ScheduleRowTile;
import elrh.softman.gui.utils.FormatUtils;
import elrh.softman.logic.World;
import elrh.softman.utils.Constants;
import elrh.softman.utils.factory.AssociationFactory;
import java.util.HashMap;
import java.util.Map;
import java.util.prefs.AbstractPreferences;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuBar;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kordamp.ikonli.feather.Feather;
import org.testfx.api.FxRobot;
import org.testfx.api.FxToolkit;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

@ExtendWith(ApplicationExtension.class)
class GuiSmokeTest {

    @BeforeAll
    static void setUpWorld() {
        // isolate tests from the user's real OS preferences
        Softman.setPreferences(new InMemoryPreferences());

        var world = new World();
        AssociationFactory.populateAssociation(world);
        world.advanceTo(world.getClock().getNextDate());
        Softman.setWorld(world);
    }

    @Start
    void start(Stage stage) {
        // MainLayout is a singleton and a node can be the root of one scene only
        var scene = MainLayout.getInstance().getScene();
        if (scene == null) {
            scene = new Scene(MainLayout.getInstance(), 1280, 800);
            Softman.applyTheme(scene);
            MainLayout.getInstance().setUp();
        }
        stage.setScene(scene);
        stage.show();
    }

    @Test
    void mainLayoutHasAllTabs() {
        assertThat(ContentFrame.getInstance().getTabs().size(), is(Screen.values().length));
    }

    @Test
    void switchToSelectsScreenTab() throws Throwable {
        var frame = ContentFrame.getInstance();
        for (var screen : Screen.values()) {
            FxToolkit.setupFixture(() -> frame.switchTo(screen));
            assertThat(frame.getSelectionModel().getSelectedItem().getText(), is(screen.getTitle()));
        }
        WaitForAsyncUtils.checkException();
    }

    @Test
    void everyTabRendersWhenSelected() throws Throwable {
        var tabs = ContentFrame.getInstance();
        for (int i = 0; i < tabs.getTabs().size(); i++) {
            final int index = i;
            FxToolkit.setupFixture(() -> {
                tabs.getSelectionModel().select(index);
                tabs.getScene().getRoot().applyCss();
                tabs.getScene().getRoot().layout();
            });
        }
        WaitForAsyncUtils.checkException();
    }

    @Test
    void allTilesConstructAndLoad() throws Throwable {
        var world = Softman.getWorld();
        var club = world.getClubs(true).getFirst();
        var league = world.getLeagues(Constants.START_YEAR).getFirst();
        var match = world.getAllMatches().getFirst();
        var player = world.getPlayers(true).getFirst().getPlayerInfo();

        var holder = new VBox();
        FxToolkit.setupFixture(() -> {
            var clubInfo = new ClubInfoTile();
            clubInfo.reload(club);

            var calendar = new CalendarTile();
            calendar.setDailySchedule(league.getId());

            var boxScore = new BoxScoreTile();
            boxScore.loadBoxScore(match);

            var header = new MatchHeaderTile();
            header.setMatch(match);

            var scheduleRow = new ScheduleRowTile();
            scheduleRow.setMatch(match);

            var lineup = new LineupTile(true);
            lineup.fillLineup(club.getTeams().getFirst().getDefaultLineup());
            var lineupRow = new LineupRowTile(lineup, 1, true);

            var playerInfo = new PlayerInfoTile(true);
            playerInfo.reload(player);
            var playerBrief = new PlayerInfoTile(false);
            playerBrief.reload(player);

            var attributes = new PlayerAttributesTile();
            attributes.reload(player.getAttributes());

            holder.getChildren().addAll(clubInfo, calendar, boxScore, header, scheduleRow,
                lineup, lineupRow, playerInfo, playerBrief, attributes, new DefenseTile());
            new Scene(holder).getRoot().applyCss();
            holder.layout();
        });
        WaitForAsyncUtils.checkException();
        assertThat(holder.getChildren(), is(not(empty())));
    }

    @Test
    void kitComponentsConstruct() throws Throwable {
        var holder = new VBox();
        var rating = Ratings.bar("Batting");
        FxToolkit.setupFixture(() -> {
            rating.setValue(85);
            var table = Tables.<String>table();
            table.getColumns().add(Tables.column("Name", (String s) -> s).width(10).build());
            table.getColumns().add(Tables.column("Length", String::length).numeric().build());
            table.getColumns().add(Tables.column("Rating", (String s) -> s.length() * 20).rating().build());
            table.getItems().addAll("Alpha", "Beta");
            Tables.fitRows(table);

            holder.getChildren().addAll(
                Images.rounded(2),
                Cards.titled("Card", Layouts.row(Space.S, Icons.of(Feather.STAR), Layouts.spacer(), Icons.button(Feather.X, "Close"))),
                Ratings.group("Offense", rating, Ratings.bar("Power")),
                table);
            var scene = new Scene(holder);
            Softman.applyTheme(scene);
            scene.getRoot().applyCss();
            holder.layout();
        });
        WaitForAsyncUtils.checkException();
        assertThat(rating.lookup("." + Tokens.RATING_ELITE), is(not(nullValue())));
    }

    @Test
    void darkThemeRendersEveryTab() throws Throwable {
        var tabs = ContentFrame.getInstance();
        try {
            FxToolkit.setupFixture(() -> Softman.setDarkTheme(true));
            assertThat(Softman.isDarkTheme(), is(true));
            for (var screen : Screen.values()) {
                FxToolkit.setupFixture(() -> {
                    tabs.switchTo(screen);
                    tabs.getScene().getRoot().applyCss();
                    tabs.getScene().getRoot().layout();
                });
            }
            WaitForAsyncUtils.checkException();
        } finally {
            FxToolkit.setupFixture(() -> Softman.setDarkTheme(false));
        }
    }

    @Test
    void themePreferenceDefaultsToLightAndPersistsChoice() throws Throwable {
        var prefs = new InMemoryPreferences();
        try {
            Softman.setPreferences(prefs);
            assertThat(Softman.isDarkTheme(), is(false));

            FxToolkit.setupFixture(() -> Softman.setDarkTheme(true));
            Softman.setPreferences(prefs);
            assertThat(Softman.isDarkTheme(), is(true));

            FxToolkit.setupFixture(() -> Softman.setDarkTheme(false));
            Softman.setPreferences(prefs);
            assertThat(Softman.isDarkTheme(), is(false));
            WaitForAsyncUtils.checkException();
        } finally {
            Softman.setPreferences(new InMemoryPreferences());
            FxToolkit.setupFixture(() -> Softman.setDarkTheme(false));
        }
    }

    @Test
    void settingsMenuTogglesThemeLabel() throws Throwable {
        var menuBar = MenuFrame.getInstance().getChildren().stream()
            .filter(MenuBar.class::isInstance)
            .map(MenuBar.class::cast)
            .findFirst()
            .orElseThrow();
        var settingsMenu = menuBar.getMenus().stream()
            .filter(m -> "Settings".equals(m.getText()))
            .findFirst()
            .orElseThrow();
        var themeToggle = settingsMenu.getItems().getFirst();

        try {
            assertThat(Softman.isDarkTheme(), is(false));
            assertThat(themeToggle.getText(), is("Dark Theme"));

            FxToolkit.setupFixture(themeToggle::fire);
            assertThat(Softman.isDarkTheme(), is(true));
            assertThat(themeToggle.getText(), is("Light Theme"));

            FxToolkit.setupFixture(themeToggle::fire);
            assertThat(Softman.isDarkTheme(), is(false));
            assertThat(themeToggle.getText(), is("Dark Theme"));
            WaitForAsyncUtils.checkException();
        } finally {
            if (Softman.isDarkTheme()) {
                FxToolkit.setupFixture(themeToggle::fire);
            }
        }
    }

    @Test
    void teamListenersHandleNullFocus() throws Throwable {
        var team = Softman.getWorld().getUser().getFocusedTeam();
        try {
            FxToolkit.setupFixture(() -> {
                PlayerTab.getInstance().focusedTeamChanged(null);
                LineupTab.getInstance().focusedTeamChanged(null);
            });
            WaitForAsyncUtils.checkException();
        } finally {
            FxToolkit.setupFixture(() -> {
                PlayerTab.getInstance().focusedTeamChanged(team);
                LineupTab.getInstance().focusedTeamChanged(team);
            });
        }
    }

    @Test
    void setUpRefreshesFramesAfterNewGame() throws Throwable {
        var oldWorld = Softman.getWorld();
        var oldClub = oldWorld.getUser().getFocusedClub();

        FxToolkit.setupFixture(() -> {
            ContentFrame.getInstance().switchTo(Screen.TEAM);
            Softman.newGame();
        });
        WaitForAsyncUtils.checkException();

        var newWorld = Softman.getWorld();
        var newClub = newWorld.getUser().getFocusedClub();
        var newTeam = newWorld.getUser().getFocusedTeam();
        assertThat(newWorld, is(not(oldWorld)));
        assertThat(newClub, is(not(oldClub)));

        var combos = FocusFrame.getInstance().getChildren().stream()
            .filter(ComboBox.class::isInstance)
            .map(ComboBox.class::cast)
            .toList();
        assertThat(combos.get(0).getValue(), is(newClub));
        assertThat(combos.get(1).getValue(), is(newTeam));

        var expectedDate = newWorld.getClock().getCurrentDate().format(FormatUtils.DF);
        var dateDisplayed = ActionFrame.getInstance().getChildren().stream()
            .filter(Label.class::isInstance)
            .map(Label.class::cast)
            .anyMatch(label -> expectedDate.equals(label.getText()));
        assertThat(dateDisplayed, is(true));
        assertThat(ContentFrame.getInstance().getSelectionModel().getSelectedItem().getText(), is(Screen.CLUB.getTitle()));
    }

    @Test
    void flexRowLabeledAndReadOnlyStaysDisabled() throws Throwable {
        var world = Softman.getWorld();
        var team = world.getUser().getFocusedTeam();
        var nonDpLineup = new elrh.softman.logic.core.Lineup(team.getId(), team.getName(),
            team.getTeamInfo().getClubInfo().getShortName(), team.getLogo());
        var fielding = elrh.softman.logic.enums.PlayerPosition.getAvailablePositions(false, false);
        for (int i = 0; i < fielding.size(); i++) {
            nonDpLineup.initPositionPlayer(i + 1,
                new elrh.softman.logic.core.data.PlayerRecord(team.getPlayers().get(i), fielding.get(i)));
        }

        var tile = new LineupTile(true);
        FxToolkit.setupFixture(() -> {
            tile.fillLineup(nonDpLineup);
            var holder = new VBox(tile);
            var scene = new Scene(holder);
            Softman.applyTheme(scene);
            scene.getRoot().applyCss();
            holder.layout();
        });
        WaitForAsyncUtils.checkException();

        var flexLabelFound = tile.lookupAll(".label").stream()
            .filter(Label.class::isInstance)
            .map(Label.class::cast)
            .anyMatch(label -> "FLEX".equals(label.getText()));
        assertThat(flexLabelFound, is(true));

        var combos = tile.lookupAll(".combo-box");
        assertThat(combos, is(not(empty())));
        assertThat(combos.stream().allMatch(javafx.scene.Node::isDisabled), is(true));
    }

    @Test
    void readOnlyLineupDisplaysInGamePositions() throws Throwable {
        var world = Softman.getWorld();
        var team = world.getUser().getFocusedTeam();
        var lineup = new elrh.softman.logic.core.Lineup(team.getId(), team.getName(),
            team.getTeamInfo().getClubInfo().getShortName(), team.getLogo());
        var fielding = elrh.softman.logic.enums.PlayerPosition.getAvailablePositions(false, false);
        lineup.initPositionPlayer(1, new elrh.softman.logic.core.data.PlayerRecord(
            team.getPlayers().get(0), elrh.softman.logic.enums.PlayerPosition.DESIGNATED_PLAYER));
        for (int i = 2; i <= elrh.softman.logic.core.Lineup.BATTING_SPOTS; i++) {
            lineup.initPositionPlayer(i, new elrh.softman.logic.core.data.PlayerRecord(
                team.getPlayers().get(i - 1), fielding.get(i - 2)));
        }
        lineup.initPositionPlayer(elrh.softman.logic.core.Lineup.FLEX_SPOT,
            new elrh.softman.logic.core.data.PlayerRecord(team.getPlayers().get(9), fielding.get(8)));
        // DP moves to spot 2's position -> spot 2 becomes OPO
        lineup.changePosition(1, fielding.get(0));

        var tile = new LineupTile(true);
        FxToolkit.setupFixture(() -> {
            tile.fillLineup(lineup);
            var holder = new VBox(tile);
            var scene = new Scene(holder);
            Softman.applyTheme(scene);
            scene.getRoot().applyCss();
            holder.layout();
        });
        WaitForAsyncUtils.checkException();

        var opoShown = tile.lookupAll(".combo-box").stream()
            .filter(ComboBox.class::isInstance)
            .map(ComboBox.class::cast)
            .anyMatch(cb -> cb.getItems().contains(elrh.softman.logic.enums.PlayerPosition.OFFENSIVE_ONLY)
                && cb.getValue() == elrh.softman.logic.enums.PlayerPosition.OFFENSIVE_ONLY);
        assertThat(opoShown, is(true));

        // editable lineup tile must not offer in-game-only positions (OPO/PH/PR)
        var editableTile = new LineupTile(false);
        var editableHasOpo = editableTile.lookupAll(".combo-box").stream()
            .filter(ComboBox.class::isInstance)
            .map(ComboBox.class::cast)
            .anyMatch(cb -> cb.getItems().contains(elrh.softman.logic.enums.PlayerPosition.OFFENSIVE_ONLY));
        assertThat(editableHasOpo, is(false));
    }

    @Test
    void playButtonStartsMatchWithLatestLineup() throws Throwable {
        FxToolkit.setupFixture(Softman::newGame);
        WaitForAsyncUtils.checkException();

        var world = Softman.getWorld();
        var team = world.getUser().getFocusedTeam();
        var match = world.getDailyMatchesForUser().getFirst();
        var newLeadoff = team.getPlayers().getLast();

        // scheduled match starts with no populated lineups
        assertThat(match.isScheduled(), is(true));
        assertThat(match.getAwayLineup(), is(nullValue()));
        assertThat(match.getHomeLineup(), is(nullValue()));

        var updated = new elrh.softman.logic.core.Lineup(team.getId(), team.getName(),
            team.getTeamInfo().getClubInfo().getShortName(), team.getLogo());
        var fielding = elrh.softman.logic.enums.PlayerPosition.getAvailablePositions(false, false);
        updated.initPositionPlayer(1, new elrh.softman.logic.core.data.PlayerRecord(newLeadoff, fielding.get(0)));
        for (int i = 2; i <= elrh.softman.logic.core.Lineup.BATTING_SPOTS; i++) {
            updated.initPositionPlayer(i, new elrh.softman.logic.core.data.PlayerRecord(team.getPlayers().get(i - 2), fielding.get(i - 1)));
        }
        assertThat(world.execute(new elrh.softman.logic.commands.Command.SetLineup(team.getId(), updated)).ok(), is(true));

        // lineups remain unfilled until the match is actually started
        assertThat(match.getAwayLineup(), is(nullValue()));
        assertThat(match.getHomeLineup(), is(nullValue()));

        // clicking Play on ScheduleRowTile starts the match with the latest team lineups and opens MatchTab
        FxToolkit.setupFixture(() -> {
            var row = new ScheduleRowTile();
            row.setMatch(match);
            var playButton = row.lookupAll(".button").stream()
                .filter(javafx.scene.control.Button.class::isInstance)
                .map(javafx.scene.control.Button.class::cast)
                .filter(b -> b.getTooltip() != null && "Play match".equals(b.getTooltip().getText()))
                .findFirst()
                .orElseThrow();
            playButton.fire();
        });
        WaitForAsyncUtils.checkException();

        assertThat(match.isActive(), is(true));
        assertThat(ContentFrame.getInstance().getSelectionModel().getSelectedItem().getText(), is(Screen.MATCH.getTitle()));

        var matchTab = elrh.softman.gui.tab.MatchTab.getInstance();
        var teamTile = (LineupTile) (team.getId().equals(match.getMatchInfo().getAwayTeamId())
            ? matchTab.getLeft()
            : matchTab.getRight());
        assertThat(teamTile.getLineup().getCurrentBatter(1).getPlayer(), is(newLeadoff));
    }

    @Test
    void offenseSubstitutionsOnlyOfferEligibleSpotsAndResetAcrossMatches() throws Throwable {
        FxToolkit.setupFixture(Softman::newGame);
        WaitForAsyncUtils.checkException();

        var world = Softman.getWorld();
        var team = world.getUser().getFocusedTeam();

        // ensure the user's team has a DP/FLEX lineup with bench substitutes
        var dpLineup = new elrh.softman.logic.core.Lineup(team.getId(), team.getName(),
            team.getTeamInfo().getClubInfo().getShortName(), team.getLogo());
        var fielding = elrh.softman.logic.enums.PlayerPosition.getAvailablePositions(false, false);
        dpLineup.initPositionPlayer(1, new elrh.softman.logic.core.data.PlayerRecord(
            team.getPlayers().get(0), elrh.softman.logic.enums.PlayerPosition.DESIGNATED_PLAYER));
        for (int i = 2; i <= elrh.softman.logic.core.Lineup.BATTING_SPOTS; i++) {
            dpLineup.initPositionPlayer(i, new elrh.softman.logic.core.data.PlayerRecord(
                team.getPlayers().get(i - 1), fielding.get(i - 2)));
        }
        dpLineup.initPositionPlayer(elrh.softman.logic.core.Lineup.FLEX_SPOT,
            new elrh.softman.logic.core.data.PlayerRecord(team.getPlayers().get(9), fielding.get(8)));
        for (int i = 1; i <= 5; i++) {
            dpLineup.initSubstitute(i, new elrh.softman.logic.core.data.PlayerRecord(team.getPlayers().get(9 + i), null));
        }
        assertThat(world.execute(new elrh.softman.logic.commands.Command.SetLineup(team.getId(), dpLineup)).ok(), is(true));

        // find one home match (starts on defense) and one away match (starts on offense)
        var homeMatch = world.getAllMatches().stream()
            .filter(m -> team.getId().equals(m.getMatchInfo().getHomeTeamId()))
            .findFirst().orElseThrow();
        var awayMatch = world.getAllMatches().stream()
            .filter(m -> team.getId().equals(m.getMatchInfo().getAwayTeamId()))
            .findFirst().orElseThrow();

        var matchTab = elrh.softman.gui.tab.MatchTab.getInstance();
        var combos = matchTab.getCenter().lookupAll(".combo-box").stream()
            .filter(ComboBox.class::isInstance)
            .map(ComboBox.class::cast)
            .toList();
        @SuppressWarnings("unchecked")
        ComboBox<Object> spotCB = combos.get(0);
        @SuppressWarnings("unchecked")
        ComboBox<Object> replacementCB = combos.get(1);

        // match 1 (home -> defense): FLEX is selectable and has substitutes
        world.getClock().restore(homeMatch.getMatchInfo().getMatchDay(), homeMatch.getMatchInfo().getMatchDay());
        assertThat(world.execute(new elrh.softman.logic.commands.Command.StartMatch(homeMatch.getId())).ok(), is(true));
        FxToolkit.setupFixture(() -> {
            matchTab.setMatch(homeMatch);
            var flexItem = spotCB.getItems().stream()
                .filter(i -> i.toString().startsWith("FLEX."))
                .findFirst().orElseThrow();
            spotCB.setValue(flexItem);
        });
        WaitForAsyncUtils.checkException();
        assertThat(replacementCB.getItems(), is(not(empty())));
        assertThat(replacementCB.isDisabled(), is(false));

        // match 2 (away -> offense): previous FLEX selection is cleared, FLEX is not listed, upcoming batter has substitutes
        world.getClock().restore(awayMatch.getMatchInfo().getMatchDay(), awayMatch.getMatchInfo().getMatchDay());
        assertThat(world.execute(new elrh.softman.logic.commands.Command.StartMatch(awayMatch.getId())).ok(), is(true));
        FxToolkit.setupFixture(() -> matchTab.setMatch(awayMatch));
        WaitForAsyncUtils.checkException();

        assertThat(spotCB.getValue(), is(nullValue()));
        assertThat(spotCB.getItems().size(), is(1));
        assertThat(spotCB.getItems().stream().anyMatch(i -> i.toString().startsWith("FLEX.")), is(false));
        assertThat(replacementCB.isDisabled(), is(true));

        FxToolkit.setupFixture(() -> spotCB.setValue(spotCB.getItems().getFirst()));
        WaitForAsyncUtils.checkException();
        assertThat(replacementCB.getItems(), is(not(empty())));
        assertThat(replacementCB.isDisabled(), is(false));
    }

    @Test
    void lineupTileLayoutFillsChipColumnAndDropsRightPadding() throws Throwable {
        var team = Softman.getWorld().getUser().getFocusedTeam();
        var tile = new LineupTile(false);
        var plainChip = new Label("Sample");
        plainChip.getStyleClass().add(Tokens.CHIP);

        FxToolkit.setupFixture(() -> {
            tile.fillLineup(team.getDefaultLineup());
            tile.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            var holder = new VBox(tile, plainChip);
            holder.getStyleClass().add(Tokens.COMPACT);
            var scene = new Scene(holder);
            Softman.applyTheme(scene);
            scene.getRoot().applyCss();
            holder.resize(holder.prefWidth(-1), holder.prefHeight(-1));
            holder.layout();
        });
        WaitForAsyncUtils.checkException();

        var firstRow = tile.lookupAll("." + Tokens.POSITION_COMBO).stream()
            .map(javafx.scene.Node::getParent)
            .filter(LineupRowTile.class::isInstance)
            .map(LineupRowTile.class::cast)
            .findFirst()
            .orElseThrow();
        var slot = firstRow.getChildren().stream()
            .filter(javafx.scene.layout.StackPane.class::isInstance)
            .map(javafx.scene.layout.StackPane.class::cast)
            .findFirst()
            .orElseThrow();
        var chip = (elrh.softman.gui.tile.PlayerChip) slot.getChildren().getFirst();
        var combo = firstRow.getChildren().stream()
            .filter(ComboBox.class::isInstance)
            .map(ComboBox.class::cast)
            .findFirst()
            .orElseThrow();

        // player chip stretches across its full column and is taller than a plain chip
        assertThat(chip.getWidth(), is(closeTo(slot.getWidth(), 0.5)));
        assertThat(chip.getHeight(), is(greaterThan(plainChip.getHeight())));

        // position combo is narrowed and sits flush at the right edge of the row
        assertThat(combo.getStyleClass().contains(Tokens.POSITION_COMBO), is(true));
        assertThat(combo.getWidth(), is(lessThanOrEqualTo(Layouts.em(4.5) + 0.5)));
        assertThat(combo.getBoundsInParent().getMaxX(), is(closeTo(firstRow.getWidth(), 0.5)));

        // chevron keeps visible right padding from the combo box edge
        var arrow = combo.lookup(".arrow");
        var arrowInCombo = combo.sceneToLocal(arrow.localToScene(arrow.getBoundsInLocal()));
        assertThat(combo.getWidth() - arrowInCombo.getMaxX(), is(greaterThanOrEqualTo(Layouts.em(0.45))));

        // pool FlowPane does not inflate the card width past the row width
        var body = (javafx.scene.layout.Region) tile.getBody();
        assertThat(body.getWidth(), is(closeTo(firstRow.getWidth(), 0.5)));
        assertThat(body.getWidth(), is(lessThanOrEqualTo(Layouts.em(24))));
    }

    @Test
    void playerChipClickHighlightsAndClearsOnOutsideClick(FxRobot robot) throws Throwable {
        var team = Softman.getWorld().getUser().getFocusedTeam();
        FxToolkit.setupFixture(() -> {
            ContentFrame.getInstance().switchTo(Screen.LINEUP);
            LineupTab.getInstance().focusedTeamChanged(team);
        });
        WaitForAsyncUtils.waitForFxEvents();

        var chips = LineupTab.getInstance().lookupAll("." + Tokens.PLAYER_CHIP).stream()
            .filter(elrh.softman.gui.tile.PlayerChip.class::isInstance)
            .map(elrh.softman.gui.tile.PlayerChip.class::cast)
            .toList();
        var first = chips.get(0);
        var second = chips.get(1);
        var header = LineupTab.getInstance().lookup("." + Tokens.CARD_TITLE);

        robot.clickOn(first);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(first.getStyleClass().contains(Tokens.PLAYER_CHIP_SELECTED), is(true));
        assertThat(second.getStyleClass().contains(Tokens.PLAYER_CHIP_SELECTED), is(false));

        robot.clickOn(second);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(first.getStyleClass().contains(Tokens.PLAYER_CHIP_SELECTED), is(false));
        assertThat(second.getStyleClass().contains(Tokens.PLAYER_CHIP_SELECTED), is(true));

        robot.clickOn(header);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(second.getStyleClass().contains(Tokens.PLAYER_CHIP_SELECTED), is(false));
        WaitForAsyncUtils.checkException();
    }

    private static final class InMemoryPreferences extends AbstractPreferences {

        private final Map<String, String> values = new HashMap<>();

        private InMemoryPreferences() {
            super(null, "");
        }

        @Override protected void putSpi(String key, String value) { values.put(key, value); }
        @Override protected String getSpi(String key) { return values.get(key); }
        @Override protected void removeSpi(String key) { values.remove(key); }
        @Override protected void removeNodeSpi() { values.clear(); }
        @Override protected String[] keysSpi() { return values.keySet().toArray(String[]::new); }
        @Override protected String[] childrenNamesSpi() { return new String[0]; }
        @Override protected AbstractPreferences childSpi(String name) { return new InMemoryPreferences(); }
        @Override protected void syncSpi() {}
        @Override protected void flushSpi() {}
    }
}
