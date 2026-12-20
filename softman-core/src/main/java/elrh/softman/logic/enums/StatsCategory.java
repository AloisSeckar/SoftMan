package elrh.softman.logic.enums;

import elrh.softman.logic.core.data.PlayerStats;

/** Roles with separate appearance and qualification counts. */
public enum StatsCategory {
    BATTING, FIELDING, PITCHING;

    /** Returns appearances in this role for the supplied stat line. */
    public int games(PlayerStats stats) {
        return switch (this) {
            case BATTING -> stats.getBG();
            case FIELDING -> stats.getFG();
            case PITCHING -> stats.getPG();
        };
    }

    /** Checks a player's totals against completed team games in the relevant seasons. */
    public boolean qualifies(PlayerStats stats, int teamGames) {
        // Batting uses decimal 2.1 PA, but 2.1 IP means two innings and one out.
        return switch (this) {
            case BATTING -> stats.getBPA() * 10L >= teamGames * 21L;
            case FIELDING -> stats.getFIP() >= teamGames * 7L;
            case PITCHING -> stats.getPIP() >= teamGames * 7L;
        };
    }
}
