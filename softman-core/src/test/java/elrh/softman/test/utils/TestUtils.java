package elrh.softman.test.utils;

import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.Match;
import elrh.softman.logic.core.data.MatchInfo;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.random.RandomGenerator;

public class TestUtils {

    public static final String ELEMENT_NAME = "Test";

    private static final long TEST_SEED = 42L;

    // fixed seed so generated players and rolls are the same on every run
    public static RandomGenerator getTestRandom() {
        return new SplittableRandom(TEST_SEED);
    }

    public static Club getTestClub() {
        return new Club(ELEMENT_NAME, ELEMENT_NAME.substring(0, 3), ELEMENT_NAME, ELEMENT_NAME);
    }

    public static Match getTestMatch() {
        var matchNumber = 101;
        var mockMatchInfo = new MatchInfo();
        mockMatchInfo.setMatchNumber(matchNumber);
        mockMatchInfo.setStadium(ELEMENT_NAME);
        var teamId = UUID.randomUUID();
        var mockAway = new Lineup(teamId, "a", "a", "a");
        var mockHome = new Lineup(teamId, "a", "a", "a");
        return new Match(mockMatchInfo, mockAway, mockHome);
    }

}
