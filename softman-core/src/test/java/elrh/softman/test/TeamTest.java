package elrh.softman.test;

import elrh.softman.logic.core.*;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.test.utils.TestUtils;
import static elrh.softman.test.utils.TestUtils.ELEMENT_NAME;
import elrh.softman.utils.Constants;
import elrh.softman.utils.factory.PlayerFactory;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class TeamTest {
    private static final int AGE_30 = Constants.START_YEAR - 30;
    private static final int AGE_10 = Constants.START_YEAR - 10;

    @Test
    @DisplayName("addingPlayersTest")
    void addingPlayersTest() {
        var club = TestUtils.getTestClub();
        var teamMSEN = new Team(PlayerLevel.MSEN, ELEMENT_NAME, club);
        var teamMU12 = new Team(PlayerLevel.MU12, ELEMENT_NAME, club);
        var teamFSEN = new Team(PlayerLevel.FSEN, ELEMENT_NAME, club);
        var teamFU12 = new Team(PlayerLevel.FU12, ELEMENT_NAME, club);

        var random = TestUtils.getTestRandom();
        var playerMSEN = PlayerFactory.getRandomPlayer(PlayerGender.M, AGE_30, 1, Constants.START_YEAR, random).getPlayerInfo();
        var playerMJUN = PlayerFactory.getRandomPlayer(PlayerGender.M, AGE_10, 2, Constants.START_YEAR, random).getPlayerInfo();
        var playerFSEN = PlayerFactory.getRandomPlayer(PlayerGender.F, AGE_30, 3, Constants.START_YEAR, random).getPlayerInfo();
        var playerFJUN = PlayerFactory.getRandomPlayer(PlayerGender.F, AGE_10, 4, Constants.START_YEAR, random).getPlayerInfo();

        var result = teamMSEN.addPlayer(playerMSEN, Constants.START_YEAR);
        assertTrue(result.ok(), "Senior M player should be added into senior M team");
        result = teamMSEN.addPlayer(playerMJUN, Constants.START_YEAR);
        assertFalse(result.ok(), "Junior M player shouldn't be added into senior M team");
        result = teamMSEN.addPlayer(playerFSEN, Constants.START_YEAR);
        assertFalse(result.ok(), "Senior F player shouldn't be added into senior M team");
        result = teamMSEN.addPlayer(playerFJUN, Constants.START_YEAR);
        assertFalse(result.ok(), "Junior F player shouldn't be added into senior M team");

        result = teamMU12.addPlayer(playerMSEN, Constants.START_YEAR);
        assertFalse(result.ok(), "Senior M player shouldn't be added into junior M team");
        result = teamMU12.addPlayer(playerMJUN, Constants.START_YEAR);
        assertTrue(result.ok(), "Junior M player should be added into junior M team");
        result = teamMU12.addPlayer(playerFSEN, Constants.START_YEAR);
        assertFalse(result.ok(), "Senior F player shouldn't be added into junior M team");
        result = teamMU12.addPlayer(playerFJUN, Constants.START_YEAR);
        assertFalse(result.ok(), "Junior F player shouldn't be added into junior M team");

        result = teamFSEN.addPlayer(playerMSEN, Constants.START_YEAR);
        assertFalse(result.ok(), "Senior M player shouldn't be added into senior F team");
        result = teamFSEN.addPlayer(playerMJUN, Constants.START_YEAR);
        assertFalse(result.ok(), "Junior M player shouldn't be added into senior F team");
        result = teamFSEN.addPlayer(playerFSEN, Constants.START_YEAR);
        assertTrue(result.ok(), "Senior F player should be added into senior F team");
        result = teamFSEN.addPlayer(playerFJUN, Constants.START_YEAR);
        assertFalse(result.ok(), "Junior F player shouldn't be added into senior F team");

        result = teamFU12.addPlayer(playerMSEN, Constants.START_YEAR);
        assertFalse(result.ok(), "Senior M player shouldn't be added into junior F team");
        result = teamFU12.addPlayer(playerMJUN, Constants.START_YEAR);
        assertFalse(result.ok(), "Junior M player shouldn't be added into junior F team");
        result = teamFU12.addPlayer(playerFSEN, Constants.START_YEAR);
        assertFalse(result.ok(), "Senior F player shouldn't be added into junior F team");
        result = teamFU12.addPlayer(playerFJUN, Constants.START_YEAR);
        assertTrue(result.ok(), "Junior F player should be added into junior F team");
    }

    @Test
    @DisplayName("randomizeLineupRespectsDpFlexRulesTest")
    void randomizeLineupRespectsDpFlexRulesTest() {
        var club = TestUtils.getTestClub();
        var team = new Team(PlayerLevel.MSEN, ELEMENT_NAME, club);
        var random = TestUtils.getTestRandom();
        for (int i = 1; i <= 20; i++) {
            team.addPlayer(PlayerFactory.getRandomPlayer(PlayerGender.M, AGE_30, i, Constants.START_YEAR, random).getPlayerInfo(),
                Constants.START_YEAR);
        }

        int dpCount = 0;
        for (int run = 0; run < 50; run++) {
            team.randomizeLineup(random);
            var lineup = team.getDefaultLineup();
            assertTrue(lineup.checkComplete().ok(), "randomized lineup must pass checkComplete: " + lineup.checkComplete().message());
            assertTrue(lineup.checkDefense().ok(), "randomized lineup must pass checkDefense: " + lineup.checkDefense().message());
            if (lineup.startedWithDP()) {
                dpCount++;
                assertTrue(lineup.getDpSpot() >= 1 && lineup.getDpSpot() <= Lineup.BATTING_SPOTS, "DP must be in spots 1-9");
                var flex = lineup.getCurrentBatter(Lineup.FLEX_SPOT);
                assertNotNull(flex, "FLEX must be filled in spot 10");
                assertTrue(flex.getPosition().isFielding(), "FLEX must play a fielding position");
                assertEquals(flex.getPlayer(), team.getFielder(flex.getPosition()), "getFielder must find FLEX in spot 10");
                assertNull(lineup.getSubstitutes()[Lineup.SUBSTITUTES - 1], "8th substitute must be empty with DP/FLEX");
            }
        }
        assertTrue(dpCount > 0 && dpCount < 50, "randomizer should generate both DP and non-DP lineups");
    }

    @Test
    @DisplayName("randomizeLineupSmallRosterDoesNotCrashTest")
    void randomizeLineupSmallRosterDoesNotCrashTest() {
        var club = TestUtils.getTestClub();
        var team = new Team(PlayerLevel.MSEN, ELEMENT_NAME, club);
        var random = TestUtils.getTestRandom();
        for (int i = 1; i <= 9; i++) {
            team.addPlayer(PlayerFactory.getRandomPlayer(PlayerGender.M, AGE_30, i, Constants.START_YEAR, random).getPlayerInfo(),
                Constants.START_YEAR);
        }

        team.randomizeLineup(random);
        var lineup = team.getDefaultLineup();
        assertTrue(lineup.checkComplete().ok(), "9-player roster should produce a valid 9-player lineup");
        assertFalse(lineup.startedWithDP(), "9-player roster cannot declare DP/FLEX");
    }

}
