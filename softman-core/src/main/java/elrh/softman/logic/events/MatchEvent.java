package elrh.softman.logic.events;

import elrh.softman.logic.World;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Structured match event; names and descriptions are resolved when the log is viewed. */
public record MatchEvent(Type type, List<String> data) {

    public enum Type {
        GAME_START, HALF_INNING_START, PITCHER_ENTRY, PITCHER_DECISION, PITCHER_UP, BATTER_UP, PITCH, STRIKEOUT, AWARD,
        BATTED_BALL, FIELDER, FIELDING_PLAY, NO_BATTER, WALK_OFF, HIT, RUN_SCORED,
        RUN_CHARGED_TO, SUBSTITUTION, DP_FOR_FLEX, FLEX_FOR_DP, FLEX_ENTER, DP_RETURN, DEFENSIVE_CHANGE,
        INNING_SCORE, GAME_OVER, RUNNER_ACTION
    }

    public MatchEvent {
        Objects.requireNonNull(type, "event type");
        data = List.copyOf(data);
        int expected = switch (type) {
            case NO_BATTER, GAME_OVER -> 0;
            case PITCHER_UP, BATTER_UP, PITCH, FIELDER, FIELDING_PLAY, RUN_SCORED -> 1;
            case GAME_START, HALF_INNING_START, AWARD, BATTED_BALL, WALK_OFF, HIT, FLEX_ENTER, DEFENSIVE_CHANGE -> 2;
            case PITCHER_DECISION, RUN_CHARGED_TO -> 2;
            case PITCHER_ENTRY -> 4;
            case STRIKEOUT, DP_RETURN, RUNNER_ACTION -> 3;
            case SUBSTITUTION, DP_FOR_FLEX, FLEX_FOR_DP, INNING_SCORE -> 4;
        };
        if (data.size() != expected) {
            throw new IllegalArgumentException("Invalid value count for " + type);
        }
    }

    /** Creates an event from its stable type and structured values. */
    public static MatchEvent of(Type type, Object... values) {
        return new MatchEvent(type, Arrays.stream(values).map(value -> value == null ? "" : value.toString()).toList());
    }

    /** Renders the event with the current names from the world. */
    public String text(World world) {
        return switch (type) {
            case GAME_START -> "\n\nGAME BETWEEN " + team(world, 0) + " AND " + team(world, 1) + "\n";
            case HALF_INNING_START -> "\n\n" + (Boolean.parseBoolean(data.get(1)) ? "TOP" : "BOTTOM")
                + " OF INNING " + data.get(0) + "\n";
            case PITCHER_ENTRY, PITCHER_DECISION, RUN_CHARGED_TO -> "";
            case PITCHER_UP -> "PITCHER: " + player(world, 0) + "\n";
            case BATTER_UP -> "BATTER: " + player(world, 0) + "\n";
            case PITCH -> "PITCH: " + switch (data.get(0)) {
                case "BALL" -> "ball";
                case "CALLED_STRIKE" -> "called strike";
                case "SWINGING_STRIKE" -> "swinging strike";
                case "HIT_BY_PITCH" -> "hit by pitch";
                case "FOUL" -> "foul";
                case "IN_PLAY" -> "ball in play";
                default -> throw new IllegalStateException("Unknown pitch event: " + data.get(0));
            } + "\n";
            case STRIKEOUT -> player(world, 0) + " STRUCK OUT " + data.get(1) + " TO " + player(world, 2) + "\n";
            case AWARD -> player(world, 0) + (Boolean.parseBoolean(data.get(1)) ? " WALKED\n" : " HIT BY PITCH\n");
            case BATTED_BALL -> "BALL IN PLAY: " + switch (data.get(0)) {
                case "FLY" -> "fly ball";
                case "GROUND" -> "ground ball";
                default -> throw new IllegalStateException("Unknown batted ball: " + data.get(0));
            } + " toward " + data.get(1) + "\n";
            case FIELDER -> "FIELDER: " + player(world, 0) + "\n";
            case FIELDING_PLAY -> "FIELDING: " + switch (data.get(0)) {
                case "NO_PLAY" -> "no play";
                case "ERROR" -> "error";
                case "OUT" -> "out";
                default -> throw new IllegalStateException("Unknown fielding result: " + data.get(0));
            } + "\n";
            case NO_BATTER -> "Batting spot not filled: OUT\n";
            case WALK_OFF -> "WALK-OFF: hit for " + data.get(0) + " bases credited as " + data.get(1) + "\n";
            case HIT -> player(world, 0) + " HITS " + switch (data.get(1)) {
                case "1" -> "A SINGLE";
                case "2" -> "A DOUBLE";
                case "3" -> "A TRIPLE";
                case "4" -> "A HOME RUN";
                default -> throw new IllegalStateException("Unknown hit: " + data.get(1));
            } + "\n";
            case RUN_SCORED -> player(world, 0) + " SCORED\n";
            case SUBSTITUTION -> "SUBSTITUTION: " + player(world, 0) + " (" + data.get(1) + ") FOR "
                + player(world, 2) + " (" + data.get(3) + ")\n";
            case DP_FOR_FLEX -> "SUBSTITUTION: DP " + player(world, 0) + " (" + data.get(1) + ") PLAYS DEFENSE FOR FLEX "
                + player(world, 2) + " (" + data.get(3) + ")\n";
            case FLEX_FOR_DP -> "SUBSTITUTION: FLEX " + player(world, 0) + " (" + data.get(1) + ") ENTERS FOR DP "
                + player(world, 2) + " (" + data.get(3) + ")\n";
            case FLEX_ENTER -> "SUBSTITUTION: " + player(world, 0) + " (" + data.get(1) + ") ENTERS AS FLEX\n";
            case DP_RETURN -> "SUBSTITUTION: " + player(world, 0) + " (DP) ENTERS FOR " + player(world, 1)
                + "; FLEX RETURNS TO " + data.get(2) + "\n";
            case DEFENSIVE_CHANGE -> "DEFENSIVE CHANGE: " + player(world, 0) + " MOVES TO " + data.get(1) + "\n";
            case INNING_SCORE -> "\n" + team(world, 0) + ": " + data.get(1) + "\n" + team(world, 2) + ": " + data.get(3) + "\n";
            case GAME_OVER -> "\nGAME OVER\n";
            case RUNNER_ACTION -> player(world, 0) + " " + switch (data.get(1)) {
                case "STOLEN_BASE" -> "STOLE BASE " + data.get(2);
                case "CAUGHT_STEALING" -> "CAUGHT STEALING BASE " + data.get(2);
                case "WILD_PITCH" -> "ADVANCED ON A WILD PITCH";
                case "PASSED_BALL" -> "ADVANCED ON A PASSED BALL";
                case "TAG_UP" -> "TAGGED UP TO BASE " + data.get(2);
                case "HIT_ADVANCE" -> "ADVANCED TO BASE " + data.get(2) + " ON THE HIT";
                case "ERROR_ADVANCE" -> "ADVANCED TO BASE " + data.get(2) + " ON THE ERROR";
                default -> throw new IllegalStateException("Unknown runner action: " + data.get(1));
            } + "\n";
        };
    }

    private String player(World world, int index) {
        if (data.get(index).isEmpty()) {
            return "(vacant)";
        }
        var player = world.getPlayerById(Long.valueOf(data.get(index)));
        if (player == null) {
            throw new IllegalStateException("Play-by-play player not found: " + data.get(index));
        }
        return player.getPlayerInfo().toString();
    }

    private String team(World world, int index) {
        var team = world.getTeamById(Long.valueOf(data.get(index)));
        if (team == null) {
            throw new IllegalStateException("Play-by-play team not found: " + data.get(index));
        }
        return team.getName();
    }
}
