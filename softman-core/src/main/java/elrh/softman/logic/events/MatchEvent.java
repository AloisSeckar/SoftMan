package elrh.softman.logic.events;

/**
 * Something that happened during a match. Emitted by the simulation and stored as play-by-play.
 * Event data is captured as text when the event happens, so later changes to players or lineups do not rewrite the log.
 */
public sealed interface MatchEvent {

    /** Text shown in the play-by-play log. */
    String text();

    record GameStart(String awayTeam, String homeTeam) implements MatchEvent {
        @Override
        public String text() {
            return String.format("\n\nGAME BETWEEN %s AND %s\n", awayTeam, homeTeam);
        }
    }

    record HalfInningStart(int inning, boolean top) implements MatchEvent {
        @Override
        public String text() {
            return top ? String.format("\n\nINNING %d\n", inning) + "\n\nTOP\n" : "\n\nBOTTOM\n";
        }
    }

    record PitcherUp(String pitcher, int pitchingSkill) implements MatchEvent {
        @Override
        public String text() {
            return String.format("PITCHER: %s (%d)\n", pitcher, pitchingSkill);
        }
    }

    record BatterUp(String batter, int battingSkill) implements MatchEvent {
        @Override
        public String text() {
            return String.format("BATTER: %s (%d)\n", batter, battingSkill);
        }
    }

    record Pitch(int hitQuality, int pitchQuality, int qualityFactor, String outcome) implements MatchEvent {
        @Override
        public String text() {
            return String.format("%d vs. %d => q: %d => %s\n", hitQuality, pitchQuality, qualityFactor, outcome);
        }
    }

    record Strikeout(String batter, String stance, String pitcher) implements MatchEvent {
        @Override
        public String text() {
            return String.format("%s STRUCK OUT %s TO %s\n", batter, stance, pitcher);
        }
    }

    record Walk(String batter, boolean walked) implements MatchEvent {
        @Override
        public String text() {
            return String.format("%s %s\n", batter, walked ? "WALKED" : "HIT BY PITCH");
        }
    }

    record InPlay(String outcome) implements MatchEvent {
        @Override
        public String text() {
            return String.format("in play: %s\n", outcome);
        }
    }

    record Fielder(String fielder, int fieldingSkill) implements MatchEvent {
        @Override
        public String text() {
            return "FIELDER: " + fielder + " (" + fieldingSkill + ")\n";
        }
    }

    record FieldingPlay(int fieldingQuality, int qualityFactor, int fieldingFactor, String outcome) implements MatchEvent {
        @Override
        public String text() {
            return fieldingQuality + " vs. " + qualityFactor + " => f: " + fieldingFactor + " => " + outcome + "\n";
        }
    }

    record NoBatter() implements MatchEvent {
        @Override
        public String text() {
            return "Batting spot not filled => OUT\n";
        }
    }

    record WalkOff(int bases, int credited) implements MatchEvent {
        @Override
        public String text() {
            return String.format("WALK-OFF: hit for %d bases credited as %d\n", bases, credited);
        }
    }

    record Hit(String batter, String hitType) implements MatchEvent {
        @Override
        public String text() {
            return batter + " HITS " + hitType + "\n";
        }
    }

    record RunScored(String runner) implements MatchEvent {
        @Override
        public String text() {
            return runner + " SCORED\n";
        }
    }

    record Substitution(String entering, String enteringPosition, String replaced, String replacedPosition) implements MatchEvent {
        @Override
        public String text() {
            return String.format("SUBSTITUTION: %s (%s) FOR %s (%s)\n", entering, enteringPosition, replaced, replacedPosition);
        }
    }

    record DpForFlex(String dp, String position, String flex, String flexPosition) implements MatchEvent {
        @Override
        public String text() {
            return String.format("SUBSTITUTION: DP %s (%s) PLAYS DEFENSE FOR FLEX %s (%s) [9-player lineup]\n",
                dp, position, flex, flexPosition);
        }
    }

    record FlexForDp(String flex, String flexPosition, String dp, String dpPosition) implements MatchEvent {
        @Override
        public String text() {
            return String.format("SUBSTITUTION: FLEX %s (%s) ENTERS ON OFFENSE FOR DP %s (%s) [9-player lineup]\n",
                flex, flexPosition, dp, dpPosition);
        }
    }

    record FlexEnter(String flex, String position) implements MatchEvent {
        @Override
        public String text() {
            return String.format("SUBSTITUTION: %s (%s) ENTERS AS FLEX [10-player lineup]\n", flex, position);
        }
    }

    record DpReturn(String dp, String flex, String flexPosition) implements MatchEvent {
        @Override
        public String text() {
            return String.format("SUBSTITUTION: %s (DP) ENTERS FOR %s — FLEX RETURNS TO SPOT 10 (%s) [10-player lineup]\n",
                dp, flex, flexPosition);
        }
    }

    record DefensiveChange(String player, String position) implements MatchEvent {
        @Override
        public String text() {
            return String.format("DEFENSIVE CHANGE: %s MOVES TO %s\n", player, position);
        }
    }

    record InningScore(String awayTeam, int awayRuns, String homeTeam, int homeRuns) implements MatchEvent {
        @Override
        public String text() {
            return String.format("\n\n%s: %d\n%s: %d\n", awayTeam, awayRuns, homeTeam, homeRuns);
        }
    }

    record GameOver() implements MatchEvent {
        @Override
        public String text() {
            return "\n\nGAME OVER\n\n";
        }
    }
}
