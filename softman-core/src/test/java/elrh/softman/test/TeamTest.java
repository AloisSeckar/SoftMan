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

}
