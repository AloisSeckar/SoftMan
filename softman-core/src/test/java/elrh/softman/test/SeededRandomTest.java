package elrh.softman.test;

import elrh.softman.logic.World;
import elrh.softman.utils.SimUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class SeededRandomTest {

    @Test
    void sameSeedAndMatchIdGiveSameSequenceTest() {
        var matchId = UUID.randomUUID();
        assertEquals(drawSequence(new World(42L).getMatchRandom(matchId), 10),
            drawSequence(new World(42L).getMatchRandom(matchId), 10));
    }

    @Test
    void differentSeedOrMatchIdChangesSequenceTest() {
        var matchId = UUID.randomUUID();
        var base = drawSequence(new World(42L).getMatchRandom(matchId), 10);
        assertNotEquals(base, drawSequence(new World(43L).getMatchRandom(matchId), 10));
        assertNotEquals(base, drawSequence(new World(42L).getMatchRandom(UUID.randomUUID()), 10));
    }

    @Test
    void restoredSeedReproducesWorldRandomTest() {
        var original = new World(42L);
        var restored = new World(7L);
        restored.restoreSeed(original.getSeed());
        assertEquals(drawSequence(original.getRandom(), 10), drawSequence(restored.getRandom(), 10));
    }

    @Test
    void outcomesIgnoreOtherGeneratorsTest() {
        var expected = rollOutcomes(new SplittableRandom(42L), 20);
        var seeded = new SplittableRandom(42L);
        var other = new SplittableRandom(7L);
        var actual = new ArrayList<String>();
        for (int i = 0; i < 20; i++) {
            rollOutcomes(other, 3);
            actual.addAll(rollOutcomes(seeded, 1));
        }
        assertEquals(expected, actual);
    }

    private static List<Long> drawSequence(RandomGenerator random, int count) {
        var draws = new ArrayList<Long>();
        for (int i = 0; i < count; i++) {
            draws.add(random.nextLong());
        }
        return draws;
    }

    private static List<String> rollOutcomes(RandomGenerator random, int count) {
        var outcomes = new ArrayList<String>();
        for (int i = 0; i < count; i++) {
            outcomes.add(SimUtils.getPseudoRandomPitchOutcome(0, random) + "|" + SimUtils.getPseudoRandomPlayOutcome(0, random));
        }
        return outcomes;
    }

}
