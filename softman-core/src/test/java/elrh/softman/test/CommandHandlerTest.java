package elrh.softman.test;

import elrh.softman.logic.World;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.core.Club;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.Team;
import elrh.softman.logic.core.data.PlayerRecord;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.enums.PlayerPosition;
import elrh.softman.test.utils.TestUtils;
import elrh.softman.utils.Constants;
import elrh.softman.utils.factory.PlayerFactory;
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
    @DisplayName("dpPlayDefenseForFlexForUnknownMatchRejectedTest")
    void dpPlayDefenseForFlexForUnknownMatchRejectedTest() {
        var result = world.execute(new Command.DpPlayDefenseForFlex(UUID.randomUUID(), UUID.randomUUID()));
        assertFalse(result.ok(), "DP-for-FLEX in an unknown match must be rejected");
    }

    @Test
    @DisplayName("liveSimulatorForUnknownMatchIsNullTest")
    void liveSimulatorForUnknownMatchIsNullTest() {
        assertNull(world.getLiveSimulator(UUID.randomUUID()), "no simulator exists for an unknown match");
    }

    @Test
    @DisplayName("liveDpFlexCommandsEndToEndTest")
    void liveDpFlexCommandsEndToEndTest() {
        world.createNewLeague(TestUtils.ELEMENT_NAME, PlayerLevel.MSEN, 1);
        var league = world.getLeagues(Constants.START_YEAR).get(0);

        var homeClub = new Club("Home Club", "HMC", "City", "Park");
        var awayClub = new Club("Away Club", "AWC", "City", "Park");
        world.registerClub(homeClub);
        world.registerClub(awayClub);
        world.getUser().setActiveClub(homeClub);

        var homeTeam = new Team(PlayerLevel.MSEN, "Home A", homeClub);
        var awayTeam = new Team(PlayerLevel.MSEN, "Away A", awayClub);
        populateDpTeam(homeTeam, 1);
        populateDpTeam(awayTeam, 100);
        homeClub.restoreTeam(homeTeam);
        awayClub.restoreTeam(awayTeam);
        world.registerTeamIntoLeague(league.getId(), homeTeam);
        world.registerTeamIntoLeague(league.getId(), awayTeam);
        league.scheduleMatches(world);

        // find a scheduled match where homeTeam is home (starts on defense in top of inning 1)
        var match = world.getAllMatches().stream()
            .filter(m -> m.getHomeLineup().getLineupInfo().getTeamId().equals(homeTeam.getId()))
            .findFirst().orElseThrow();
        world.getClock().restore(match.getMatchInfo().getMatchDay(), match.getMatchInfo().getMatchDay());

        // start the match with one play (homeTeam is fielding in top of inning 1)
        assertTrue(world.execute(new Command.PlayMatch(match.getId(), Command.PlayMatch.Scope.PLAY)).ok());
        var homeLineup = match.getHomeLineup();
        assertTrue(homeLineup.startedWithDP());
        assertEquals(1, homeLineup.getDpSpot());

        // 3.2.4(b)(i): DP takes 2nd spot's fielding position -> spot 2 becomes OPO
        var spot2Pos = homeLineup.getCurrentBatter(2).getPosition();
        assertTrue(world.execute(new Command.ChangePosition(match.getId(), homeTeam.getId(), 1, spot2Pos)).ok());
        assertEquals(PlayerPosition.OFFENSIVE_ONLY, homeLineup.getCurrentBatter(2).getPosition());
        assertTrue(homeLineup.checkDefense().ok());

        // 3.2.4(b)(ii)-(iii): DP plays defense for FLEX -> lineup drops to 9, former OPO returns to defense
        assertTrue(world.execute(new Command.DpPlayDefenseForFlex(match.getId(), homeTeam.getId())).ok());
        assertFalse(homeLineup.isFlexActive());
        assertEquals(9, homeLineup.getActivePlayerCount());
        assertTrue(homeLineup.checkDefense().ok());

        // 3.2.4(b)(iv): original FLEX re-enters spot 10 -> reverts to 10 players
        var origFlex = homeLineup.getPositionPlayers().get(Lineup.FLEX_SPOT - 1).getFirst().getPlayer();
        var flexTargetPos = homeLineup.getCurrentBatter(1).getPosition();
        assertTrue(world.execute(new Command.Substitute(match.getId(), homeTeam.getId(), Lineup.FLEX_SPOT, origFlex, flexTargetPos, false)).ok());
        assertTrue(homeLineup.isFlexActive());
        assertEquals(PlayerPosition.DESIGNATED_PLAYER, homeLineup.getCurrentBatter(1).getPosition());
        assertTrue(homeLineup.checkDefense().ok());

        // advance to bottom of inning 1 so homeTeam is batting (DP is spot 1, upcoming batter!)
        var sim = world.getLiveSimulator(match.getId());
        while (!sim.isBatting(homeLineup) && !match.isFinished()) {
            assertTrue(world.execute(new Command.PlayMatch(match.getId(), Command.PlayMatch.Scope.PLAY)).ok());
        }
        assertTrue(sim.isBatting(homeLineup), "home team should now be batting");

        // 3.2.5(d): FLEX entering on offense for non-DP spot must be rejected
        assertFalse(world.execute(new Command.Substitute(match.getId(), homeTeam.getId(), 2, origFlex, null, false)).ok());

        // 3.2.5(c): FLEX enters on offense for DP (spot 1, upcoming batter) -> drops to 9, carries defensive position
        assertTrue(world.execute(new Command.Substitute(match.getId(), homeTeam.getId(), 1, origFlex, null, false)).ok());
        assertFalse(homeLineup.isFlexActive());
        assertTrue(homeLineup.isFlexInDpSpot());
        assertEquals(origFlex, homeLineup.getCurrentBatter(1).getPlayer());
        assertEquals(flexTargetPos, homeLineup.getCurrentBatter(1).getPosition());

        // 3.2.5(c)(iii): bench sub enters DP spot on offense with returnFlexToSpot10 = true -> reverts to 10
        var sub = homeLineup.getSubstitutes()[0].getPlayer();
        assertTrue(world.execute(new Command.Substitute(match.getId(), homeTeam.getId(), 1, sub, null, true)).ok());
        assertTrue(homeLineup.isFlexActive());
        assertFalse(homeLineup.isFlexInDpSpot());
        assertEquals(sub, homeLineup.getCurrentBatter(1).getPlayer());
        assertEquals(origFlex, homeLineup.getCurrentBatter(Lineup.FLEX_SPOT).getPlayer());
    }

    private void populateDpTeam(Team team, int startNum) {
        var random = TestUtils.getTestRandom();
        var fielding = PlayerPosition.getAvailablePositions(false, false);
        for (int i = 0; i < 15; i++) {
            team.addPlayer(PlayerFactory.getRandomPlayer(PlayerGender.M, 1995, startNum + i, Constants.START_YEAR, random).getPlayerInfo(),
                Constants.START_YEAR);
        }
        var lineup = team.getDefaultLineup();
        lineup.initPositionPlayer(1, new PlayerRecord(team.getPlayers().get(0), PlayerPosition.DESIGNATED_PLAYER));
        for (int i = 2; i <= Lineup.BATTING_SPOTS; i++) {
            lineup.initPositionPlayer(i, new PlayerRecord(team.getPlayers().get(i - 1), fielding.get(i - 2)));
        }
        lineup.initPositionPlayer(Lineup.FLEX_SPOT, new PlayerRecord(team.getPlayers().get(9), fielding.get(8)));
        for (int i = 1; i <= 5; i++) {
            lineup.initSubstitute(i, new PlayerRecord(team.getPlayers().get(9 + i), null));
        }
    }
}
