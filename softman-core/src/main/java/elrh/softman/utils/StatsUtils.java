package elrh.softman.utils;

import elrh.softman.logic.World;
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
import java.util.Locale;
import java.util.random.RandomGenerator;
import org.apache.commons.lang3.StringUtils;

public class StatsUtils {

    private static final EnumSet<PlayerPosition> FIELDING_POSITIONS = EnumSet.of(
        PITCHER, CATCHER,
        FIRST_BASE, SECOND_BASE, THIRD_BASE, SHORT_STOP,
        LEFT_FIELD, CENTER_FIELD, RIGHT_FIELD
    );

    public static void saveStats(World world, Lineup lineup) {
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
                    var player = world.getPlayerById(data.getPlayer().getPlayerId());
                    player.getStats().add(stats);
                    player.increaseFatigue(ActivityType.MATCH);
                });
            }
        }
    }

    public static String getLineupStatsText(Lineup lineup) {
        var out = new StringBuilder(String.format("\n\n%s\n", lineup.getLineupInfo().getTeamName()));
        out.append("PLAYER                         | PA | AB |  H |  R | RBI |   AVG |  O |  IP | \n");

        // FLEX may appear in both the DP spot and spot 10; print each player's stats line once
        var printed = Collections.newSetFromMap(new IdentityHashMap<PlayerStats, Boolean>());
        for (int i = 0; i < Lineup.POSITION_PLAYERS; i++) {
            var players = lineup.getPositionPlayers().get(i);
            if (Utils.listNotEmpty(players)) {
                var lines = new ArrayList<PlayerStats>();
                var names = new ArrayList<StringBuilder>();
                var lastPositions = new ArrayList<PlayerPosition>();
                players.forEach(playerRecord -> {
                    var stats = playerRecord.getStats();
                    if (printed.contains(stats)) {
                        return;
                    }
                    int idx = indexOfIdentity(lines, stats);
                    if (idx < 0) {
                        lines.add(stats);
                        names.add(new StringBuilder(playerRecord.getPlayer().getName() + ", " + playerRecord.getPosition()));
                        lastPositions.add(playerRecord.getPosition());
                    } else if (lastPositions.get(idx) != playerRecord.getPosition()) {
                        names.get(idx).append("-").append(playerRecord.getPosition());
                        lastPositions.set(idx, playerRecord.getPosition());
                    }
                });
                for (int j = 0; j < lines.size(); j++) {
                    var record = lines.get(j);
                    printed.add(record);
                    var indent = j > 0 ? "  " : "";
                    out.append(StringUtils.rightPad(indent + names.get(j), 30, " ")).append(" | ");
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
        out.append("\nPITCHING\n");
        out.append("PLAYER                           |   IP |   ERA | BF | AB |  H | 2B | 3B | HR |  R | ER | SF | BB | HP |  K | WP |  NP |   S |\n");
        var pitchers = Collections.newSetFromMap(new IdentityHashMap<PlayerStats, Boolean>());
        for (var spot : lineup.getPositionPlayers()) {
            if (Utils.listNotEmpty(spot)) {
                for (var player : spot) {
                    var stats = player.getStats();
                    if (stats.getPG() == 0 || !pitchers.add(stats)) {
                        continue;
                    }
                    out.append(StringUtils.rightPad(player.getPlayer().getName(), 30, " "));
                    String decision = stats.getPW() > 0 ? "W" : stats.getPL() > 0 ? "L" : stats.getPS() > 0 ? "S" : "";
                    out.append(String.format(" %1s | %4s | %5s | %2d | %2d | %2d | %2d | %2d | %2d | %2d | %2d | %2d | %2d | %2d | %2d | %2d | %3d | %3d |%n",
                        decision, getIP(stats.getPIP()), getERA(stats.getPER(), stats.getPIP()),
                        stats.getPBF(), stats.getPAB(), stats.getPH(), stats.getP2B(), stats.getP3B(), stats.getPHR(),
                        stats.getPR(), stats.getPER(), stats.getPSF(), stats.getPBB(), stats.getPHP(), stats.getPK(),
                        stats.getPWP(), stats.getPNP(), stats.getPNS()));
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
        return bAB > 0 ? String.format(Locale.ROOT, "%.3f", (float) bH / bAB) : "0.000";
    }

    public static String getSLG(int bAB, int bH, int b2B, int b3B, int bHR) {
        if (bAB > 0) {
            var totalBases = bH + b2B + 2 * b3B + 3 * bHR;
            return String.format("%.3f", (float) totalBases / bAB);
        } else {
            return "0,000";
        }
    }

    public static String getERA(int earnedRuns, int pitchingOuts) {
        return String.format(Locale.ROOT, "%.2f", pitchingOuts > 0
            ? (float) earnedRuns * Constants.INNINGS * 3 / pitchingOuts : 0f);
    }

    public static String getIP(int outs) {
        return String.format("%d.%d", outs / 3, outs % 3);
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

    /**
     * Records a defensive appearance for the active fielders and pitcher.
     *
     * @param lineup lineup currently on defense
     */
    public static void recordFieldingAppearance(Lineup lineup) {
        for (int i = 1; i <= Lineup.POSITION_PLAYERS; i++) {
            var fielder = lineup.getCurrentBatter(i);
            if (fielder != null && FIELDING_POSITIONS.contains(fielder.getPosition())) {
                fielder.getStats().setFG(1);
                if (fielder.getPosition() == PITCHER) {
                    fielder.getStats().setPG(1);
                }
            }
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
                if (fielder.getPosition() == PITCHER) {
                    fielder.getStats().inc(PIP);
                }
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
     * Records a finished batter faced and an optional at-bat.
     *
     * @param pitcher pitcher who faced the batter (ignored if null)
     * @param outcome plate appearance outcome determining whether an at-bat is charged
     */
    public static void handleFinishedBF(PlayerRecord pitcher, PAOutcome outcome) {
        if (pitcher == null || outcome == null) {
            return;
        }
        pitcher.getStats().inc(PBF);
        if (outcome.isAtBat()) {
            pitcher.getStats().inc(PAB);
        }
    }
}
