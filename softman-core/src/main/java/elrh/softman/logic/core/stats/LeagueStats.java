package elrh.softman.logic.core.stats;

import elrh.softman.logic.World;
import elrh.softman.logic.core.League;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.enums.StatsCategory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;

/** Read-only queries over historical standings and completed match lines. */
public final class LeagueStats {

    private LeagueStats() {}

    private record TeamSeason(Long leagueId, Long teamId) {}

    /** Returns one total per team in the given season's league, including teams yet to play. */
    public static List<PlayerStats> teams(World world, League league) {
        var totals = new LinkedHashMap<Long, PlayerStats>();
        var standings = league.getStandings();
        for (var standing : standings) {
            var total = new PlayerStats();
            total.setTeamId(standing.getTeamId());
            total.setTeamStr(standing.getTeam());
            totals.put(standing.getTeamId(), total);
        }
        for (var player : world.getPlayers(false)) {
            for (var line : player.getStats()) {
                if (league.getId().equals(line.getLeagueId())) {
                    totals.get(line.getTeamId()).include(line);
                }
            }
        }
        // Player appearances are not team games.
        for (var standing : standings) {
            var total = totals.get(standing.getTeamId());
            total.setGames(standing.getGames());
            total.setBG(standing.getGames());
            total.setFG(standing.getGames());
            total.setPG(standing.getGames());
        }
        return List.copyOf(totals.values());
    }

    /** Returns player totals for the selected league seasons and role, optionally limited to a team and qualifiers. */
    public static List<PlayerStats> individuals(World world, List<League> seasons, Long teamId,
                                                 StatsCategory category, boolean qualified) {
        var games = new HashMap<TeamSeason, Integer>();
        for (var league : seasons) {
            for (var standing : league.getStandings()) {
                if (teamId == null || teamId.equals(standing.getTeamId())) {
                    games.put(new TeamSeason(league.getId(), standing.getTeamId()), standing.getGames());
                }
            }
        }
        var rows = new ArrayList<PlayerStats>();
        for (var player : world.getPlayers(false)) {
            var total = new PlayerStats();
            var appeared = new HashSet<TeamSeason>();
            var names = new LinkedHashSet<String>();
            int teamGames = 0;
            for (var line : player.getStats()) {
                if (category.games(line) == 0) {
                    continue;
                }
                var key = new TeamSeason(line.getLeagueId(), line.getTeamId());
                var count = games.get(key);
                if (count != null) {
                    total.include(line);
                    if (appeared.add(key)) {
                        teamGames += count;
                        names.add(line.getTeamStr());
                    }
                }
            }
            if (!appeared.isEmpty() && (!qualified || category.qualifies(total, teamGames))) {
                total.setPlayerId(player.getId());
                total.setPlayerStr(player.getPlayerInfo().getName());
                total.setTeamStr(String.join(", ", names));
                rows.add(total);
            }
        }
        return rows;
    }
}
