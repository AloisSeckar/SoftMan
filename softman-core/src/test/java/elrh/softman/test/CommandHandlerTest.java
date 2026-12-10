package elrh.softman.test;

import elrh.softman.logic.World;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.test.utils.TestUtils;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.*;

public class CommandHandlerTest {

    private World world;

    @BeforeEach
    void setUp() {
        world = new World();
    }

    @Test
    @DisplayName("setLineupForUnknownTeamRejectedTest")
    void setLineupForUnknownTeamRejectedTest() {
        var result = world.execute(new Command.SetLineup(UUID.randomUUID(), null));
        assertFalse(result.ok(), "lineup of an unknown team must be rejected");
    }

    @Test
    @DisplayName("setLineupForUnmanagedTeamRejectedTest")
    void setLineupForUnmanagedTeamRejectedTest() {
        world.createNewLeague(TestUtils.ELEMENT_NAME, PlayerLevel.MSEN, 1);
        var league = world.getLeagues(elrh.softman.utils.Constants.START_YEAR).get(0);
        world.registerTeamIntoLeague(league.getId(), new Team(PlayerLevel.MSEN, "TestTeam", TestUtils.getTestClub()));
        var team = league.getTeams().get(0);

        var result = world.execute(new Command.SetLineup(team.getId(), null));
        assertFalse(result.ok(), "lineup of a team the user does not manage must be rejected");
    }

    @Test
    @DisplayName("playMatchForUnknownMatchRejectedTest")
    void playMatchForUnknownMatchRejectedTest() {
        var result = world.execute(new Command.PlayMatch(UUID.randomUUID(), Command.PlayMatch.Scope.PLAY));
        assertFalse(result.ok(), "play command for an unknown match must be rejected");
    }

    @Test
    @DisplayName("substituteForUnknownMatchRejectedTest")
    void substituteForUnknownMatchRejectedTest() {
        var result = world.execute(new Command.Substitute(UUID.randomUUID(), UUID.randomUUID(), 1, null, null));
        assertFalse(result.ok(), "substitution in an unknown match must be rejected");
    }

    @Test
    @DisplayName("liveSimulatorForUnknownMatchIsNullTest")
    void liveSimulatorForUnknownMatchIsNullTest() {
        assertNull(world.getLiveSimulator(UUID.randomUUID()), "no simulator exists for an unknown match");
    }
}
