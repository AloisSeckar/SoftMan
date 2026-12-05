package elrh.softman.logic.managers;

import elrh.softman.logic.World;
import elrh.softman.logic.core.*;
import elrh.softman.logic.interfaces.*;
import java.util.HashSet;
import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@RequiredArgsConstructor
public class UserManager {

    private final World world;

    @Getter @Setter
    private Club activeClub; // = user's club

    @Getter
    private Club focusedClub; // = currently displayed in UI
    @Getter
    private Team focusedTeam; // = currently displayed in UI
    @Getter
    private League focusedLeague; // = useful reference in certain UI elements

    private final HashSet<IFocusedClubListener> focusedClubListeners = new HashSet<>();
    private final HashSet<IFocusedTeamListener> focusedTeamListeners = new HashSet<>();

    public void registerFocusedClubListener(IFocusedClubListener listener) {
        focusedClubListeners.add(listener);
    }

    public void clearFocusedClubListeners() {
        focusedClubListeners.clear();
    }

    public void registerFocusedTeamListener(IFocusedTeamListener listener) {
        focusedTeamListeners.add(listener);
    }

    public void clearFocusedTeamListeners() {
        focusedTeamListeners.clear();
    }

    public void setFocusedClub(Club focusedClub) {
        this.focusedClub = focusedClub;
        focusedClubListeners.forEach(l -> l.focusedClubChanged(focusedClub));
    }

    public void setFocusedTeam(Team focusedTeam) {
        if (focusedTeam != null) {
            this.focusedTeam = focusedTeam;
            this.focusedLeague = focusedTeam.getCurrentLeague(world);
            focusedTeamListeners.forEach(l -> l.focusedTeamChanged(focusedTeam));
        }
    }

    /**
     * Re-reads the focused league from the focused team without notifying listeners.
     * Used after leagues are recreated in a background thread, UI is refreshed separately on the FX thread.
     */
    public void refreshFocusedLeague() {
        if (focusedTeam != null) {
            focusedLeague = focusedTeam.getCurrentLeague(world);
        }
    }

    public void reset() {
        activeClub = null;
        focusedClub = null;
        focusedTeam = null;
        focusedLeague = null;
        focusedClubListeners.forEach(l -> l.focusedClubChanged(null));
        focusedTeamListeners.forEach(l -> l.focusedTeamChanged(null));
    }

    public boolean userManagesTeam(UUID teamId) {
        if (activeClub != null) {
            return activeClub.getTeamIds().contains(teamId);
        } else {
            return false;
        }
    }

}
