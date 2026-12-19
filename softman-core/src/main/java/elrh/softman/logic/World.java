package elrh.softman.logic;

import elrh.softman.logic.core.*;
import elrh.softman.logic.core.data.LeagueInfo;
import elrh.softman.logic.core.data.TrainingDay;
import elrh.softman.logic.commands.Command;
import elrh.softman.logic.commands.CommandHandler;
import elrh.softman.logic.enums.ActivityType;
import elrh.softman.logic.enums.PlayerLevel;
import elrh.softman.logic.managers.ClockManager;
import elrh.softman.logic.managers.UserManager;
import elrh.softman.logic.interfaces.IConfirmationPrompt;
import elrh.softman.logic.interfaces.IGameRepository;
import elrh.softman.utils.*;
import elrh.softman.utils.factory.AssociationFactory;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.*;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class World {

    @Getter
    private final ClockManager clock = new ClockManager();
    @Getter
    private final UserManager user = new UserManager(this);

    // Keep insertion order stable independently of identifier allocation.
    private final Map<Long, League> managedLeagues = new LinkedHashMap<>();
    private final Map<Long, Club> registeredClubs = new LinkedHashMap<>();
    private final Map<Long, Player> registeredPlayers = new LinkedHashMap<>();
    private final Map<Long, Team> currentTeams = new LinkedHashMap<>();
    private final Map<Long, Match> currentMatches = new LinkedHashMap<>();
    private final Set<TrainingDay> trainings = new LinkedHashSet<>();

    @Getter
    private final IdSequence ids = new IdSequence();

    // the only way the GUI changes game state; validates requests and keeps live match simulators
    private final CommandHandler commands = new CommandHandler(this);

    // persisted with the save; the world generator is for world generation only, simulations use getMatchRandom()
    @Getter
    private long seed;
    @Getter
    private RandomGenerator random;

    @Setter
    private IConfirmationPrompt confirmationPrompt;

    @Setter
    private IGameRepository gameRepository;

    public World() {
        this(new SecureRandom().nextLong());
    }

    public World(long seed) {
        restoreSeed(seed);
    }

    public void restoreSeed(long seed) {
        this.seed = seed;
        this.random = new SplittableRandom(seed);
    }

    public void reset() {
        clock.reset();
        user.reset();
        managedLeagues.clear();
        registeredClubs.clear();
        currentTeams.clear();
        registeredPlayers.clear();
        currentMatches.clear();
        trainings.clear();
        commands.reset();
    }

    /**
     * Validates and executes a command that changes game state.
     *
     * @param command requested change
     * @return outcome of the command, with a message for the user when it is rejected
     */
    public Result execute(Command command) {
        return commands.execute(command);
    }

    /**
     * Returns the simulator that holds the in-progress state of a match for this session.
     *
     * @param matchId ID of a registered match
     * @return live simulator, or {@code null} when the match is not registered
     */
    public MatchSimulator getLiveSimulator(Long matchId) {
        var match = getMatchById(matchId);
        return match == null ? null : commands.getLiveSimulator(match);
    }

    /**
     * Returns a generator for one match, derived from the world seed and the match ID.
     *
     * @param matchId ID of the match to simulate
     * @return generator that gives the same results for the same seed and match, in any simulation order
     */
    public MatchRandom getMatchRandom(Long matchId) {
        return new MatchRandom(mix(seed ^ matchId));
    }

    // SplitMix64 finalizer, spreads similar inputs over the full long range
    private static long mix(long value) {
        long z = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public boolean hasSaveFile(String gameId) {
        return gameRepository != null && gameRepository.saveExists(gameId);
    }

    public Result saveGame(String gameId) {
        if (gameRepository == null) {
            return new Result(false, "No game repository configured");
        }
        return gameRepository.save(gameId, this);
    }

    public Result loadGame(String gameId) {
        if (gameRepository == null) {
            return new Result(false, "No game repository configured");
        }
        return gameRepository.load(gameId, this);
    }

    public List<League> getLeagues(int year) {
        return managedLeagues.values().stream().filter(l -> l.getLeagueInfo().getYear() == year).toList();
    }

    public List<League> getAllLeagues() {
        return List.copyOf(managedLeagues.values());
    }

    public List<Team> getAllTeams() {
        return List.copyOf(currentTeams.values());
    }

    public List<Match> getAllMatches() {
        return List.copyOf(currentMatches.values());
    }

    public League getLeagueById(Long leagueId) {
        return managedLeagues.get(leagueId);
    }

    public Result createNewLeague(String name, PlayerLevel level, int tier) {
        try {
            var year = clock.getYear();
            var matchNumber = level.getMatchNumber() + ((tier - 1) * 200);
            LeagueInfo leagueInfo = new LeagueInfo(name, level, year, tier, matchNumber);
            leagueInfo.setLeagueId(ids.allocate());
            League newLeague = new League(leagueInfo);
            managedLeagues.put(newLeague.getLeagueInfo().getLeagueId(), newLeague);
            LOG.debug("New league {} created", newLeague);
            return Constants.RESULT_OK;
        } catch (Exception ex) {
            return ErrorUtils.handleException("World.createNewLeague", ex);
        }
    }

    public Result registerTeamIntoLeague(Long leagueId, Team team) {
        try {
            League league = managedLeagues.get(leagueId);
            if (league != null) {
                var res = league.registerTeam(team, ids);
                if (res.ok()) {
                    addCurrentTeam(team);
                }
                return res;
            } else {
                return new Result(false, String.format("League %s not found", leagueId));
            }
        } catch (Exception ex) {
            return ErrorUtils.handleException("World.registerTeamIntoLeague", ex);
        }
    }

    public List<Club> getClubs(boolean active) {
        if (active) {
            int year = clock.getYear();
            return registeredClubs.values().stream().filter(club -> club.isActive(year)).toList();
        } else {
            return registeredClubs.values().stream().toList();
        }
    }

    public Club getClubById(Long clubId) {
        return registeredClubs.get(clubId);
    }

    public Result registerClub(Club club) {
        try {
            var clubId = club.getId();
            int year = clock.getYear();
            Club existingClub = registeredClubs.get(clubId);
            if (existingClub != null) {
                existingClub.getClubInfo().setRegistered(year);
            } else {
                club.getClubInfo().setRegistered(year);
                registeredClubs.put(clubId, club);
            }
            LOG.debug("Club {} was registered for {} season", clubId, year);
            return Constants.RESULT_OK;
        } catch (Exception ex) {
            return ErrorUtils.handleException("World.registerClub", ex);
        }
    }

    public List<Player> getPlayers(boolean active) {
        if (active) {
            int year = clock.getYear();
            return registeredPlayers.values().stream().filter(player -> player.isActive(year)).toList();
        } else {
            return registeredPlayers.values().stream().toList();
        }
    }

    public void forEachActivePlayer(Consumer<Player> action) {
        int year = clock.getYear();
        registeredPlayers.values().stream().filter(player -> player.isActive(year)).forEach(action);
    }

    public Player getPlayerById(Long playerId) {
        return registeredPlayers.get(playerId);
    }

    public Result registerPlayer(Player player) {
        try {
            var playerId = player.getId();
            int year = clock.getYear();
            Player existingPlayer = registeredPlayers.get(playerId);
            if (existingPlayer != null) {
                existingPlayer.getPlayerInfo().setRegistered(year);
            } else {
                player.getPlayerInfo().setRegistered(year);
                registeredPlayers.put(playerId, player);
            }
            LOG.debug("player {} was registered for {} season", playerId, year);
            return Constants.RESULT_OK;
        } catch (Exception ex) {
            return ErrorUtils.handleException("World.registerPlayer", ex);
        }
    }

    public void addCurrentTeam(Team team) {
        currentTeams.put(team.getId(), team);
    }

    // used when reassembling a loaded world; unlike register*, these have no side effects
    public void restoreLeague(League league) {
        managedLeagues.put(league.getId(), league);
    }

    public void restoreClub(Club club) {
        registeredClubs.put(club.getId(), club);
    }

    public void restorePlayer(Player player) {
        registeredPlayers.put(player.getId(), player);
    }

    public Team getTeamById(Long teamId) {
        return currentTeams.get(teamId);
    }

    public void addCurrentMatch(Match match) {
        currentMatches.put(match.getId(), match);
    }

    public Match getMatchById(Long matchId) {
        return currentMatches.get(matchId);
    }

    public List<Match> getMatchesForTeam(Long teamId) {
        return currentMatches.values().stream()
                .filter(m -> teamId.equals(m.getMatchInfo().getHomeTeamId())
                        || teamId.equals(m.getMatchInfo().getAwayTeamId()))
                .toList();
    }

    public void addTraining(TrainingDay training) {
        trainings.add(training);
    }

    public void removeTraining(TrainingDay training) {
        trainings.remove(training);
    }

    public Set<LocalDate> getTrainingDays(Long teamId) {
        return trainings.stream().filter(t -> t.teamId().equals(teamId))
                .map(TrainingDay::day).collect(java.util.stream.Collectors.toCollection(TreeSet::new));
    }

    public List<TrainingDay> getAllTrainings() {
        return List.copyOf(trainings);
    }

    public  Map<Long, List<Match>> getDailyMatches() {
        var ret = new LinkedHashMap<Long, List<Match>>();
        getLeagues(clock.getYear()).forEach(league -> {
            var leagueId = league.getLeagueInfo().getLeagueId();
            var leagueMatches = new ArrayList<>(league.getMatchesForDay(clock.getCurrentDate()));
            ret.put(leagueId, leagueMatches);
        });
        return ret;
    }

    public List<Match> getDailyMatchesForUser() {
        var ret = new ArrayList<Match>();
        for (var entry : getDailyMatches().entrySet()) {
            entry.getValue().forEach(match -> {
                var info = match.getMatchInfo();
                if (user.userManagesTeam(info.getHomeTeamId()) || user.userManagesTeam(info.getAwayTeamId())) {
                    ret.add(match);
                }
            });
        }
        return ret;
    }

    public List<Match> getDailyMatchesForLeague(Long leagueId) {
        return currentMatches.values().stream().filter(m -> m.belongsToLeagueAndDate(leagueId, clock.getViewDate())).toList();
    }

    public List<Match> getRoundMatchesForLeague(Long leagueId, int round) {
        return currentMatches.values().stream().filter(m -> m.belongsToLeagueAndRound(leagueId, round)).toList();
    }

    public boolean isTodayMatch(Match match) {
        var matchDate = match.getMatchInfo().getMatchDay();
        return matchDate.compareTo(clock.getCurrentDate()) == 0;
    }

    /**
     * Checks that the current day can end, asking the user when matches are still unfinished.
     *
     * @return ok when the day may advance, otherwise a failed result
     */
    public Result confirmNextDay() {
        try {
            if (isDayFinished() || confirmDayFinished()) {
                return Constants.RESULT_OK;
            }
            return new Result(false, "Day not completed yet");
        } catch (Exception ex) {
            return ErrorUtils.handleException("World.confirmNextDay", ex);
        }
    }

    /**
     * Finds the first day from today on that still has unfinished matches.
     *
     * @return the match day, or empty when no upcoming matches remain
     */
    public Optional<LocalDate> findNextMatchDay() {
        var today = clock.getCurrentDate();
        return currentMatches.values().stream()
                .filter(match -> !match.isFinished())
                .map(match -> match.getMatchInfo().getMatchDay())
                .filter(day -> day != null && !day.isBefore(today))
                .min(LocalDate::compareTo);
    }

    /**
     * Advances the clock day by day up to the given date, simulating every unfinished match on each day.
     *
     * @param until date to advance to; the clock stays put when the date is not after the current one
     * @return the outcome with day and match counts; not ok when any match failed
     */
    public AdvanceResult advanceTo(LocalDate until) {
        var from = clock.getCurrentDate();
        var days = 0;
        var simulated = 0;
        var failed = 0;
        try {
            while (until.isAfter(clock.getCurrentDate())) {
                var day = advanceOneDay();
                days++;
                simulated += day.simulated();
                failed += day.failed();
            }
        } catch (Exception ex) {
            var result = ErrorUtils.handleException("World.advanceTo", ex);
            return new AdvanceResult(result, from, clock.getCurrentDate(), days, simulated, failed);
        }
        var message = "Advanced " + days + " day(s), simulated " + simulated + " match(es)";
        if (failed > 0) {
            message += ", " + failed + " failed";
        }
        return new AdvanceResult(new Result(failed == 0, message), from, clock.getCurrentDate(), days, simulated, failed);
    }

    ////////////////////////////////////////////////////////////////////////////

    private boolean isDayFinished() {
        boolean finished = true;
        var todayMatches = getDailyMatches();
        for (var matches : todayMatches.values()) {
            for (var match : matches) {
                finished = match.isFinished();
                if (!finished) {
                    break;
                }
            }
            if (!finished) {
                break;
            }
        }
        return finished;
    }

    private boolean confirmDayFinished() {
        if (confirmationPrompt == null) {
            return true;
        } else {
            return confirmationPrompt.confirm("Simulate the rest of the day?");
        }
    }

    // plays the day's matches, then ticks the clock and applies the daily updates
    private DayMatchSimulation.Tally advanceOneDay() {
        var dailyMatches = new ArrayList<Match>();
        getDailyMatches().values().forEach(dailyMatches::addAll);
        var tally = DayMatchSimulation.run(this, dailyMatches);
        if (tally.failed() > 0) {
            LOG.warn("{} match(es) on {} were not simulated", tally.failed(), clock.getCurrentDate());
        }
        conductTrainings(clock.getCurrentDate());
        clock.plusDays(1);
        clock.adjustViewDay();
        forEachActivePlayer(Player::decreaseFatigue);
        if (MonthDay.from(clock.getCurrentDate()).equals(MonthDay.of(1, 1))) {
            AssociationFactory.recreateLeagues(this);
        }
        LOG.debug("NEW DAY: {}", clock.getCurrentDate());
        return tally;
    }

    // runs the trainings scheduled for the day that is ending; the training is consumed so it runs only once
    private void conductTrainings(LocalDate day) {
        for (var training : trainings.stream().filter(t -> t.day().equals(day)).toList()) {
            trainings.remove(training);
            var team = getTeamById(training.teamId());
            if (team != null) {
                conductTraining(team);
            }
        }
    }

    // STUB: only fatigue is applied for now; attribute adjustments for trainings are still to be designed
    private void conductTraining(Team team) {
        for (var info : team.getPlayers()) {
            var player = registeredPlayers.get(info.getPlayerId());
            if (player != null) {
                player.increaseFatigue(ActivityType.TRAINING);
            }
        }
    }
}


