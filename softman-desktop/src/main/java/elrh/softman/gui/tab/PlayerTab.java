package elrh.softman.gui.tab;

import atlantafx.base.theme.Styles;
import elrh.softman.Softman;
import elrh.softman.gui.frame.ContentFrame;
import elrh.softman.gui.frame.ContentFrame.Screen;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tables;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.tile.PlayerAttributesTile;
import elrh.softman.gui.tile.PlayerInfoTile;
import elrh.softman.logic.core.Player;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.interfaces.IFocusedTeamListener;
import elrh.softman.utils.StatsUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;

public class PlayerTab extends BorderPane implements IFocusedTeamListener {

    private final ComboBox<PlayerInfo> selectPlayerCB;
    private final ObservableList<PlayerInfo> data;
    private final PlayerInfoTile playerInfo = new PlayerInfoTile(false);
    private final PlayerAttributesTile playerAttributesTA = new PlayerAttributesTile();
    private final ComboBox<Integer> seasonCB = new ComboBox<>();
    private final ObservableList<StatsRow> seasonRows = FXCollections.observableArrayList();
    private final ObservableList<StatsRow> careerRows = FXCollections.observableArrayList();

    private enum StatsCategory {
        BATTING, FIELDING, PITCHING;

        int games(PlayerStats stats) {
            return switch (this) {
                case BATTING -> stats.getBG();
                case FIELDING -> stats.getFG();
                case PITCHING -> stats.getPG();
            };
        }
    }

    // one stats table line; matchId is set for single-game rows only, total marks the bold summary rows
    private record StatsRow(String label, String league, String team, Long matchId, PlayerStats stats, boolean total) {
    }

    // player shown in the stats tables, resolved on reload
    private Player shown;

    private static PlayerTab INSTANCE;
    public static PlayerTab getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new PlayerTab();
        }
        return INSTANCE;
    }

    private PlayerTab() {
        setPadding(Space.S.insets());
        data = FXCollections.observableList(new ArrayList<>());

        var selectPlayerLabel = new Label("Player");
        selectPlayerLabel.getStyleClass().add(Tokens.CAPTION);
        selectPlayerCB = new ComboBox<>(data);
        selectPlayerCB.valueProperty().addListener((ov, oldValue, newValue) -> reload(newValue));

        var controlBox = Layouts.column(Space.S, Layouts.row(Space.S, selectPlayerLabel, Layouts.grow(selectPlayerCB)), playerInfo);
        controlBox.setPrefWidth(Layouts.em(22));
        BorderPane.setMargin(controlBox, new Insets(0, Space.S.getPx(), 0, 0));

        var content = new StackPane();
        var group = new ToggleGroup();
        var attributesToggle = toggle(group, "Attributes", Feather.SLIDERS, Styles.LEFT_PILL, playerAttributesTA);
        var seasonToggle = toggle(group, "Season stats", Feather.CALENDAR, Styles.CENTER_PILL,
            Cards.titled("Season stats", statsTabs("Match", false, seasonRows)));
        toggle(group, "Career stats", Feather.AWARD, Styles.RIGHT_PILL,
            Cards.titled("Career stats", statsTabs("Season", true, careerRows)));
        group.selectedToggleProperty().addListener((ov, oldValue, newValue) -> {
            if (newValue == null) {
                // keep one view selected when the active toggle is clicked again
                oldValue.setSelected(true);
            } else {
                content.getChildren().setAll((Node) newValue.getUserData());
            }
        });
        attributesToggle.setSelected(true);

        var switcher = new HBox();
        group.getToggles().forEach(toggle -> switcher.getChildren().add((ToggleButton) toggle));

        // the season picker only applies to the season view
        var seasonLabel = new Label("Season");
        seasonLabel.getStyleClass().add(Tokens.CAPTION);
        seasonCB.setPrefWidth(Layouts.em(8));
        seasonCB.valueProperty().addListener((ov, oldValue, newValue) -> refreshStats());
        var seasonPicker = Layouts.row(Space.S, seasonLabel, seasonCB);
        seasonPicker.visibleProperty().bind(seasonToggle.selectedProperty());
        seasonPicker.managedProperty().bind(seasonPicker.visibleProperty());

        super.setLeft(controlBox);
        super.setCenter(Layouts.column(Space.S, Layouts.row(Space.S, switcher, Layouts.spacer(), seasonPicker), Layouts.grow(content)));

        var user = Softman.getWorld().getUser();
        focusedTeamChanged(user.getFocusedTeam());
    }

    public void reload(PlayerInfo info) {
        if (info != null) {
            selectPlayerCB.setValue(info);

            playerInfo.reload(info);

            playerAttributesTA.reload(info.getAttributes());

            shown = Softman.getWorld().getPlayerById(info.getPlayerId());
            refreshSeasons();
            refreshStats();
        }
    }

    // the picker lists every season with games plus the current one, newest first; the current season is preselected
    private void refreshSeasons() {
        int current = currentYear();
        var years = new TreeSet<Integer>(Comparator.reverseOrder());
        years.add(current);
        if (shown != null) {
            years.addAll(shown.getSeasons());
        }
        seasonCB.getItems().setAll(years);
        seasonCB.setValue(current);
    }

    private void refreshStats() {
        var updatedSeasonRows = new ArrayList<StatsRow>();
        var updatedCareerRows = new ArrayList<StatsRow>();
        if (shown != null) {
            int year = seasonCB.getValue() == null ? currentYear() : seasonCB.getValue();
            shown.getStats().stream()
                .filter(line -> line.getSeasonYear() == year)
                .forEach(line -> updatedSeasonRows.add(gameRow(line)));
            updatedSeasonRows.add(totalRow("Season total", shown.getSeasonTotal(year)));

            // one row per season, league and team, then a total per league at the bottom
            shown.getSeasonLeagueTeamTotals().forEach(total -> updatedCareerRows.add(new StatsRow(
                String.valueOf(total.getSeasonYear()), total.getLeagueStr(), total.getTeamStr(), null, total, false)));
            shown.getLeagueTotals().forEach(total -> updatedCareerRows.add(new StatsRow(
                "League total", total.getLeagueStr(), null, null, total, true)));
        }
        seasonRows.setAll(updatedSeasonRows);
        careerRows.setAll(updatedCareerRows);
    }

    private static int currentYear() {
        return Softman.getWorld().getClock().getYear();
    }

    @Override
    public void focusedTeamChanged(Team newlyFocusedTeam) {
        data.clear();
        if (newlyFocusedTeam != null) {
            var players = newlyFocusedTeam.getPlayers();
            if (players != null) {
                data.addAll(players);
            }
            FXCollections.sort(data);
        }

        selectPlayerCB.setValue(data.isEmpty() ? null : data.getFirst());
    }

    private static StatsRow gameRow(PlayerStats line) {
        return new StatsRow(line.getMatchStr(), null, line.getTeamStr(), line.getMatchId(), line, false);
    }

    private static StatsRow totalRow(String label, PlayerStats total) {
        return new StatsRow(label, null, null, null, total, true);
    }

    private static ToggleButton toggle(ToggleGroup group, String text, Ikon icon, String pill, Node view) {
        var toggle = new ToggleButton(text, Icons.of(icon));
        toggle.getStyleClass().add(pill);
        toggle.setToggleGroup(group);
        toggle.setUserData(view);
        return toggle;
    }

    private static TabPane statsTabs(String labelTitle, boolean withTeam, ObservableList<StatsRow> rows) {
        var tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        for (var category : StatsCategory.values()) {
            var title = switch (category) {
                case BATTING -> "Batting";
                case FIELDING -> "Fielding";
                case PITCHING -> "Pitching";
            };
            tabs.getTabs().add(new Tab(title, statsTable(labelTitle, withTeam, rows, category)));
        }
        return tabs;
    }

    private static TableView<StatsRow> statsTable(String labelTitle, boolean withTeam,
                                                  ObservableList<StatsRow> rows, StatsCategory category) {
        var table = Tables.<StatsRow>table(Styles.DENSE);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        var filtered = new FilteredList<>(rows, row -> (!withTeam && row.total()) || category.games(row.stats()) > 0);
        var sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        var columns = new ArrayList<TableColumn<StatsRow, ?>>();
        columns.add(Tables.<StatsRow, StatsRow>column(labelTitle, row -> row).width(12).sortable(false).cells(c -> new LabelCell()).build());
        if (withTeam) {
            columns.add(Tables.<StatsRow, String>column("League", StatsRow::league).width(14).sortable(false).build());
            columns.add(Tables.<StatsRow, String>column("Team", StatsRow::team).width(14).sortable(false).build());
        }
        columns.add(Tables.<StatsRow, Integer>column("G", row -> category.games(row.stats())).numeric().width(3.5).build());
        switch (category) {
        case BATTING -> columns.addAll(List.of(
            stat("PA", PlayerStats::getBPA),
            stat("AB", PlayerStats::getBAB),
            stat("R", PlayerStats::getBR),
            stat("H", PlayerStats::getBH),
            stat("2B", PlayerStats::getB2B),
            stat("3B", PlayerStats::getB3B),
            stat("HR", PlayerStats::getBHR),
            stat("SH", PlayerStats::getBSH),
            stat("SF", PlayerStats::getBSF),
            stat("BB", PlayerStats::getBBB),
            stat("HP", PlayerStats::getBHP),
            stat("SB", PlayerStats::getBSB),
            stat("CS", PlayerStats::getBCS),
            stat("K", PlayerStats::getBK),
            stat("RBI", PlayerStats::getBRB),
            text("AVG", s -> StatsUtils.getAVG(s.getBAB(), s.getBH())),
            text("SLG", s -> StatsUtils.getSLG(s.getBAB(), s.getBH(), s.getB2B(), s.getB3B(), s.getBHR()))));
        case FIELDING -> columns.addAll(List.of(
            stat("PO", PlayerStats::getFPO),
            stat("A", PlayerStats::getFA),
            stat("E", PlayerStats::getFE),
            innings(PlayerStats::getFIP),
            text("FLD", s -> StatsUtils.getFLD(s.getFPO(), s.getFA(), s.getFE())),
            stat("PB", PlayerStats::getCPB),
            stat("SB", PlayerStats::getCSB),
            stat("CS", PlayerStats::getCCS)));
        case PITCHING -> columns.addAll(List.of(
            stat("W", PlayerStats::getPW),
            stat("L", PlayerStats::getPL),
            stat("S", PlayerStats::getPS),
            innings(PlayerStats::getPIP),
            text("ERA", s -> StatsUtils.getERA(s.getPER(), s.getPIP())),
            stat("BF", PlayerStats::getPBF),
            stat("AB", PlayerStats::getPAB),
            stat("H", PlayerStats::getPH),
            stat("2B", PlayerStats::getP2B),
            stat("3B", PlayerStats::getP3B),
            stat("HR", PlayerStats::getPHR),
            stat("R", PlayerStats::getPR),
            stat("ER", PlayerStats::getPER),
            stat("SF", PlayerStats::getPSF),
            stat("BB", PlayerStats::getPBB),
            stat("HP", PlayerStats::getPHP),
            stat("K", PlayerStats::getPK),
            stat("WP", PlayerStats::getPWP),
            stat("NP", PlayerStats::getPNP),
            stat("STR", PlayerStats::getPNS)));
        }
        table.getColumns().setAll(columns);
        return table;
    }

    private static TableColumn<StatsRow, Integer> stat(String title, ToIntFunction<PlayerStats> value) {
        return Tables.<StatsRow, Integer>column(title, row -> value.applyAsInt(row.stats())).numeric().width(3.5).build();
    }

    private static TableColumn<StatsRow, String> text(String title, Function<PlayerStats, String> value) {
        return Tables.<StatsRow, String>column(title, row -> value.apply(row.stats())).numeric().width(4.5).build();
    }

    private static TableColumn<StatsRow, Integer> innings(ToIntFunction<PlayerStats> value) {
        return Tables.<StatsRow, Integer>column("IP", row -> value.applyAsInt(row.stats()))
            .numeric().width(4.5).cells(c -> new TableCell<>() {
                @Override
                protected void updateItem(Integer outs, boolean empty) {
                    super.updateItem(outs, empty);
                    setText(empty || outs == null ? null : StatsUtils.getIP(outs));
                }
            }).build();
    }

    private static void openMatch(Long matchId) {
        MatchTab.getInstance().setMatch(Softman.getWorld().getMatchById(matchId));
        ContentFrame.getInstance().switchTo(Screen.MATCH);
    }

    // single-game rows link to the match, summary rows are bold text
    private static final class LabelCell extends TableCell<StatsRow, StatsRow> {
        @Override
        protected void updateItem(StatsRow row, boolean empty) {
            super.updateItem(row, empty);
            setText(null);
            setGraphic(null);
            getStyleClass().remove(Styles.TEXT_BOLD);
            if (empty || row == null) {
                return;
            }
            if (row.matchId() != null) {
                var link = new Hyperlink(row.label());
                link.setOnAction(e -> openMatch(row.matchId()));
                setGraphic(link);
            } else {
                setText(row.label());
                if (row.total()) {
                    getStyleClass().add(Styles.TEXT_BOLD);
                }
            }
        }
    }
}
