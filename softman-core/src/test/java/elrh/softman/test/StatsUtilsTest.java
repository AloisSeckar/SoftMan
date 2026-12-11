package elrh.softman.test;

import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.enums.PAOutcome;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerPosition;
import elrh.softman.test.utils.TestUtils;
import elrh.softman.utils.Constants;
import elrh.softman.utils.StatsUtils;
import elrh.softman.utils.factory.PlayerFactory;
import java.util.SplittableRandom;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class StatsUtilsTest {

    @Test
    @DisplayName("handleFinishedBFStrikeoutInvariantsTest")
    void handleFinishedBFStrikeoutInvariantsTest() {
        assertOutcomeInvariants(PAOutcome.STRIKEOUT, 1, 0, 3, 3, 3);
    }

    @Test
    @DisplayName("handleFinishedBFWalkInvariantsTest")
    void handleFinishedBFWalkInvariantsTest() {
        assertOutcomeInvariants(PAOutcome.WALK, 0, 4, 4, 0, 2);
    }

    @Test
    @DisplayName("handleFinishedBFHitByPitchInvariantsTest")
    void handleFinishedBFHitByPitchInvariantsTest() {
        assertOutcomeInvariants(PAOutcome.HIT_BY_PITCH, 0, 1, 4, 0, 2);
    }

    @Test
    @DisplayName("handleFinishedBFInPlayInvariantsTest")
    void handleFinishedBFInPlayInvariantsTest() {
        assertOutcomeInvariants(PAOutcome.IN_PLAY, 1, 0, 3, 1, 3);
    }

    private void assertOutcomeInvariants(
            PAOutcome outcome, int expectedAB, int minBalls, int maxBalls, int minStrikes, int maxBaseStrikes) {
        var random = new SplittableRandom(42L);
        boolean sawFoulExtension = false;

        for (int i = 0; i < 500; i++) {
            var pitcher = new PlayerRecord();
            StatsUtils.handleFinishedBF(pitcher, outcome, random);
            var stats = pitcher.getStats();
            int pitches = stats.getPNP();
            int strikes = stats.getPNS();
            int balls = pitches - strikes;

            assertEquals(1, stats.getPBF());
            assertEquals(expectedAB, stats.getPAB());
            assertTrue(balls >= minBalls && balls <= maxBalls, outcome + " balls out of range: " + balls);
            assertTrue(strikes >= minStrikes, outcome + " strikes below minimum: " + strikes);
            if (strikes > maxBaseStrikes) {
                sawFoulExtension = true;
            }
        }

        assertTrue(sawFoulExtension, "Expected at least one " + outcome + " PA extended by foul balls");
    }

    @Test
    @DisplayName("handleFinishedBFNullGuardsTest")
    void handleFinishedBFNullGuardsTest() {
        assertDoesNotThrow(() -> StatsUtils.handleFinishedBF(null, PAOutcome.STRIKEOUT, new SplittableRandom(42L)));
        var pitcher = new PlayerRecord();
        assertDoesNotThrow(() -> StatsUtils.handleFinishedBF(pitcher, null, new SplittableRandom(42L)));
        assertEquals(0, pitcher.getStats().getPBF());
        assertEquals(0, pitcher.getStats().getPNP());
    }

    @Test
    @DisplayName("getLineupStatsTextFlexPrintedOnceTest")
    void getLineupStatsTextFlexPrintedOnceTest() {
        var random = TestUtils.getTestRandom();
        var lineup = new Lineup(UUID.randomUUID(), "Test Team", "TT", "logo");
        var fielding = PlayerPosition.getAvailablePositions(false, false);
        for (int i = 1; i <= Lineup.BATTING_SPOTS; i++) {
            var p = PlayerFactory.getRandomPlayer(PlayerGender.M, 2000, i, Constants.START_YEAR, random).getPlayerInfo();
            var pos = (i == 4) ? PlayerPosition.DESIGNATED_PLAYER : fielding.get(i < 4 ? i - 1 : i - 2);
            lineup.initPositionPlayer(i, new PlayerRecord(p, pos));
        }
        var flex = PlayerFactory.getRandomPlayer(PlayerGender.M, 2000, 10, Constants.START_YEAR, random).getPlayerInfo();
        flex.setName("Unique Flex");
        lineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(flex, fielding.get(8)));

        // FLEX enters on offense for DP, then DP returns FLEX to spot 10
        assertTrue(lineup.replacePlayer(4, flex, fielding.get(8), true, false, null).ok());
        var dp = lineup.getPositionPlayers().get(3).getFirst().getPlayer();
        assertTrue(lineup.replacePlayer(4, dp, PlayerPosition.DESIGNATED_PLAYER, true, true, null).ok());

        var text = StatsUtils.getLineupStatsText(lineup);
        long flexLines = text.lines().filter(line -> line.contains(flex.getName())).count();
        assertEquals(1, flexLines, "FLEX who batted in DP spot must be printed only once in stats table");
    }

}
