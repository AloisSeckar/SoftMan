package elrh.softman.gui.tab;

import elrh.softman.Softman;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Icons;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.table.LeagueStadingsTable;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.interfaces.IFocusedTeamListener;
import java.time.LocalDate;
import javafx.geometry.VPos;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import org.kordamp.ikonli.feather.Feather;

public class StandingsTab extends GridPane implements IFocusedTeamListener {

    private final TextArea testTextArea;
    private final LeagueStadingsTable leagueTable;
    
    private static StandingsTab INSTANCE;
    
    public static StandingsTab getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new StandingsTab();
        }
        return INSTANCE;
    }
    
    private StandingsTab() {
        setPadding(Space.S.insets());
        setHgap(Space.S.getPx());
        setVgap(Space.S.getPx());

        var column1 = new ColumnConstraints();
        column1.setPercentWidth(45);
        var column2 = new ColumnConstraints();
        column2.setPercentWidth(55);
        getColumnConstraints().addAll(column1, column2);

        var testButton = new Button("MOCK Play league", Icons.of(Feather.FAST_FORWARD));
        testButton.setOnAction(e -> mockLeague());
        
        var testRoundButton = new Button("MOCK Play round", Icons.of(Feather.SKIP_FORWARD));
        testRoundButton.setOnAction(e -> mockRound());
        
        testTextArea = new TextArea();
        testTextArea.getStyleClass().add(Tokens.MONO);

        var mockCard = Cards.titled("League simulation",
            Layouts.column(Space.S, Layouts.row(Space.S, testButton, testRoundButton), Layouts.grow(testTextArea)));
        add(Layouts.grow(mockCard), 0, 0);
        
        leagueTable = new LeagueStadingsTable();
        refresh();
        var standingsCard = Cards.titled("Standings", leagueTable);
        standingsCard.setMaxHeight(Region.USE_PREF_SIZE);
        GridPane.setValignment(standingsCard, VPos.TOP);
        add(standingsCard, 1, 0);
    }

    @Override
    public void focusedTeamChanged(Team newlyFocusedTeam) {
        refresh();
    }

    /** Reloads the standings table for the league of the user's focused team. */
    public void refresh() {
        leagueTable.setLeague(Softman.getWorld().getUser().getFocusedLeague());
    }

    private void mockLeague() {
        var world = Softman.getWorld();
        var seasonEnd = LocalDate.of(world.getClock().getYear(), 10, 31);
        Softman.getSimulation().advance(seasonEnd);
    }

    private void mockRound() {
        var nextMatchDay = Softman.getWorld().findNextMatchDay();
        if (nextMatchDay.isPresent()) {
            Softman.getSimulation().advance(nextMatchDay.get().plusDays(1));
        } else {
            InfoUtils.showMessage("No upcoming matches to simulate");
        }
    }
}
