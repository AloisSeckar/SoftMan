package elrh.softman.test;

import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.enums.PAOutcome;
import elrh.softman.utils.StatsUtils;
import java.util.SplittableRandom;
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

}
