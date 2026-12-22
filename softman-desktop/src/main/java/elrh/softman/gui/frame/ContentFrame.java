package elrh.softman.gui.frame;

import atlantafx.base.theme.Styles;
import elrh.softman.Softman;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.tab.ClubTab;
import elrh.softman.gui.tab.LineupTab;
import elrh.softman.gui.tab.MatchTab;
import elrh.softman.gui.tab.PlayerTab;
import elrh.softman.gui.tab.StandingsTab;
import elrh.softman.gui.tab.StatsTab;
import elrh.softman.gui.tab.TeamTab;
import elrh.softman.utils.Utils;
import java.util.EnumMap;
import java.util.Map;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;

public class ContentFrame extends TabPane {

    @Getter
    @RequiredArgsConstructor
    public enum Screen {
        CLUB("Club", Feather.HOME),
        MATCH("Match", Feather.PLAY_CIRCLE),
        TEAM("Team", Feather.USERS),
        PLAYER("Player", Feather.USER),
        LINEUP("Lineup", Feather.LIST),
        STANDINGS("Standings", Feather.BAR_CHART_2),
        STATS("Stats", Feather.PIE_CHART),
        MARKET("Market", Feather.SHOPPING_CART);

        private final String title;
        private final Ikon icon;
    }

    private static ContentFrame INSTANCE;
    
    public static ContentFrame getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new ContentFrame();
        }
        return INSTANCE;
    }

    private final Map<Screen, Tab> tabs = new EnumMap<>(Screen.class);
    
    private ContentFrame() {
        getStyleClass().add(Styles.TABS_FLOATING);
        setTabClosingPolicy(TabClosingPolicy.UNAVAILABLE);

        addTab(Screen.CLUB, ClubTab.getInstance());
        addTab(Screen.MATCH, MatchTab.getInstance());
        var team = TeamTab.getInstance();
        addTab(Screen.TEAM, team);
        tabs.get(Screen.TEAM).setOnSelectionChanged(e -> {
            if (tabs.get(Screen.TEAM).isSelected()) {
                team.refreshCalendar();
            }
        });
        addTab(Screen.PLAYER, PlayerTab.getInstance());
        addTab(Screen.LINEUP, LineupTab.getInstance());
        addTab(Screen.STANDINGS, StandingsTab.getInstance());
        var stats = StatsTab.getInstance();
        addTab(Screen.STATS, stats);
        tabs.get(Screen.STATS).setOnSelectionChanged(e -> stats.setActive(tabs.get(Screen.STATS).isSelected()));
        addTab(Screen.MARKET, placeholder(Screen.MARKET, "Buy and sell players"));
    }

    public void setUp() {
        var world = Softman.getWorld();
        var user = world.getUser();
        user.registerFocusedClubListener(ClubTab.getInstance());
        user.registerFocusedTeamListener(ClubTab.getInstance());
        user.registerFocusedClubListener(LineupTab.getInstance());
        user.registerFocusedTeamListener(LineupTab.getInstance());
        user.registerFocusedTeamListener(PlayerTab.getInstance());
        user.registerFocusedTeamListener(StandingsTab.getInstance());
        user.registerFocusedTeamListener(StatsTab.getInstance());
        user.registerFocusedClubListener(TeamTab.getInstance());
        user.registerFocusedTeamListener(TeamTab.getInstance());

        if (user.getFocusedClub() != null) {
            user.setFocusedClub(user.getFocusedClub());
        }
        if (user.getFocusedTeam() != null) {
            user.setFocusedTeam(user.getFocusedTeam());
        }

        ClubTab.getInstance().refresh();
        StandingsTab.getInstance().refresh();

        var testMatches = world.getDailyMatchesForUser();
        var match = Utils.getFirstItem(testMatches);
        if (match != null) {
            MatchTab.getInstance().setMatch(match);
        }

        switchTo(Screen.CLUB);
    }

    public void switchTo(Screen screen) {
        getSelectionModel().select(tabs.get(screen));
    }

    // fit-to-viewport still respects the content's min size, so scrollbars appear only on small screens
    private void addTab(Screen screen, Node content) {
        var scroller = new ScrollPane(content);
        scroller.setFitToWidth(true);
        scroller.setFitToHeight(true);
        var tab = new Tab(screen.getTitle(), scroller);
        tab.setGraphic(Icons.of(screen.getIcon()));
        tabs.put(screen, tab);
        getTabs().add(tab);
    }

    private static Node placeholder(Screen screen, String text) {
        var icon = Icons.of(screen.getIcon());
        icon.setIconSize((int) Layouts.em(3));
        var label = new Label(text + " - coming soon");
        label.getStyleClass().add(Tokens.CAPTION);
        var box = Layouts.column(Space.M, icon, label);
        box.getStyleClass().add(Tokens.PLACEHOLDER);
        box.setAlignment(Pos.CENTER);
        return box;
    }
}
