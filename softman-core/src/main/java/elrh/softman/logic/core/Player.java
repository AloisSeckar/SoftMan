package elrh.softman.logic.core;

import elrh.softman.logic.core.data.PlayerAttributes;
import elrh.softman.logic.core.data.PlayerInfo;
import elrh.softman.logic.AssociationManager;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.enums.PlayerLevel;
import java.util.ArrayList;
import java.util.UUID;

import elrh.softman.logic.enums.ActivityType;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Data;

@Data
public class Player {

    private PlayerInfo playerInfo = new PlayerInfo();

    // single-game lines only; season and career totals are derived from them
    private final ArrayList<PlayerStats> stats = new ArrayList<>();

    private record SeasonLeagueTeam(int seasonYear, UUID leagueId, UUID teamId) {
    }

    private record LevelTier(PlayerLevel level, int tier) {
    }

    public UUID getId() {
        return playerInfo.getPlayerId();
    }

    public boolean isActive() {
        return getPlayerInfo().getRegistered() == AssociationManager.getInstance().getClock().getYear();
    }

    public void register() {
        AssociationManager.getInstance().registerPlayer(this);
    }

    // years with at least one played game, ascending
    public List<Integer> getSeasons() {
        return stats.stream().map(PlayerStats::getSeasonYear).distinct().sorted().toList();
    }

    public PlayerStats getSeasonTotal(int year) {
        var lines = stats.stream().filter(s -> s.getSeasonYear() == year).toList();
        return sum(lines, "Season total");
    }

    // one total per (season, league, team), ascending by season; keeps the order of first appearance within a season
    public List<PlayerStats> getSeasonLeagueTeamTotals() {
        var groups = stats.stream().collect(Collectors.groupingBy(
            s -> new SeasonLeagueTeam(s.getSeasonYear(), s.getLeagueId(), s.getTeamId()), LinkedHashMap::new, Collectors.<PlayerStats>toList()));
        return groups.entrySet().stream()
            .sorted(Comparator.comparingInt(e -> e.getKey().seasonYear()))
            .map(e -> {
                var first = e.getValue().getFirst();
                var total = sum(e.getValue(), "");
                total.initContext(first.getSeasonYear(), first.getLeagueId(), first.getLeagueStr(),
                    first.getLeagueLevel(), first.getLeagueTier(), first.getTeamId(), first.getTeamStr());
                return total;
            })
            .toList();
    }

    // one total per league level and tier across seasons, in order of first appearance
    public List<PlayerStats> getLeagueTotals() {
        var groups = stats.stream().collect(Collectors.groupingBy(
            s -> new LevelTier(s.getLeagueLevel(), s.getLeagueTier()), LinkedHashMap::new, Collectors.<PlayerStats>toList()));
        return groups.values().stream()
            .map(lines -> {
                var first = lines.getFirst();
                var total = sum(lines, "");
                total.setLeagueStr(first.getLeagueStr());
                total.setLeagueLevel(first.getLeagueLevel());
                total.setLeagueTier(first.getLeagueTier());
                return total;
            })
            .toList();
    }

    private static PlayerStats sum(List<PlayerStats> lines, String label) {
        var total = new PlayerStats();
        total.setMatchStr(label);
        lines.forEach(total::include);
        return total;
    }

    public void increaseFatigue(ActivityType activity) {
        PlayerAttributes attributes = playerInfo.getAttributes();
        int actualFatigue = activity.getBaseFatigue() - (attributes.getEndurance() / 10);
        attributes.setFatigue(Math.min(attributes.getFatigue() + actualFatigue, 100));
    }

    public void decreaseFatigue() {
        PlayerAttributes attributes = playerInfo.getAttributes();
        if (attributes.getFatigue() == 0) {
            return;
        }
        int baseRecovery = 10;
        int actualRecovery = baseRecovery + (attributes.getRecovery() / 10);
        attributes.setFatigue(Math.max(attributes.getFatigue() - actualRecovery, 0));
    }

}
