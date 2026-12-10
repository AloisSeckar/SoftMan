package elrh.softman.test;

import elrh.softman.logic.core.Player;
import elrh.softman.logic.core.data.PlayerStats;
import elrh.softman.logic.enums.ActivityType;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.utils.Constants;
import elrh.softman.utils.factory.PlayerFactory;
import elrh.softman.test.utils.TestUtils;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.*;

public class PlayerTest {

    private Player player;

    @BeforeEach
    void setUp() {
        player = PlayerFactory.getRandomPlayer(PlayerGender.M, 2000, 1, Constants.START_YEAR, TestUtils.getTestRandom());
    }

    @Test
    @DisplayName("increasePlayerFatigueTest")
    void increasePlayerFatigueTest() {
        int fatigue = player.getPlayerInfo().getAttributes().getFatigue();
        int endurance = player.getPlayerInfo().getAttributes().getEndurance();
        int modifier = endurance / 10;

        // + (25 - modifier)
        player.increaseFatigue(ActivityType.TRAINING);
        // + (20 - modifier)
        player.increaseFatigue(ActivityType.MATCH);

        int expectedFatigue = fatigue + (25 - modifier) + (20 - modifier);
        int actualFatigue = player.getPlayerInfo().getAttributes().getFatigue();

        assertEquals(expectedFatigue, actualFatigue,"Player's fatigue expected to be " + expectedFatigue + ", but was " + actualFatigue);

        player.getPlayerInfo().getAttributes().setFatigue(99);
        player.increaseFatigue(ActivityType.MATCH);
        actualFatigue = player.getPlayerInfo().getAttributes().getFatigue();

        assertEquals(100, actualFatigue, "Player's max fatigue is limited to 100");
    }

    @Test
    @DisplayName("decreasePlayerFatigueTest")
    void decreasePlayerFatigueTest() {
        player.getPlayerInfo().getAttributes().setFatigue(100);

        int recovery = player.getPlayerInfo().getAttributes().getRecovery();
        int modifier = recovery / 10;

        // - (10 + modifier)
        player.decreaseFatigue();
        // - (10 + modifier)
        player.decreaseFatigue();

        int expectedFatigue = 100 - (10 + modifier) - (10 + modifier);
        int actualFatigue = player.getPlayerInfo().getAttributes().getFatigue();

        assertEquals(expectedFatigue, actualFatigue, "Player's fatigue expected to be " + expectedFatigue + ", but was " + actualFatigue);

        player.getPlayerInfo().getAttributes().setFatigue(1);
        player.decreaseFatigue();
        actualFatigue = player.getPlayerInfo().getAttributes().getFatigue();

        assertEquals(0, actualFatigue, "Player's max fatigue is limited to 100");
    }

    @Test
    @DisplayName("seasonAndCareerTotalsTest")
    void seasonAndCareerTotalsTest() {
        // each season creates new league IDs; the same level and tier must still merge
        var league2025 = UUID.randomUUID();
        var league2026 = UUID.randomUUID();
        var lowerLeague = UUID.randomUUID();
        var teamA = UUID.randomUUID();
        var teamB = UUID.randomUUID();
        player.getStats().add(gameLine(2025, league2025, 1, teamA, 2, 1));
        player.getStats().add(gameLine(2025, league2025, 1, teamA, 3, 2));
        player.getStats().add(gameLine(2025, lowerLeague, 2, teamB, 4, 0));
        player.getStats().add(gameLine(2026, league2026, 1, teamA, 1, 1));

        assertEquals(List.of(2025, 2026), player.getSeasons());

        var season2025 = player.getSeasonTotal(2025);
        assertEquals(3, season2025.getGames(), "Season 2025 expected 3 games");
        assertEquals(9, season2025.getBAB(), "Season 2025 expected 9 at-bats");
        assertEquals(3, season2025.getBH(), "Season 2025 expected 3 hits");

        var rows = player.getSeasonLeagueTeamTotals();
        assertEquals(3, rows.size(), "Expected one row per season, league and team");
        assertEquals(2025, rows.get(0).getSeasonYear());
        assertEquals(league2025, rows.get(0).getLeagueId());
        assertEquals(teamA, rows.get(0).getTeamId());
        assertEquals(2, rows.get(0).getGames());
        assertEquals(lowerLeague, rows.get(1).getLeagueId());
        assertEquals(teamB, rows.get(1).getTeamId());
        assertEquals(1, rows.get(1).getGames());
        assertEquals(2026, rows.get(2).getSeasonYear());

        var leagues = player.getLeagueTotals();
        assertEquals(2, leagues.size(), "Expected one total per league level and tier");
        assertEquals(PlayerLevel.MSEN, leagues.get(0).getLeagueLevel());
        assertEquals(1, leagues.get(0).getLeagueTier());
        assertEquals(6, leagues.get(0).getBAB(), "Tier 1 expected 6 at-bats across both seasons");
        assertEquals(4, leagues.get(0).getBH(), "Tier 1 expected 4 hits across both seasons");
        assertEquals(2, leagues.get(1).getLeagueTier());
        assertEquals(4, leagues.get(1).getBAB(), "Tier 2 expected 4 at-bats");
        assertEquals(0, leagues.get(1).getBH(), "Tier 2 expected 0 hits");
    }

    private static PlayerStats gameLine(int seasonYear, UUID leagueId, int tier, UUID teamId, int atBats, int hits) {
        var line = new PlayerStats();
        line.initContext(seasonYear, leagueId, "League", PlayerLevel.MSEN, tier, teamId, "Team");
        line.setBAB(atBats);
        line.setBH(hits);
        return line;
    }

}
