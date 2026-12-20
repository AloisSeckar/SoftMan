package elrh.softman.gui.tab;

import elrh.softman.Softman;
import elrh.softman.gui.frame.ContentFrame;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tables;
import elrh.softman.gui.table.StatsTable;
import elrh.softman.logic.core.League;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.core.stats.LeagueStats;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.enums.StatsCategory;
import elrh.softman.logic.interfaces.IFocusedTeamListener;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

public class StatsTab extends TabPane implements IFocusedTeamListener {
    private static StatsTab instance;
    private final StatsPane individuals = new StatsPane(true);
    private final StatsPane teams = new StatsPane(false);
    private int currentYear;
    private boolean active;

    /** Returns the statistics screen for the desktop shell. */
    public static StatsTab getInstance() {
        if (instance == null) {
            instance = new StatsTab();
        }
        return instance;
    }

    private StatsTab() {
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
        getTabs().addAll(new Tab("Individual stats", individuals), new Tab("Team stats", teams));
        getSelectionModel().selectedItemProperty().addListener((_, _, _) -> refresh());
    }

    /** Resets both sets of filters to the newly focused team and season. */
    @Override
    public void focusedTeamChanged(Team team) {
        var world = Softman.getWorld();
        currentYear = world.getClock().getYear();
        var league = LeagueChoice.of(world.getUser().getFocusedLeague());
        var leagues = world.getLeagues(currentYear).stream().map(LeagueChoice::of).toList();
        var years = world.getAllLeagues().stream().map(l -> l.getLeagueInfo().getYear())
            .distinct().sorted(Comparator.reverseOrder()).map(String::valueOf).toList();
        individuals.reset(leagues, league, years, team);
        teams.reset(leagues, league, years, team);
        refresh();
    }

    /** Refreshes on entry, including after manually played matches. */
    public void setActive(boolean selected) {
        active = selected;
        refresh();
    }

    /** Reloads the visible table after simulation and follows the focused team into a new season. */
    public void refresh() {
        var world = Softman.getWorld();
        if (currentYear != world.getClock().getYear()) {
            focusedTeamChanged(world.getUser().getFocusedTeam());
        } else if (active) {
            (getSelectionModel().getSelectedIndex() == 0 ? individuals : teams).reload();
        }
    }

    private record LeagueChoice(PlayerLevel level, int tier, String name) {
        static LeagueChoice of(League league) {
            var info = league.getLeagueInfo();
            return new LeagueChoice(info.getLevel(), info.getTier(), info.getLeagueName());
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private record TeamChoice(Long id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    private static final class PlayerLinkCell extends TableCell<PlayerStats, String> {
        private final Hyperlink link = new Hyperlink();

        PlayerLinkCell() {
            link.setOnAction(_ -> {
                var player = Softman.getWorld().getPlayerById(getTableRow().getItem().getPlayerId());
                PlayerTab.getInstance().reload(player.getPlayerInfo());
                ContentFrame.getInstance().switchTo(ContentFrame.Screen.PLAYER);
            });
        }

        @Override
        protected void updateItem(String name, boolean empty) {
            super.updateItem(name, empty);
            link.setText(name);
            link.setVisited(false);
            setGraphic(empty || name == null ? null : link);
        }
    }

    private static final class StatsPane extends VBox {
        private static final String OVERALL = "Overall";
        private static final TeamChoice ALL_TEAMS = new TeamChoice(null, "All teams");
        private final boolean individual;
        private final ComboBox<LeagueChoice> league = new ComboBox<>();
        private final ComboBox<String> season = new ComboBox<>();
        private final ComboBox<TeamChoice> team = new ComboBox<>();
        private final CheckBox qualified = new CheckBox("Qualified (2.1 PA / 2.1 IP per team game");
        private final TabPane roles = new TabPane();
        private final EnumMap<StatsCategory, TableView<PlayerStats>> tables = new EnumMap<>(StatsCategory.class);
        private boolean updating;

        StatsPane(boolean individual) {
            this.individual = individual;
            setPadding(Space.S.insets());
            setSpacing(Space.S.getPx());
            var filters = Layouts.row(Space.S, new Label("League"), league, new Label("Season"), season);
            if (individual) {
                filters.getChildren().addAll(new Label("Team"), team, qualified);
                team.setOnAction(_ -> reload());
                qualified.setOnAction(_ -> reload());
            }
            roles.setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);
            for (var category : StatsCategory.values()) {
                var table = StatsTable.create(category, (PlayerStats row) -> row);
                table.getColumns().add(0, Tables.column("Team", PlayerStats::getTeamStr).width(16).build());
                if (individual) {
                    table.getColumns().add(0, Tables.column("Player", PlayerStats::getPlayerStr)
                        .width(16).cells(_ -> new PlayerLinkCell()).build());
                    table.setPlaceholder(new Label("No players match these filters"));
                }
                tables.put(category, table);
                roles.getTabs().add(new Tab(StatsTable.title(category), table));
            }
            getChildren().addAll(filters, Layouts.grow(roles));
            roles.getSelectionModel().selectedItemProperty().addListener((_, _, _) -> reload());
            league.setOnAction(_ -> filtersChanged());
            season.setOnAction(_ -> filtersChanged());
        }

        private void reset(List<LeagueChoice> leagues, LeagueChoice focused, List<String> years, Team current) {
            updating = true;
            try {
                league.getItems().setAll(leagues);
                league.setValue(focused);
                season.getItems().setAll(years);
                season.getSelectionModel().selectFirst();
                if (individual) {
                    season.getItems().add(OVERALL);
                    updateTeams(new TeamChoice(current.getId(), current.getName()));
                    qualified.setSelected(true);
                }
            } finally {
                updating = false;
            }
        }

        private List<League> selectedSeasons() {
            var choice = league.getValue();
            var year = season.getValue();
            return Softman.getWorld().getAllLeagues().stream()
                .filter(l -> l.getLeagueInfo().getLevel() == choice.level() && l.getLeagueInfo().getTier() == choice.tier())
                .filter(l -> OVERALL.equals(year) || year.equals(String.valueOf(l.getLeagueInfo().getYear())))
                .toList();
        }

        private void filtersChanged() {
            if (updating) {
                return;
            }
            if (individual) {
                updating = true;
                try {
                    updateTeams(team.getValue());
                } finally {
                    updating = false;
                }
            }
            reload();
        }

        private void updateTeams(TeamChoice preferred) {
            var choices = selectedSeasons().stream().flatMap(l -> l.getStandings().stream())
                .map(s -> new TeamChoice(s.getTeamId(), s.getTeam()))
                .distinct().sorted(Comparator.comparing(TeamChoice::name)).toList();
            team.getItems().setAll(ALL_TEAMS);
            team.getItems().addAll(choices);
            team.setValue(choices.contains(preferred) ? preferred : ALL_TEAMS);
        }

        private void reload() {
            if (updating) {
                return;
            }
            var world = Softman.getWorld();
            var category = StatsCategory.values()[roles.getSelectionModel().getSelectedIndex()];
            var table = tables.get(category);
            var seasons = selectedSeasons();
            var rows = individual
                ? LeagueStats.individuals(world, seasons, team.getValue().id(), category, qualified.isSelected())
                : LeagueStats.teams(world, seasons.getFirst());
            table.getSelectionModel().clearSelection();
            table.getItems().setAll(rows);
            table.sort();
            if (!individual) {
                var focusedId = world.getUser().getFocusedTeam().getId();
                rows.stream().filter(row -> focusedId.equals(row.getTeamId())).findFirst().ifPresent(row -> {
                    table.getSelectionModel().select(row);
                    table.scrollTo(row);
                });
            }
        }
    }
}
