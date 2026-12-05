package elrh.softman.test;

import elrh.softman.logic.World;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.managers.UserManager;
import elrh.softman.test.utils.TestUtils;
import elrh.softman.utils.Constants;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class UserManagerTest {

    private World world;
    private UserManager user;

    @BeforeEach
    void setUp() {
        world = new World();
        user = world.getUser();
    }

    @Test
    @DisplayName("userManagesTeamTest")
    void userManagesTeamTest() {
        assertFalse(user.userManagesTeam(java.util.UUID.randomUUID()), "unknown team shouldn't be managed by the user");

        var club = TestUtils.getTestClub();
        club.formTeam(PlayerLevel.MSEN, world);

        var teamId = club.getTeams().get(0).getId();

        assertFalse(user.userManagesTeam(teamId), "team shouldn't be managed by the user yet");

        user.setActiveClub(club);
        assertTrue(user.userManagesTeam(teamId), "team should be managed by the user now");
    }

    @Test
    @DisplayName("resetClearsFocusAndLeagueTest")
    void resetClearsFocusAndLeagueTest() {
        world.createNewLeague(TestUtils.ELEMENT_NAME, PlayerLevel.MSEN, 1);
        var league = world.getLeagues(Constants.START_YEAR).getFirst();

        var club = TestUtils.getTestClub();
        club.formTeam(PlayerLevel.MSEN, world);
        var team = club.getTeams().getFirst();
        world.registerTeamIntoLeague(league.getId(), team);

        user.setActiveClub(club);
        user.setFocusedClub(club);
        user.setFocusedTeam(team);
        assertNotNull(user.getFocusedLeague(), "focused league should be set from team");

        user.reset();
        assertNull(user.getActiveClub(), "active club should be cleared");
        assertNull(user.getFocusedClub(), "focused club should be cleared");
        assertNull(user.getFocusedTeam(), "focused team should be cleared");
        assertNull(user.getFocusedLeague(), "focused league should be cleared");
    }

}
