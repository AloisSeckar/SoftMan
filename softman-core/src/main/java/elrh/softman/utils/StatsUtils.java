package elrh.softman.utils;

import elrh.softman.logic.AssociationManager;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.enums.ActivityType;
import elrh.softman.logic.enums.PAOutcome;
import elrh.softman.logic.enums.PlayerPosition;
import static elrh.softman.logic.enums.PlayerPosition.*;
import elrh.softman.logic.enums.StatsType;
import static elrh.softman.logic.enums.StatsType.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Random;
import java.util.random.RandomGenerator;
import org.apache.commons.lang3.StringUtils;

public class StatsUtils {

    private static final double FOUL_PROBABILITY = 0.35;
    private static final Random RANDOM = new Random();

    private static final EnumSet<PlayerPosition> FIELDING_POSITIONS = EnumSet.of(
        PITCHER, CATCHER,
        FIRST_BASE, SECOND_BASE, THIRD_BASE, SHORT_STOP,
        LEFT_FIELD, CENTER_FIELD, RIGHT_FIELD
    );

    public static void saveStats(Lineup lineup) {
        // several records of one player share the same stats object
        var saved = Collections.newSetFromMap(new IdentityHashMap<PlayerStats, Boolean>());
        for (int i = 0; i < Lineup.POSITION_PLAYERS; i++) {
            var current = lineup.getPositionPlayers().get(i);
            if (Utils.listNotEmpty(current)) {
                current.forEach(data -> {
                    var stats = data.getStats();
                    if (!saved.add(stats)) {
                        return;
                    }
                    var player = AssociationManager.getInstance().getPlayerById(data.getPlayer().getPlayerId());
                    player.getStats().add(stats);
                    player.increaseFatigue(ActivityType.MATCH);
                });
            }
        }
    }

    public static String getLineupStatsText(Lineup lineup) {
        var out = new StringBuilder(String.format("\n\n%s\n", lineup.getLineupInfo().getTeamName()));
        out.append("PLAYER                         | PA | AB |  H |  R | RBI |   AVG |  O |  IP | \n");

        for (int i = 0; i < Lineup.POSITION_PLAYERS; i++) {
            var players = lineup.getPositionPlayers().get(i);
            if (Utils.listNotEmpty(players)) {
                // records of one player share a stats line, print it once with all his positions
                var lines = new ArrayList<PlayerStats>();
                var names = new ArrayList<StringBuilder>();
                players.forEach(playerRecord -> {
                    var stats = playerRecord.getStats();
                    int idx = indexOfIdentity(lines, stats);
                    if (idx < 0) {
                        lines.add(stats);
                        names.add(new StringBuilder(playerRecord.getPlayer().getName() + ", " + playerRecord.getPosition()));
                    } else {
                        names.get(idx).append("-").append(playerRecord.getPosition());
                    }
                });
                for (int j = 0; j < lines.size(); j++) {
                    var indent = j > 0 ? "  " : "";
                    out.append(StringUtils.rightPad(indent + names.get(j), 30, " ")).append(" | ");
                    var record = lines.get(j);
                    out.append(StringUtils.leftPad(String.valueOf(record.getBPA()), 2)).append(" | ");
                    out.append(StringUtils.leftPad(String.valueOf(record.getBAB()), 2)).append(" | ");
                    out.append(StringUtils.leftPad(String.valueOf(record.getBH()), 2)).append(" | ");
                    out.append(StringUtils.leftPad(String.valueOf(record.getBR()), 2)).append(" | ");
                    out.append(StringUtils.leftPad(String.valueOf(record.getBRB()), 3)).append(" | ");
                    out.append(getAVG(record.getBAB(), record.getBH())).append(" | ");
                    out.append(StringUtils.leftPad(String.valueOf(record.getFPO()), 2)).append(" | ");
                    out.append(getIP(record.getFIP())).append(" | \n");
                }
            }
        }
        return out.toString();
    }

    private static int indexOfIdentity(ArrayList<PlayerStats> list, PlayerStats stats) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == stats) {
                return i;
            }
        }
        return -1;
    }

    public static String getAVG(int bAB, int bH) {
        return bAB > 0 ? String.format("%.3f", (float) bH / bAB) : "0,000";
    }

    public static String getSLG(int bAB, int bH, int b2B, int b3B, int bHR) {
        if (bAB > 0) {
            var totalBases = bH + b2B + b3B + bHR;
            return String.format("%.3f", (float) totalBases / bAB);
        } else {
            return "0,000";
        }
    }

    public static String getERA(int pER) {
        return String.format("%.3f", (float) pER / Constants.INNINGS);
    }

    public static String getIP(int fIP) {
        return String.format("%d.%d", fIP / 3, fIP % 3);
    }

    public static String getFLD(int fPO, int fA, int fE) {
        var chances = fPO + fA + fE;
        return chances > 0 ? String.format("%.3f", 1 - ((float) fE / chances)) : "0,000";
    }

    public static void incAB(PlayerRecord batter) {
        if (batter != null) {
            batter.getStats().inc(BPA);
            batter.getStats().inc(BAB);
        }
    }

    public static void incH(PlayerRecord batter) {
        if (batter != null) {
            incAB(batter);
            batter.getStats().inc(BH);
        }
    }

    public static void incK(PlayerRecord batter) {
        if (batter != null) {
            incAB(batter);
            batter.getStats().inc(BK);
        }
    }

    public static void incIP(Lineup lineup) {
        if (lineup == null) {
            return;
        }
        for (int i = 1; i <= Lineup.POSITION_PLAYERS; i++) {
            var fielder = lineup.getCurrentBatter(i);
            if (fielder != null && FIELDING_POSITIONS.contains(fielder.getPosition())) {
                fielder.getStats().inc(FIP);
            }
        }
    }

    public static void incFielding(Lineup fieldingLineup, PlayerPosition pos, StatsType stat) {
        var fielder = fieldingLineup.getCurrentPositionPlayer(pos);
        if (fielder != null) {
            fielder.getStats().inc(stat);
        }
    }

    /**
     * Records a finished batter faced, optional at-bat, and simulated pitch and strike counts for the pitcher.
     *
     * @param pitcher pitcher who faced the batter (ignored if null)
     * @param outcome plate appearance outcome determining valid ball and strike ranges
     */
    public static void handleFinishedBF(PlayerRecord pitcher, PAOutcome outcome) {
        handleFinishedBF(pitcher, outcome, RANDOM);
    }

    /**
     * Records a finished batter faced, optional at-bat, and simulated pitch and strike counts using the given RNG.
     *
     * @param pitcher pitcher who faced the batter (ignored if null)
     * @param outcome plate appearance outcome determining valid ball and strike ranges
     * @param random  random generator for ball, strike, and foul-ball rolls
     */
    public static void handleFinishedBF(PlayerRecord pitcher, PAOutcome outcome, RandomGenerator random) {
        if (pitcher == null || outcome == null) {
            return;
        }
        pitcher.getStats().inc(PBF);
        if (outcome.isAtBat()) {
            pitcher.getStats().inc(PAB);
        }
        int balls = random.nextInt(outcome.getMinBalls(), outcome.getMaxBalls() + 1);
        int strikes = random.nextInt(outcome.getMinStrikes(), outcome.getMaxBaseStrikes() + 1);
        if (strikes == outcome.getMaxBaseStrikes()) {
            // two-strike counts can be extended indefinitely by foul balls
            while (random.nextDouble() < FOUL_PROBABILITY) {
                strikes++;
            }
        }
        incNP(pitcher, balls + strikes, strikes);
    }

    private static void incNP(PlayerRecord pitcher, int pitches, int strikes) {
        for (int i = 0; i < pitches; i++) {
            pitcher.getStats().inc(PNP);
        }
        for (int i = 0; i < strikes; i++) {
            pitcher.getStats().inc(PNS);
        }
    }
}
