package elrh.softman.gui.frame;

import elrh.softman.gui.kit.Layouts.Space;
import elrh.softman.gui.kit.Tokens;
import elrh.softman.gui.utils.GUIUtils;
import elrh.softman.gui.utils.InfoUtils;
import elrh.softman.logic.AssociationManager;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.League;
import elrh.softman.logic.core.Team;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

public class FocusFrame extends HBox {

    private static FocusFrame INSTANCE;

    public static FocusFrame getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new FocusFrame();
        }
        return INSTANCE;
    }

    private final Region clubSwatch = new Region();
    private final ComboBox<Club> focusedClubCB = new ComboBox<>();
    private final ComboBox<Team> focusedTeamCB = new ComboBox<>();
    private final ComboBox<League> leagueCB = new ComboBox<>();
    private boolean refreshing;

    private FocusFrame() {
        super(Space.S.getPx());
        setAlignment(Pos.CENTER_RIGHT);

        clubSwatch.getStyleClass().add(Tokens.SWATCH);

        getChildren().addAll(clubSwatch, caption("Club"), focusedClubCB, caption("Team"), focusedTeamCB,
            caption("League"), leagueCB);

        focusedClubCB.valueProperty().addListener((ov, oldValue, newValue) -> {
            if (refreshing) {
                return;
            }
            updateClubSwatch(newValue);
            var user = AssociationManager.getInstance().getUser();
            user.setFocusedClub(newValue);
            var teams = newValue != null ? newValue.getTeams() : List.<Team>of();
            focusedTeamCB.setItems(FXCollections.observableArrayList(teams));
            // prefer the club's team in the league currently displayed
            var team = teamInLeague(newValue, user.getFocusedLeague());
            focusedTeamCB.setValue(team != null ? team : teams.isEmpty() ? null : teams.getFirst());
        });

        focusedTeamCB.valueProperty().addListener((ov, oldValue, newValue) -> {
            if (refreshing) {
                return;
            }
            var user = AssociationManager.getInstance().getUser();
            user.setFocusedTeam(newValue);
            syncLeague(user.getFocusedLeague());
        });

        leagueCB.valueProperty().addListener((ov, oldValue, newValue) -> {
            if (refreshing || newValue == null) {
                return;
            }
            var club = AssociationManager.getInstance().getUser().getFocusedClub();
            if (club == null) {
                return;
            }
            var team = teamInLeague(club, newValue);
            if (team == null) {
                InfoUtils.showMessage(club + " has no team in " + newValue.getName());
                syncLeague(oldValue);
                return;
            }
            focusedTeamCB.setValue(team);
        });

        refresh();
    }

    public void refresh() {
        refreshing = true;
        try {
            var manager = AssociationManager.getInstance();
            var user = manager.getUser();
            var focusedClub = user.getFocusedClub();

            focusedClubCB.setItems(FXCollections.observableArrayList(manager.getClubs(true)));
            focusedClubCB.setValue(focusedClub);
            updateClubSwatch(focusedClub);

            var teams = focusedClub != null ? focusedClub.getTeams() : List.<Team>of();
            focusedTeamCB.setItems(FXCollections.observableArrayList(teams));
            focusedTeamCB.setValue(user.getFocusedTeam());

            // leagues of the current season (the list changes on New Year)
            leagueCB.setItems(FXCollections.observableArrayList(manager.getLeagues(manager.getClock().getYear())));
            leagueCB.setValue(user.getFocusedLeague());
        } finally {
            refreshing = false;
        }
    }

    private void syncLeague(League league) {
        var previous = refreshing;
        refreshing = true;
        try {
            leagueCB.setValue(league);
        } finally {
            refreshing = previous;
        }
    }

    /** Returns the club's team participating in the given league, or null if there is none. */
    private static Team teamInLeague(Club club, League league) {
        if (club == null || league == null) {
            return null;
        }
        return club.getTeams().stream()
            .filter(team -> team.getCurrentLeague() != null && league.getId().equals(team.getCurrentLeague().getId()))
            .findFirst()
            .orElse(null);
    }

    private void updateClubSwatch(Club club) {
        if (club != null) {
            GUIUtils.setBackgroundColor(clubSwatch, club.getColor());
        } else {
            clubSwatch.setBackground(null);
        }
    }

    private static Label caption(String text) {
        var label = new Label(text);
        label.getStyleClass().add(Tokens.CAPTION);
        return label;
    }
}
