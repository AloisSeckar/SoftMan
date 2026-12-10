package elrh.softman.logic.commands;

import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.enums.PlayerPosition;
import java.util.UUID;

/**
 * Requests that change game state. The GUI sends commands to {@link elrh.softman.logic.World#execute(Command)},
 * core validates each one and returns a {@link elrh.softman.logic.Result}.
 */
public sealed interface Command {

    /** Replaces the default lineup of a team managed by the user. */
    record SetLineup(UUID teamId, Lineup lineup) implements Command {
    }

    /** Substitutes a player in a live match for a team managed by the user. */
    record Substitute(UUID matchId, UUID teamId, int batOrder, PlayerInfo player, PlayerPosition defensivePosition) implements Command {
    }

    /** Changes the defensive position of a player in a live match for a team managed by the user. */
    record ChangePosition(UUID matchId, UUID teamId, int batOrder, PlayerPosition position) implements Command {
    }

    /** Simulates today's match in the given scope. */
    record PlayMatch(UUID matchId, Scope scope) implements Command {

        public enum Scope {
            PLAY, INNING, MATCH
        }
    }
}
