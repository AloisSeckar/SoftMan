package elrh.softman.test;

import elrh.softman.logic.Result;
import elrh.softman.logic.World;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.test.utils.TestUtils;
import static elrh.softman.test.utils.TestUtils.ELEMENT_NAME;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ClubTest {

    private World world;
    private Club club;

    @BeforeEach
    void setUp() {
        world = new World();
        club = TestUtils.getTestClub();
    }

    @Test
    @Order(1)
    @DisplayName("isActiveTest")
    void isActiveTest() {
        assertFalse(club.isActive(world.getClock().getYear()), "initially club shouldn't be active");
        world.registerClub(club);
        assertTrue(club.isActive(world.getClock().getYear()), "club should be active after registration");
        world.getClock().nextYear();
        assertFalse(club.isActive(world.getClock().getYear()), "club shouldn't be active after advancing to next year");
    }

    @Test
    @Order(2)
    @DisplayName("formTeamTest")
    void formTeamTest() {
        assertEquals(0, club.getTeams().size(), "initially there should be 0 teams in club");

        Result result = club.formTeam(PlayerLevel.MU18, world);
        assertTrue(result.ok(), "team 'MU18 A' should be formed");
        result = club.formTeam(PlayerLevel.MU18, world);
        assertTrue(result.ok(), "team 'MU18 B' should be formed");
        result = club.formTeam(PlayerLevel.MU18, world);
        assertTrue(result.ok(), "team 'MU18 C' should be formed");
        result = club.formTeam(PlayerLevel.MU18, world);
        assertFalse(result.ok(), "team 'MU18 D' shouldn't be formed (max 3 teams per level)");

        List<Team> teams = club.getTeams();
        assertEquals(3, teams.size(), "there should be exactly 3 team in club now");
        assertTrue(teams.get(0).getTeamInfo().getName().contains(ELEMENT_NAME), "1st team's name should contain club name ('" + ELEMENT_NAME + "')");
        assertTrue(teams.get(1).getTeamInfo().getName().endsWith("B"), "2nd team's name should end with 'B'");
        assertTrue(teams.get(2).getTeamInfo().getName().contains("U18"), "3rd team's name should contain 'U18'");
    }

    @Test
    @Order(3)
    @DisplayName("getTeamsTest")
    void getTeamsTest() {
        club.formTeam(PlayerLevel.MSEN, world);
        club.formTeam(PlayerLevel.MSEN, world);

        assertEquals(2, club.getTeams().size(), "there should be 2 teams in club");

        var teamIds = club.getTeamIds();
        assertTrue(teamIds.contains(club.getTeams().get(0).getId()), "1st formed team should be among team IDs");
        assertFalse(teamIds.contains(UUID.randomUUID()), "an unknown ID shouldn't be among team IDs");
    }

    @Test
    @Order(4)
    @DisplayName("getTeamByIdTest")
    void getTeamByIdTest() {
        assertNull(club.getTeamById(UUID.randomUUID()), "there should be no team with an unknown ID");
        club.formTeam(PlayerLevel.MSEN, world);
        var teamId = club.getTeams().get(0).getId();
        assertNotNull(club.getTeamById(teamId), "team should be found by its own ID");
    }
}
