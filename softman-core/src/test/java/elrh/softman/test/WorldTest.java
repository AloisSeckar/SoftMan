package elrh.softman.test;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.Result;
import elrh.softman.logic.World;
import elrh.softman.logic.core.*;
import elrh.softman.logic.core.data.MatchInfo;
import elrh.softman.logic.core.data.MatchPlayByPlay;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.test.utils.TestUtils;
import static elrh.softman.test.utils.TestUtils.ELEMENT_NAME;
import elrh.softman.utils.Constants;
import elrh.softman.utils.factory.AssociationFactory;
import elrh.softman.utils.factory.PlayerFactory;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;
import elrh.softman.utils.factory.TeamFactory;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

public class WorldTest {

    private World world;
    private Result result;

    @BeforeEach
    void setUp() {
        world = new World();
    }

    @Test
    @DisplayName("independentWorldsDoNotShareStateTest")
    void independentWorldsDoNotShareStateTest() {
        var worldA = new World();
        var worldB = new World();

        worldA.registerClub(TestUtils.getTestClub());
        worldA.createNewLeague(ELEMENT_NAME, PlayerLevel.MSEN, 1);
        worldA.getClock().nextYear();

        assertEquals(1, worldA.getClubs(false).size());
        assertEquals(0, worldB.getClubs(false).size(), "second world must not share clubs");
        assertEquals(0, worldB.getAllLeagues().size(), "second world must not share leagues");
        assertEquals(Constants.START_YEAR, worldB.getClock().getYear(), "second world must have its own clock");
    }

    @Test
    @DisplayName("createAndGetLeagueTest")
    void createAndGetLeagueTest() {
        result = world.createNewLeague(ELEMENT_NAME, PlayerLevel.MSEN, 1);
        assertTrue(result.ok(), "creating league should be successful");
        var leagues = world.getLeagues(Constants.START_YEAR);
        assertEquals(1, leagues.size(), "league should be registered and found");
        var testLeague = leagues.get(0);
        assertEquals(ELEMENT_NAME, testLeague.getLeagueInfo().getLeagueName(), "league name doesn't match");
    }

    @Test
    @DisplayName("registerTeamIntoLeagueTest")
    void registerTeamIntoLeague() {
        result = world.createNewLeague(ELEMENT_NAME, PlayerLevel.MSEN, 1);
        assertTrue(result.ok(), "creating league should be successful");
        var league = world.getLeagues(Constants.START_YEAR).get(0);
        var leagueId = league.getId();
        result = world.registerTeamIntoLeague(leagueId, new Team(PlayerLevel.MSEN, "TestTeam", TestUtils.getTestClub()));
        assertTrue(result.ok(), "registering team into league should be successful");
        var team = league.getTeams().get(0);
        assertNotNull(team, "a team should be presented in the league");
        assertEquals("TestTeam", team.getName(), "correct team should be presented in the league");
        var teamId = team.getId();
        team = world.getTeamById(teamId);
        assertNotNull(team, "a team should be found among registered teams");
        assertEquals("TestTeam", team.getName(), "correct team should be found among registered teams");
    }

    @Test
    @DisplayName("registerAndGetClubTest")
    void registerAndGetClubTest() {
        var newClub1 = TestUtils.getTestClub();
        var newClub2 = TestUtils.getTestClub();

        result = world.registerClub(newClub1);
        assertTrue(result.ok(), "registering club 1 should be successful");
        var clubs = world.getClubs(true);
        assertEquals(1, clubs.size(), "club should be registered and found");
        var testClub = clubs.get(0);
        assertEquals(ELEMENT_NAME, testClub.getClubInfo().getName(), "club name doesn't match");

        result = world.registerClub(newClub2);
        assertTrue(result.ok(), "registering club 2 should be successful");
        assertEquals(2, world.getClubs(true).size(), "there should be exactly 2 clubs registered");

        var testClubById = world.getClubById(testClub.getId());
        assertNotNull(testClubById, "club wasn't find by ID");
        assertEquals(testClub, testClubById, "club found by ID is not the same as expected");

        world.getClock().nextYear();
        assertEquals(0, world.getClubs(true).size(),"no clubs should be active next year");
        result = world.registerClub(newClub1);
        assertTrue(result.ok(), "registering club 1 for next year should be successful");
        assertEquals(1, world.getClubs(true).size(), "only 1 club should be active after re-registration");
        assertEquals(2, world.getClubs(false).size(), "there still should be exactly 2 clubs managed");
    }

    @Test
    @DisplayName("registerAndGetPlayerTest")
    void registerAndGetPlayerTest() {
        var newPlayer1 = PlayerFactory.getRandomPlayer(PlayerGender.M, 2000, 1, Constants.START_YEAR, world.getRandom());
        newPlayer1.getPlayerInfo().setName(ELEMENT_NAME);
        var newPlayer2 = PlayerFactory.getRandomPlayer(PlayerGender.M, 2000, 2, Constants.START_YEAR, world.getRandom());
        newPlayer2.getPlayerInfo().setName(ELEMENT_NAME);

        result = world.registerPlayer(newPlayer1);
        assertTrue(result.ok(), "registering player 1 should be successful");
        var players = world.getPlayers(true);
        assertEquals(1, players.size(), "player should be registered and found");
        Player testPlayer = players.get(0);
        assertEquals(ELEMENT_NAME, testPlayer.getPlayerInfo().getName(), "player name doesn't match");

        result = world.registerPlayer(newPlayer2);
        assertTrue(result.ok(), "registering player 2 should be successful");
        assertEquals(2, world.getPlayers(true).size(), "there should be exactly 2 players registered");

        var testPlayerById = world.getPlayerById(testPlayer.getId());
        assertNotNull(testPlayerById, "player wasn't find by ID");
        assertEquals(testPlayer, testPlayerById, "player found by ID is not the same as expected");

        world.getClock().nextYear();
        assertEquals(0, world.getPlayers(true).size(),"no players should be active next year");
        result = world.registerPlayer(newPlayer1);
        assertTrue(result.ok(), "registering player 1 for next year should be successful");
        assertEquals(1, world.getPlayers(true).size(), "only 1 player should be active after re-registration");
        assertEquals(2, world.getPlayers(false).size(), "there still should be exactly 2 players managed");
    }

    @Test
    @DisplayName("addAndGetTeamTest")
    void addAndGetTeamTest() {
        var club = TestUtils.getTestClub();
        var team = TeamFactory.getTeam(PlayerLevel.MSEN, ELEMENT_NAME + "_test", club, world);
        var id = team.getId();

        world.addCurrentTeam(team);

        var retrieved = world.getTeamById(id);
        assertNotNull(retrieved, "a team should be found");
        assertEquals(team.getName(), retrieved.getName(), "correct team should be found");
    }

    @Test
    @DisplayName("addAndGetMatchTest")
    void addAndGetMatchTest() {
        var match = TestUtils.getTestMatch();
        world.addCurrentMatch(match);

        var retrieved = world.getMatchById(match.getMatchInfo().getMatchId());
        assertNotNull(retrieved, "a team should be found");
        assertEquals(match.getMatchInfo().getMatchNumber(), retrieved.getMatchInfo().getMatchNumber(), "correct team should be found");
    }

    @Test
    @DisplayName("getMatchesTest")
    void getMatchesTest() {
        //  getDailyMatches
        //  getDailyMatchesForUser
        //  getDailyMatchesForLeague
        //  getRoundMatchesForLeague
    }

    @Test
    @DisplayName("isTodayMatchTest")
    void isTodayMatchTest() {
        initMatches();

        var match = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(1).get(0);
        assertTrue(world.isTodayMatch(match), "test match should be played today");
        result = world.advanceTo(world.getClock().getNextDate()).result();
        assertFalse(world.isTodayMatch(match), "test match should be played yesterday");
    }

    @Test
    @DisplayName("nextDayTest")
    void nextDayTest() {
        initMatches();

        var match = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(1).get(0);
        assertTrue(match.isScheduled(), "match should be scheduled");

        result = world.advanceTo(world.getClock().getNextDate()).result();
        assertTrue(result.ok(), "advancing to next day should be successful");
        assertEquals(LocalDate.of(Constants.START_YEAR, 4, 2), world.getClock().getCurrentDate(), "date should be 02.04." + Constants.START_YEAR);

        assertFalse(match.isScheduled(), "match shouldn't be scheduled");
        assertTrue(match.isFinished(), "match should be finished");
    }

    @Test
    @DisplayName("nextDayIgnoresViewDateTest")
    void nextDayIgnoresViewDateTest() {
        initMatches();
        var match = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(2).get(0);

        for (int i = 0; i < 7; i++) {
            world.getClock().nextViewDay();
        }
        result = world.advanceTo(world.getClock().getNextDate()).result();
        assertTrue(result.ok(), "advancing to next day should be successful");
        assertTrue(match.isScheduled(), "match on the viewed date must not be simulated before its day");
    }

    @Test
    @DisplayName("substitutesEnterOnlyOnceTest")
    void substitutesEnterOnlyOnceTest() {
        initMatches();
        var scheduled = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(1).get(0);
        int substitutions = 0;
        for (int i = 0; i < 300; i++) {
            var info = new MatchInfo();
            info.setLeagueId(scheduled.getMatchInfo().getLeagueId());
            info.setMatchDay(scheduled.getMatchInfo().getMatchDay());
            var match = new Match(info, scheduled.getMatchInfo().getAwayTeamId(), scheduled.getMatchInfo().getHomeTeamId());
            new MatchSimulator(world, match).simulateMatch();
            substitutions += assertSubstitutionRules(match.getAwayLineup());
            substitutions += assertSubstitutionRules(match.getHomeLineup());
        }
        assertTrue(substitutions > 0, "some substitutions should have happened");
    }

    @Test
    @DisplayName("walkOffEndsOnDecidingRunTest")
    void walkOffEndsOnDecidingRunTest() {
        initMatches();
        var scheduled = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(1).get(0);
        int walkOffs = 0;
        for (int i = 0; i < 2000; i++) {
            var info = new MatchInfo();
            info.setLeagueId(scheduled.getMatchInfo().getLeagueId());
            info.setMatchDay(scheduled.getMatchInfo().getMatchDay());
            var match = new Match(info, scheduled.getMatchInfo().getAwayTeamId(), scheduled.getMatchInfo().getHomeTeamId());
            var simulator = new MatchSimulator(world, match);
            simulator.simulateMatch();

            var plays = match.getPlayByPlay().stream().map(MatchPlayByPlay::getPlay).toList();
            int end = plays.indexOf("\n\nGAME OVER\n\n");
            int start = end;
            while (!plays.get(start).startsWith("PITCHER:")) {
                start--;
            }
            var lastPlay = plays.subList(start, end);
            boolean scored = lastPlay.stream().anyMatch(play -> play.endsWith(" SCORED\n"));
            boolean homeRun = lastPlay.stream().anyMatch(play -> play.contains("HOMERUN"));
            if (scored && !homeRun) {
                int inning = simulator.getInning();
                int required = inning >= 7 ? 1 : inning >= 5 ? 7 : inning >= 4 ? 10 : 15;
                var boxScore = match.getBoxScore();
                int lead = boxScore.getTotalPoints(false) - boxScore.getTotalPoints(true);
                assertEquals(required, lead, "game must end with the deciding run unless it was a home run");
                walkOffs++;
            }
        }
        assertTrue(walkOffs > 0, "some games should have ended with a walk-off");
    }

    @Test
    @DisplayName("matchStatsDoNotTouchDefaultLineupTest")
    void matchStatsDoNotTouchDefaultLineupTest() {
        initMatches();
        var scheduled = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(1).get(0);
        var defaultLineup = world.getTeamById(scheduled.getMatchInfo().getAwayTeamId()).getDefaultLineup();
        var info = new MatchInfo();
        info.setLeagueId(scheduled.getMatchInfo().getLeagueId());
        info.setMatchDay(scheduled.getMatchInfo().getMatchDay());
        var match = new Match(info, scheduled.getMatchInfo().getAwayTeamId(), scheduled.getMatchInfo().getHomeTeamId());
        new MatchSimulator(world, match).simulateMatch();

        var matchStarter = match.getAwayLineup().getPositionPlayers().get(0).getFirst();
        var defaultStarter = defaultLineup.getPositionPlayers().get(0).getFirst();
        assertNotSame(defaultStarter, matchStarter, "match should hold its own player record");
        assertEquals(match.getId(), matchStarter.getStats().getMatchId(), "match stats should be on the match lineup");
        assertNotEquals(match.getId(), defaultStarter.getStats().getMatchId(), "default lineup must not receive match stats");
    }

    @Test
    @DisplayName("statsPrintoutComputedOnDemandTest")
    void statsPrintoutComputedOnDemandTest() {
        initMatches();
        var scheduled = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(1).get(0);
        var info = new MatchInfo();
        info.setLeagueId(scheduled.getMatchInfo().getLeagueId());
        info.setMatchDay(scheduled.getMatchInfo().getMatchDay());
        var match = new Match(info, scheduled.getMatchInfo().getAwayTeamId(), scheduled.getMatchInfo().getHomeTeamId());
        new MatchSimulator(world, match).simulateMatch();

        assertFalse(match.getPlayByPlay().stream().anyMatch(pbp -> pbp.getPlay().startsWith("\n\nSTATS\n")), "stats must not be stored as play-by-play");
        assertTrue(match.getPlayByPlayText().contains("\n\nSTATS\n"), "finished match should show its stats printout");
    }

    @Test
    @DisplayName("populateAssociationCreatesFreshClubsOnResetTest")
    void populateAssociationCreatesFreshClubsOnResetTest() {
        AssociationFactory.populateAssociation(world);
        var firstClub = world.getUser().getActiveClub();
        var firstTeam = world.getUser().getFocusedTeam();
        assertEquals(2, firstClub.getTeams().size(), "user club should have A and B teams");

        // repeat twice more — previously failed on the 3rd game with "Max 3 teams allowed for each level"
        for (int game = 2; game <= 3; game++) {
            world.reset();
            AssociationFactory.populateAssociation(world);

            var newClub = world.getUser().getActiveClub();
            var newTeam = world.getUser().getFocusedTeam();
            assertNotSame(firstClub, newClub, "new game should create a fresh Club instance");
            assertNotEquals(firstClub.getId(), newClub.getId(), "new game club should have a fresh UUID");
            assertNotEquals(firstTeam.getId(), newTeam.getId(), "new game focused team should be fresh");
            assertEquals(2, newClub.getTeams().size(), "new game user club should not retain previous game teams");
            assertEquals(24, world.getClubs(true).size(), "all 24 clubs should be registered");
            firstClub = newClub;
            firstTeam = newTeam;
        }
    }

    // returns number of players who entered from the bench; validates WBSC 3.2.4 / 3.2.5 DP/FLEX rules
    private int assertSubstitutionRules(Lineup lineup) {
        int entered = 0;
        int dpIdx = lineup.getDpSpot() - 1;
        int flexIdx = Lineup.FLEX_SPOT - 1;
        var spotOfPlayer = new HashMap<UUID, Integer>();
        var flexPlayers = new HashSet<UUID>();
        if (lineup.startedWithDP()) {
            for (var record : lineup.getPositionPlayers().get(flexIdx)) {
                flexPlayers.add(record.getPlayer().getPlayerId());
            }
        }

        // active players at game end must be unique across all active spots
        var activePlayers = new HashSet<UUID>();
        for (int i = 1; i <= Lineup.POSITION_PLAYERS; i++) {
            var current = lineup.getCurrentBatter(i);
            if (current != null) {
                assertTrue(activePlayers.add(current.getPlayer().getPlayerId()),
                    current + " is active in two spots simultaneously");
            }
        }

        for (int i = 0; i < Lineup.POSITION_PLAYERS; i++) {
            var spot = lineup.getPositionPlayers().get(i);
            if (spot == null || spot.isEmpty()) {
                continue;
            }
            var starterId = spot.getFirst().getPlayer().getPlayerId();
            var entries = new HashMap<UUID, Integer>();
            UUID previousId = null;
            for (var record : spot) {
                var playerId = record.getPlayer().getPlayerId();
                var otherSpot = spotOfPlayer.putIfAbsent(playerId, i);
                boolean allowedDpFlexMove = lineup.startedWithDP() && flexPlayers.contains(playerId)
                    && ((i == dpIdx && otherSpot != null && otherSpot == flexIdx)
                        || (i == flexIdx && otherSpot != null && otherSpot == dpIdx));
                assertTrue(otherSpot == null || otherSpot == i || allowedDpFlexMove,
                    record + " appeared illegally in two lineup spots");
                if (!playerId.equals(previousId)) {
                    entries.merge(playerId, 1, Integer::sum);
                }
                previousId = playerId;
            }
            for (var entry : entries.entrySet()) {
                // 3.2.5(c)(ii)-(iii): FLEX may move between spot 10 and DP spot any number of times
                if (lineup.startedWithDP() && (i == dpIdx || i == flexIdx) && flexPlayers.contains(entry.getKey())) {
                    if (!entry.getKey().equals(starterId) && i == flexIdx) {
                        entered++;
                    }
                    continue;
                }
                int allowed = entry.getKey().equals(starterId) ? 2 : 1;
                assertTrue(entry.getValue() <= allowed, "player entered spot " + (i + 1) + " too many times");
                if (!entry.getKey().equals(starterId)) {
                    entered++;
                }
            }
        }
        return entered;
    }

    @Test
    @DisplayName("simulateUntilTest")
    void simulateUntilTest() {
        initMatches();

        var match1 = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(1).get(0);
        var match2 = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(2).get(0);
        var match3 = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(3).get(0);
        var match4 = world.getLeagues(Constants.START_YEAR).get(0).getMatchesForRound(4).get(0);

        var date1 = LocalDate.of(Constants.START_YEAR, 4, 10);
        result = world.advanceTo(date1).result();
        assertEquals(date1, world.getClock().getCurrentDate(), "date should be 10.04." + Constants.START_YEAR);

        assertFalse(match1.isScheduled(), "1st match shouldn't be scheduled");
        assertFalse(match1.isScheduled(), "2nd match shouldn't be scheduled");
        assertTrue(match1.isFinished(), "1st match should be finished");
        assertTrue(match2.isFinished(), "2nd match should be finished");

        assertTrue(match3.isScheduled(), "3rd match should still be scheduled");
        assertTrue(match4.isScheduled(), "4th match should still be scheduled");
        assertFalse(match3.isFinished(), "3rd match shouldn't be finished yet");
        assertFalse(match4.isFinished(), "4th match shouldn't be finished yet");

        var date2 = LocalDate.of(Constants.START_YEAR, 4, 30);
        result = world.advanceTo(date2).result();
        assertEquals(date2, world.getClock().getCurrentDate(), "date should be 30.04." + Constants.START_YEAR);

        assertFalse(match3.isScheduled(), "3rd match shouldn't be scheduled");
        assertFalse(match4.isScheduled(), "4th match shouldn't be scheduled");
        assertTrue(match3.isFinished(), "3rd match should be finished");
        assertTrue(match4.isFinished(), "4th match should be finished");
    }

    @Test
    @DisplayName("simulateNextMatchDayTest")
    void simulateNextMatchDayTest() {
        initMatches();

        var league = world.getLeagues(Constants.START_YEAR).get(0);
        var match1 = league.getMatchesForRound(1).get(0);
        var match2 = league.getMatchesForRound(2).get(0);
        var match3 = league.getMatchesForRound(3).get(0);

        // current date is a match day (01.04) -> plays it and advances to 02.04
        result = advanceToNextMatchDay();
        assertTrue(result.ok(), "simulating first match day should succeed");
        assertEquals(LocalDate.of(Constants.START_YEAR, 4, 2), world.getClock().getCurrentDate());
        assertTrue(match1.isFinished(), "1st round match should be finished");
        assertTrue(match2.isScheduled(), "2nd round match should still be scheduled");

        // current date is an off day (02.04) -> advances through 08.04 to 09.04
        result = advanceToNextMatchDay();
        assertTrue(result.ok(), "simulating next upcoming match day should succeed");
        assertEquals(LocalDate.of(Constants.START_YEAR, 4, 9), world.getClock().getCurrentDate());
        assertTrue(match2.isFinished(), "2nd round match should be finished");
        assertTrue(match3.isScheduled(), "3rd round match should still be scheduled");

        // after advancing until 31 October, all matches are finished and no upcoming match day remains
        result = world.advanceTo(LocalDate.of(Constants.START_YEAR, 10, 31)).result();
        assertTrue(result.ok(), "advancing until 31 October should succeed");
        assertEquals(LocalDate.of(Constants.START_YEAR, 10, 31), world.getClock().getCurrentDate());
        assertTrue(world.getAllMatches().stream().allMatch(Match::isFinished), "all season matches should be finished");
        assertTrue(world.findNextMatchDay().isEmpty(), "no upcoming match day should remain");

        result = advanceToNextMatchDay();
        assertFalse(result.ok(), "simulating next match day when none remain should return failed result");
    }

    // mirrors the GUI: advances to the day after the next unfinished match day
    private Result advanceToNextMatchDay() {
        var nextMatchDay = world.findNextMatchDay();
        if (nextMatchDay.isEmpty()) {
            return new Result(false, "No upcoming matches to simulate");
        }
        return world.advanceTo(nextMatchDay.get().plusDays(1)).result();
    }

    @Test
    @DisplayName("advanceToReportsCountsTest")
    void advanceToReportsCountsTest() {
        initMatches();
        var start = world.getClock().getCurrentDate();

        var outcome = world.advanceTo(start.plusDays(3));
        assertTrue(outcome.ok(), "advancing over the first match day should succeed");
        assertEquals(start, outcome.fromDate(), "from date should be the start date");
        assertEquals(start.plusDays(3), outcome.toDate(), "to date should be three days later");
        assertEquals(3, outcome.daysAdvanced(), "three days should be advanced");
        assertEquals(0, outcome.matchesFailed(), "no match should fail");
        assertTrue(outcome.matchesSimulated() > 0, "the first round match should be simulated");
    }

    @Test
    @DisplayName("advanceToEarlierDateIsNoOpTest")
    void advanceToEarlierDateIsNoOpTest() {
        initMatches();
        var today = world.getClock().getCurrentDate();

        var outcome = world.advanceTo(today.minusDays(1));
        assertTrue(outcome.ok(), "advancing to a past date should succeed without work");
        assertEquals(0, outcome.daysAdvanced(), "no day should be advanced");
        assertEquals(today, world.getClock().getCurrentDate(), "date should stay the same");
    }

    @Test
    @DisplayName("confirmNextDayDeclinedTest")
    void confirmNextDayDeclinedTest() {
        initMatches();
        world.setConfirmationPrompt(question -> false);

        var check = world.confirmNextDay();
        assertFalse(check.ok(), "declined confirmation should block the next day");
        assertEquals("Day not completed yet", check.message(), "message should explain the block");
    }

    @Test
    @DisplayName("recreateLeaguesSchedulesNewYearTest")
    void recreateLeaguesSchedulesNewYearTest() {
        initMatches();

        for (int season = 1; season <= 2; season++) {
            int expectedYear = Constants.START_YEAR + season;
            world.getClock().nextYear();
            AssociationFactory.recreateLeagues(world);

            var newLeagues = world.getLeagues(expectedYear);
            assertEquals(1, newLeagues.size(), "one league should be recreated for year " + expectedYear);
            var recreated = newLeagues.getFirst();
            assertEquals(0, recreated.getMatchesForDay(League.LEAGUE_START.atYear(Constants.START_YEAR)).size(),
                "recreated league must not schedule matches in the initial year");
            assertEquals(1, recreated.getMatchesForDay(League.LEAGUE_START.atYear(expectedYear)).size(),
                "recreated league should schedule round 1 on LEAGUE_START of year " + expectedYear);
        }
    }

    @Test
    @DisplayName("populateAssociationCreatesThreeMenLeaguesTest")
    void populateAssociationCreatesThreeMenLeaguesTest() {
        AssociationFactory.populateAssociation(world);

        var leagues = world.getLeagues(Constants.START_YEAR);
        assertEquals(3, leagues.size(), "three men's leagues should be created");
        for (var league : leagues) {
            assertEquals(10, league.getTeams().size(), league.getName() + " should have 10 teams");
            assertEquals(5, league.getMatchesForRound(1).size(), "10 teams should play 5 matches per round");
        }
        assertEquals(leagues.get(1).getId(), leagues.get(0).getLeagueInfo().getLeagueBelow(), "1st league should link to 2nd league below");
        assertEquals(leagues.get(0).getId(), leagues.get(1).getLeagueInfo().getLeagueAbove(), "2nd league should link to 1st league above");
        assertEquals(leagues.get(2).getId(), leagues.get(1).getLeagueInfo().getLeagueBelow(), "2nd league should link to 3rd league below");
        assertEquals(leagues.get(1).getId(), leagues.get(2).getLeagueInfo().getLeagueAbove(), "3rd league should link to 2nd league above");

        var userClub = world.getUser().getActiveClub();
        assertEquals(2, userClub.getTeams().size(), "user club should have A and B teams");
        var leagueIds = userClub.getTeams().stream().map(team -> team.getCurrentLeague(world).getId()).distinct().count();
        assertEquals(2, leagueIds, "user club's A and B teams should play in different leagues");
    }

    @Test
    @DisplayName("recreateLeaguesKeepsPromotionLinksTest")
    void recreateLeaguesKeepsPromotionLinksTest() {
        AssociationFactory.populateAssociation(world);

        world.getClock().nextYear();
        AssociationFactory.recreateLeagues(world);

        var leagues = world.getLeagues(world.getClock().getYear());
        assertEquals(3, leagues.size(), "three men's leagues should be recreated");
        assertEquals(leagues.get(1).getId(), leagues.get(0).getLeagueInfo().getLeagueBelow(), "relinked league below");
        assertEquals(leagues.get(0).getId(), leagues.get(1).getLeagueInfo().getLeagueAbove(), "relinked league above");
        assertEquals(leagues.get(2).getId(), leagues.get(1).getLeagueInfo().getLeagueBelow(), "relinked 2nd league below");
        assertEquals(leagues.get(1).getId(), leagues.get(2).getLeagueInfo().getLeagueAbove(), "relinked 3rd league above");
        for (var league : leagues) {
            assertEquals(10, league.getTeams().size(), league.getName() + " should keep 10 teams");
        }
        var focusedLeague = world.getUser().getFocusedLeague();
        assertNotNull(focusedLeague, "user should still have a focused league");
        assertTrue(leagues.stream().anyMatch(league -> league.getId().equals(focusedLeague.getId())),
            "focused league should be refreshed to the new season");
    }

    private void initMatches() {
        var club1 = TestUtils.getTestClub();
        club1.formTeam(PlayerLevel.MSEN, world);
        var club2 = TestUtils.getTestClub();
        club2.formTeam(PlayerLevel.MSEN, world);

        world.createNewLeague(ELEMENT_NAME, PlayerLevel.MSEN, 1);

        var league = world.getLeagues(Constants.START_YEAR).get(0);
        world.registerTeamIntoLeague(league.getId(), club1.getTeams().get(0));
        world.registerTeamIntoLeague(league.getId(), club2.getTeams().get(0));
        league.scheduleMatches(world);
    }

}
