package elrh.softman.logic.commands;

import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.enums.PlayerPosition;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Requests that change game state. The GUI sends commands to {@link elrh.softman.logic.World#execute(Command)},
 * core validates each one and returns a {@link elrh.softman.logic.Result}.
 */
public sealed interface Command {

    /** Replaces the default lineup of a team managed by the user. */
    record SetLineup(UUID teamId, Lineup lineup) implements Command {
    }

    /**
     * Substitutes a player in a live match for a team managed by the user.
     * When FLEX currently occupies the DP spot, {@code returnFlexToSpot10} selects between returning FLEX to spot 10
     * (10-player lineup, WBSC 3.2.5(c)(iii)) and replacing FLEX directly (9-player lineup).
     */
    record Substitute(UUID matchId, UUID teamId, int batOrder, PlayerInfo player, PlayerPosition defensivePosition,
                      boolean returnFlexToSpot10) implements Command {

        public Substitute(UUID matchId, UUID teamId, int batOrder, PlayerInfo player, PlayerPosition defensivePosition) {
            this(matchId, teamId, batOrder, player, defensivePosition, false);
        }
    }

    /** Changes the defensive position of a player in a live match for a team managed by the user. */
    record ChangePosition(UUID matchId, UUID teamId, int batOrder, PlayerPosition position) implements Command {
    }

    /** Moves the DP onto defense for the FLEX (WBSC 3.2.4(b)(ii)), removing FLEX and reverting the lineup to 9 players. */
    record DpPlayDefenseForFlex(UUID matchId, UUID teamId) implements Command {
    }

    /** Starts today's scheduled match, populating its in-game lineups from both teams' current default lineups. */
    record StartMatch(UUID matchId) implements Command {
    }

    /** Schedules a training for a team managed by the user; it takes place when the clock leaves the given day. */
    record ScheduleTraining(UUID teamId, LocalDate day) implements Command {
    }

    /** Revokes a training of a team managed by the user; possible until the clock leaves its day. */
    record CancelTraining(UUID teamId, LocalDate day) implements Command {
    }

    /** Simulates today's match in the given scope. */
    record PlayMatch(UUID matchId, Scope scope) implements Command {

        public enum Scope {
            PLAY, INNING, MATCH
        }
    }
}
