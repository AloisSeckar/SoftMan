package elrh.softman.gui.tab;

import elrh.softman.Softman;
import elrh.softman.gui.kit.Cards;
import elrh.softman.gui.kit.Layouts;
import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.table.TeamPlayersTable;
import elrh.softman.gui.tile.MonthCalendarTile;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.interfaces.IFocusedClubListener;
import elrh.softman.logic.interfaces.IFocusedTeamListener;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;

public class TeamTab extends GridPane implements IFocusedTeamListener, IFocusedClubListener {

    private final Label nameLabel = Cards.title("");
    private final Region clubStripe = new Region();
    private final TeamPlayersTable playersTable;
    private final MonthCalendarTile calendar = new MonthCalendarTile();

    private static TeamTab INSTANCE;
    
    public static TeamTab getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new TeamTab();
        }
        return INSTANCE;
    }
    
    private TeamTab() {
        setPadding(Space.S.insets());
        setHgap(Space.S.getPx());
        setVgap(Space.S.getPx());

        var column1 = new ColumnConstraints();
        column1.setPercentWidth(50);
        var column2 = new ColumnConstraints();
        column2.setPercentWidth(50);
        getColumnConstraints().addAll(column1, column2);

        clubStripe.getStyleClass().add(Tokens.CLUB_STRIPE);
        add(clubStripe, 0, 0, 2, 1);

        add(Layouts.grow(calendar), 0, 1);

        playersTable = new TeamPlayersTable();
        var roster = Cards.plain(playersTable);
        roster.setHeader(nameLabel);
        add(Layouts.grow(roster), 1, 1);

        var user = Softman.getWorld().getUser();

        focusedClubChanged(user.getFocusedClub());
        focusedTeamChanged(user.getFocusedTeam());
    }

    @Override
    public void focusedTeamChanged(Team newlyFocusedTeam) {
        reload(newlyFocusedTeam);
        calendar.setTeam(newlyFocusedTeam);
    }

    /** Refocuses the calendar on the current month, called after the day advanced. */
    public void focusCurrentMonth() {
        calendar.focusCurrentMonth();
    }

    /** Updates match states without changing the displayed month or selection. */
    public void refreshCalendar() {
        calendar.refresh();
    }

    private void reload(Team displayedTeam) {
        if (displayedTeam != null) {
            nameLabel.setText(displayedTeam.getName());
            playersTable.reload(displayedTeam.getPlayers());
        } else {
            nameLabel.setText("No team selected");
            playersTable.reload(null);
        }
    }

    @Override
    public void focusedClubChanged(Club newlyFocusedClub) {
        if (newlyFocusedClub != null) {
            GUIUtils.setBackgroundColor(clubStripe, newlyFocusedClub.getColor());
        } else {
            clubStripe.setBackground(null);
        }
    }
}
