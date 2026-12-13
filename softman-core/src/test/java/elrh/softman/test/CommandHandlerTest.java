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
    @DisplayName("startMatchForUnknownMatchRejectedTest")
    void startMatchForUnknownMatchRejectedTest() {
        var result = world.execute(new Command.StartMatch(UUID.randomUUID()));
        assertFalse(result.ok(), "start command for an unknown match must be rejected");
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
            .filter(m -> m.getMatchInfo().getHomeTeamId().equals(homeTeam.getId()))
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

    @Test
    @DisplayName("lineupsPopulatedOnlyWhenMatchStartsTest")
    void lineupsPopulatedOnlyWhenMatchStartsTest() {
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

        var matches = world.getAllMatches();
        var playMatch = matches.get(0);
        var simMatch = matches.get(1);
        var futureMatch = matches.get(2);

        // scheduled matches have no lineups before starting
        for (var scheduled : matches) {
            assertTrue(scheduled.isScheduled());
            assertNull(scheduled.getAwayLineup(), "scheduled match must not have away lineup");
            assertNull(scheduled.getHomeLineup(), "scheduled match must not have home lineup");
            assertNull(scheduled.getMatchInfo().getAwayLineupId());
            assertNull(scheduled.getMatchInfo().getHomeLineupId());
        }

        // change the user's team lineup before starting any match
        var newLeadoff = homeTeam.getPlayers().get(10);
        var updated = new Lineup(homeTeam.getId(), homeTeam.getName(), homeClub.getClubInfo().getShortName(), homeTeam.getLogo());
        var fielding = PlayerPosition.getAvailablePositions(false, false);
        updated.initPositionPlayer(1, new PlayerRecord(newLeadoff, fielding.get(0)));
        for (int i = 2; i <= Lineup.BATTING_SPOTS; i++) {
            updated.initPositionPlayer(i, new PlayerRecord(homeTeam.getPlayers().get(i - 1), fielding.get(i - 1)));
        }
        assertTrue(world.execute(new Command.SetLineup(homeTeam.getId(), updated)).ok());

        // scheduled matches still remain without lineups
        assertNull(playMatch.getAwayLineup());
        assertNull(playMatch.getHomeLineup());

        // StartMatch on a non-today match is rejected
        world.getClock().restore(playMatch.getMatchInfo().getMatchDay(), playMatch.getMatchInfo().getMatchDay());
        assertFalse(world.execute(new Command.StartMatch(futureMatch.getId())).ok());
        assertTrue(futureMatch.isScheduled());
        assertNull(futureMatch.getAwayLineup());

        // entering a match via StartMatch populates in-game lineups from the latest team lineups
        assertTrue(world.execute(new Command.StartMatch(playMatch.getId())).ok());
        assertTrue(playMatch.isActive());
        var startedLineup = teamLineup(playMatch, homeTeam.getId());
        assertNotNull(startedLineup);
        assertEquals(newLeadoff, startedLineup.getCurrentBatter(1).getPlayer());
        assertFalse(startedLineup.isFlexActive());
        assertNotSame(homeTeam.getDefaultLineup().getCurrentBatter(1), startedLineup.getCurrentBatter(1));

        // changing the team's default lineup afterwards does not alter the already-started match,
        // and re-entering via StartMatch keeps the live lineup intact
        var laterLeadoff = homeTeam.getPlayers().get(11);
        var laterLineup = new Lineup(homeTeam.getId(), homeTeam.getName(), homeClub.getClubInfo().getShortName(), homeTeam.getLogo());
        laterLineup.initPositionPlayer(1, new PlayerRecord(laterLeadoff, fielding.get(0)));
        for (int i = 2; i <= Lineup.BATTING_SPOTS; i++) {
            laterLineup.initPositionPlayer(i, new PlayerRecord(homeTeam.getPlayers().get(i - 1), fielding.get(i - 1)));
        }
        assertTrue(world.execute(new Command.SetLineup(homeTeam.getId(), laterLineup)).ok());
        assertTrue(world.execute(new Command.StartMatch(playMatch.getId())).ok());
        assertEquals(newLeadoff, teamLineup(playMatch, homeTeam.getId()).getCurrentBatter(1).getPlayer());

        // auto-simulation populates lineups at simulation time from the latest team lineup
        world.getClock().restore(simMatch.getMatchInfo().getMatchDay(), simMatch.getMatchInfo().getMatchDay());
        assertTrue(world.advanceTo(world.getClock().getNextDate()).ok());
        assertTrue(simMatch.isFinished());
        assertEquals(laterLeadoff, teamLineup(simMatch, homeTeam.getId()).getPositionPlayers().get(0).getFirst().getPlayer());

        // StartMatch on a finished match is rejected
        world.getClock().restore(simMatch.getMatchInfo().getMatchDay(), simMatch.getMatchInfo().getMatchDay());
        assertFalse(world.execute(new Command.StartMatch(simMatch.getId())).ok());
    }

    @Test
    @DisplayName("scheduleTrainingForUnmanagedTeamRejectedTest")
    void scheduleTrainingForUnmanagedTeamRejectedTest() {
        world.createNewLeague(TestUtils.ELEMENT_NAME, PlayerLevel.MSEN, 1);
        var league = world.getLeagues(Constants.START_YEAR).get(0);
        world.registerTeamIntoLeague(league.getId(), new Team(PlayerLevel.MSEN, "TestTeam", TestUtils.getTestClub()));
        var team = league.getTeams().get(0);

        var result = world.execute(new Command.ScheduleTraining(team.getId(), world.getClock().getCurrentDate()));
        assertFalse(result.ok(), "training of a team the user does not manage must be rejected");
    }

    @Test
    @DisplayName("scheduleTrainingForPastDayRejectedTest")
    void scheduleTrainingForPastDayRejectedTest() {
        var team = managedTeamWithPlayers();
        var yesterday = world.getClock().getCurrentDate().minusDays(1);

        assertFalse(world.execute(new Command.ScheduleTraining(team.getId(), yesterday)).ok(),
            "training in the past must be rejected");
    }

    @Test
    @DisplayName("scheduleTrainingOnMatchDayRejectedTest")
    void scheduleTrainingOnMatchDayRejectedTest() {
        var team = managedTeamWithPlayers();
        var league = world.getLeagues(Constants.START_YEAR).get(0);
        var awayClub = new Club("Away Club", "AWC", "City", "Park");
        world.registerClub(awayClub);
        var awayTeam = new Team(PlayerLevel.MSEN, "Away A", awayClub);
        populateDpTeam(awayTeam, 100);
        awayClub.restoreTeam(awayTeam);
        world.registerTeamIntoLeague(league.getId(), awayTeam);
        league.scheduleMatches(world);

        var today = world.getClock().getCurrentDate();
        var matchDay = world.getMatchesForTeam(team.getId()).stream()
            .map(m -> m.getMatchInfo().getMatchDay())
            .filter(day -> !day.isBefore(today))
            .findFirst().orElseThrow();

        assertFalse(world.execute(new Command.ScheduleTraining(team.getId(), matchDay)).ok(),
            "training must not be scheduled on a match day");
    }

    @Test
    @DisplayName("trainingIncreasesFatigueOfAllPlayersOnTrainingDayTest")
    void trainingIncreasesFatigueOfAllPlayersOnTrainingDayTest() {
        var team = managedTeamWithPlayers();
        var today = world.getClock().getCurrentDate();
        assertTrue(world.execute(new Command.ScheduleTraining(team.getId(), today)).ok());
        assertTrue(world.getTrainingDays(team.getId()).contains(today));

        assertTrue(world.advanceTo(world.getClock().getNextDate()).ok());

        assertFalse(world.getTrainingDays(team.getId()).contains(today), "training must be consumed on its day");
        int totalFatigue = team.getPlayers().stream()
            .mapToInt(info -> world.getPlayerById(info.getPlayerId()).getPlayerInfo().getAttributes().getFatigue())
            .sum();
        assertTrue(totalFatigue > 0, "training must leave fatigue on the team's players");
    }

    private Team managedTeamWithPlayers() {
        world.createNewLeague(TestUtils.ELEMENT_NAME, PlayerLevel.MSEN, 1);
        var league = world.getLeagues(Constants.START_YEAR).get(0);
        var club = new Club("Home Club", "HMC", "City", "Park");
        world.registerClub(club);
        world.getUser().setActiveClub(club);
        var team = new Team(PlayerLevel.MSEN, "Home A", club);
        populateDpTeam(team, 1);
        club.restoreTeam(team);
        world.registerTeamIntoLeague(league.getId(), team);
        return team;
    }

    private Lineup teamLineup(elrh.softman.logic.core.Match match, UUID teamId) {
        return teamId.equals(match.getMatchInfo().getAwayTeamId()) ? match.getAwayLineup() : match.getHomeLineup();
    }

    private void populateDpTeam(Team team, int startNum) {
        var random = TestUtils.getTestRandom();
        var fielding = PlayerPosition.getAvailablePositions(false, false);
        for (int i = 0; i < 15; i++) {
            var player = PlayerFactory.getRandomPlayer(PlayerGender.M, 1995, startNum + i, Constants.START_YEAR, random);
            world.registerPlayer(player);
            team.addPlayer(player.getPlayerInfo(), Constants.START_YEAR);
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
