package elrh.softman.logic.commands;

import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.core.data.Uniform;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerPosition;
import java.time.LocalDate;

/**
 * Requests that change game state. The GUI sends commands to {@link elrh.softman.logic.World#execute(Command)},
 * core validates each one and returns a {@link elrh.softman.logic.Result}.
 */
public sealed interface Command {

    /** Replaces the home or away uniform of the club managed by the user. */
    record SetUniform(Long clubId, PlayerGender gender, boolean home, Uniform uniform) implements Command {
    }

    /** Replaces the default lineup of a team managed by the user. */
    record SetLineup(Long teamId, Lineup lineup) implements Command {
    }

    /**
     * Substitutes a player in a live match for a team managed by the user.
     * When FLEX currently occupies the DP spot, {@code returnFlexToSpot10} selects between returning FLEX to spot 10
     * (10-player lineup, WBSC 3.2.5(c)(iii)) and replacing FLEX directly (9-player lineup).
     */
    record Substitute(Long matchId, Long teamId, int batOrder, PlayerInfo player, PlayerPosition defensivePosition,
                      boolean returnFlexToSpot10) implements Command {

        public Substitute(Long matchId, Long teamId, int batOrder, PlayerInfo player, PlayerPosition defensivePosition) {
            this(matchId, teamId, batOrder, player, defensivePosition, false);
        }
    }

    /** Changes the defensive position of a player in a live match for a team managed by the user. */
    record ChangePosition(Long matchId, Long teamId, int batOrder, PlayerPosition position) implements Command {
    }

    /** Moves the DP onto defense for the FLEX (WBSC 3.2.4(b)(ii)), removing FLEX and reverting the lineup to 9 players. */
    record DpPlayDefenseForFlex(Long matchId, Long teamId) implements Command {
    }

    /** Starts today's scheduled match, keeping the managed team's default lineup for manual play. */
    record StartMatch(Long matchId) implements Command {
    }

    /** Schedules a training for a team managed by the user; it takes place when the clock leaves the given day. */
    record ScheduleTraining(Long teamId, LocalDate day) implements Command {
    }

    /** Revokes a training of a team managed by the user; possible until the clock leaves its day. */
    record CancelTraining(Long teamId, LocalDate day) implements Command {
    }

    /** Simulates today's match in the given scope. */
    record PlayMatch(Long matchId, Scope scope) implements Command {

        public enum Scope {
            PITCH, PLAY, INNING, MATCH
        }
    }
}
