package elrh.softman.logic.commands;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.Result;
import elrh.softman.logic.World;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.Match;
import elrh.softman.logic.core.data.TrainingDay;
import elrh.softman.logic.core.data.Uniform;
import elrh.softman.logic.enums.PlayerGender;
import elrh.softman.utils.Constants;
import elrh.softman.utils.ErrorUtils;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Validates and executes {@link Command}s. Every request is checked here, so the GUI cannot bypass the rules.
 * Also owns the live {@link MatchSimulator} of each match, so in-progress state survives UI reloads within a session.
 */
public class CommandHandler {

    private final World world;
    private final Map<Long, MatchSimulator> liveSimulators = new ConcurrentHashMap<>();

    public CommandHandler(World world) {
        this.world = world;
    }

    public void reset() {
        liveSimulators.clear();
    }

    public Result execute(Command command) {
        try {
            return switch (command) {
                case Command.SetUniform cmd -> setUniform(cmd);
                case Command.SetLineup cmd -> setLineup(cmd);
                case Command.Substitute cmd -> substitute(cmd);
                case Command.ChangePosition cmd -> changePosition(cmd);
                case Command.DpPlayDefenseForFlex cmd -> dpPlayDefenseForFlex(cmd);
                case Command.StartMatch cmd -> startMatch(cmd);
                case Command.PlayMatch cmd -> playMatch(cmd);
                case Command.ScheduleTraining cmd -> scheduleTraining(cmd);
                case Command.CancelTraining cmd -> cancelTraining(cmd);
            };
        } catch (Exception ex) {
            return ErrorUtils.handleException("CommandHandler.execute", ex);
        }
    }

    /**
     * Returns the simulator holding the in-progress state of a match, created on first use.
     *
     * @param match match to simulate
     * @return simulator bound to this session
     */
    public MatchSimulator getLiveSimulator(Match match) {
        return liveSimulators.computeIfAbsent(match.getId(), id -> {
            var sim = new MatchSimulator(world, match);
            sim.setManagedTeamId(managedTeamId(match));
            return sim;
        });
    }

    private Result setLineup(Command.SetLineup cmd) {
        var team = world.getTeamById(cmd.teamId());
        if (team == null) {
            return new Result(false, String.format("Team %s not found", cmd.teamId()));
        }
        if (!world.getUser().userManagesTeam(cmd.teamId())) {
            return new Result(false, "Only the lineup of your own team can be changed");
        }
        var lineup = cmd.lineup();
        if (lineup == null || !cmd.teamId().equals(lineup.getLineupInfo().getTeamId())) {
            return new Result(false, "Lineup does not belong to the team");
        }
        var check = lineup.checkComplete();
        if (!check.ok()) {
            return check;
        }
        team.setLineup(lineup.copyForTeam(world.getIds()));
        return Constants.RESULT_OK;
    }

    private Result setUniform(Command.SetUniform cmd) {
        var club = world.getClubById(cmd.clubId());
        if (club == null) {
            return new Result(false, "Club not found");
        }
        if (club != world.getUser().getActiveClub()) {
            return new Result(false, "Only the uniforms of your own club can be changed");
        }
        if (cmd.gender() == null || cmd.uniform() == null) {
            return new Result(false, "A gender and uniform are required");
        }
        if (cmd.gender() == PlayerGender.M && cmd.uniform().pantsStyle() == Uniform.PantsStyle.SHORT) {
            return new Result(false, "Shorts are only available for female teams");
        }
        club.getClubInfo().setUniform(cmd.gender(), cmd.home(), cmd.uniform());
        return Constants.RESULT_OK;
    }

    private Result substitute(Command.Substitute cmd) {
        var found = findManagedLineup(cmd.matchId(), cmd.teamId());
        if (!found.ok()) {
            return found.result();
        }
        return getLiveSimulator(found.match()).substitute(found.lineup(), cmd.batOrder(), cmd.player(),
            cmd.defensivePosition(), cmd.returnFlexToSpot10());
    }

    private Result changePosition(Command.ChangePosition cmd) {
        var found = findManagedLineup(cmd.matchId(), cmd.teamId());
        if (!found.ok()) {
            return found.result();
        }
        return getLiveSimulator(found.match()).changePosition(found.lineup(), cmd.batOrder(), cmd.position());
    }

    private Result dpPlayDefenseForFlex(Command.DpPlayDefenseForFlex cmd) {
        var found = findManagedLineup(cmd.matchId(), cmd.teamId());
        if (!found.ok()) {
            return found.result();
        }
        return getLiveSimulator(found.match()).dpPlayDefenseForFlex(found.lineup());
    }

    private Result startMatch(Command.StartMatch cmd) {
        var match = world.getMatchById(cmd.matchId());
        if (match == null) {
            return new Result(false, String.format("Match %s not found", cmd.matchId()));
        }
        if (!world.isTodayMatch(match)) {
            return new Result(false, "Only today's matches can be started");
        }
        if (match.isFinished()) {
            return new Result(false, "Match is already finished");
        }
        getLiveSimulator(match).startMatch();
        return Constants.RESULT_OK;
    }

    private Result playMatch(Command.PlayMatch cmd) {
        var match = world.getMatchById(cmd.matchId());
        if (match == null) {
            return new Result(false, String.format("Match %s not found", cmd.matchId()));
        }
        if (!world.isTodayMatch(match)) {
            return new Result(false, "Only today's matches can be simulated");
        }
        if (match.isFinished()) {
            return new Result(false, "Match is already finished");
        }
        var sim = getLiveSimulator(match);
        if (cmd.scope() == Command.PlayMatch.Scope.PLAY || cmd.scope() == Command.PlayMatch.Scope.PITCH) {
            // PH/PR must be settled before the managed team takes the field; unsettled ones at game end don't matter
            var managed = managedLineup(match);
            if (managed != null) {
                var check = sim.checkDefense(managed);
                if (!check.ok()) {
                    return new Result(false, "Set up your defense first: " + check.message());
                }
            }
        }
        switch (cmd.scope()) {
            case PITCH -> sim.simulatePitch();
            case PLAY -> sim.simulatePlay();
            case INNING -> sim.simulateInning();
            case MATCH -> sim.simulateMatch();
        }
        return Constants.RESULT_OK;
    }

    private Result scheduleTraining(Command.ScheduleTraining cmd) {
        var check = checkTrainingDay(cmd.teamId(), cmd.day());
        if (!check.ok()) {
            return check;
        }
        if (world.getTrainingDays(cmd.teamId()).contains(cmd.day())) {
            return new Result(false, "Training is already scheduled for this day");
        }
        if (isMatchDay(cmd.teamId(), cmd.day())) {
            return new Result(false, "Training cannot be scheduled on a match day");
        }
        world.addTraining(new TrainingDay(cmd.teamId(), cmd.day()));
        return Constants.RESULT_OK;
    }

    private Result cancelTraining(Command.CancelTraining cmd) {
        var check = checkTrainingDay(cmd.teamId(), cmd.day());
        if (!check.ok()) {
            return check;
        }
        var training = new TrainingDay(cmd.teamId(), cmd.day());
        if (!world.getAllTrainings().contains(training)) {
            return new Result(false, "No training is scheduled for this day");
        }
        world.removeTraining(training);
        return Constants.RESULT_OK;
    }

    private boolean isMatchDay(Long teamId, LocalDate day) {
        return world.getMatchesForTeam(teamId).stream()
            .anyMatch(m -> day.equals(m.getMatchInfo().getMatchDay()));
    }

    // trainings can be changed only for a managed team, from today on and within the current season
    private Result checkTrainingDay(Long teamId, LocalDate day) {
        if (world.getTeamById(teamId) == null) {
            return new Result(false, String.format("Team %s not found", teamId));
        }
        if (!world.getUser().userManagesTeam(teamId)) {
            return new Result(false, "Only trainings of your own team can be changed");
        }
        if (day.isBefore(world.getClock().getCurrentDate())) {
            return new Result(false, "Trainings can only be changed from today on");
        }
        if (day.getYear() != world.getClock().getYear()) {
            return new Result(false, "Trainings can only be planned within the current season");
        }
        return Constants.RESULT_OK;
    }

    private record ManagedLineup(Result result, Match match, Lineup lineup) {
        boolean ok() {
            return result.ok();
        }
    }

    private ManagedLineup findManagedLineup(Long matchId, Long teamId) {
        var match = world.getMatchById(matchId);
        if (match == null) {
            return new ManagedLineup(new Result(false, String.format("Match %s not found", matchId)), null, null);
        }
        if (match.isScheduled()) {
            return new ManagedLineup(new Result(false, "Match has not started yet"), null, null);
        }
        if (match.isFinished()) {
            return new ManagedLineup(new Result(false, "Match is already finished"), null, null);
        }
        if (!world.getUser().userManagesTeam(teamId)) {
            return new ManagedLineup(new Result(false, "Only your own team can be changed during a match"), null, null);
        }
        if (teamId.equals(match.getMatchInfo().getAwayTeamId())) {
            return new ManagedLineup(Constants.RESULT_OK, match, match.getAwayLineup());
        }
        if (teamId.equals(match.getMatchInfo().getHomeTeamId())) {
            return new ManagedLineup(Constants.RESULT_OK, match, match.getHomeLineup());
        }
        return new ManagedLineup(new Result(false, "Team is not playing this match"), null, null);
    }

    private Long managedTeamId(Match match) {
        var user = world.getUser();
        var awayId = match.getMatchInfo().getAwayTeamId();
        var homeId = match.getMatchInfo().getHomeTeamId();
        if (user.userManagesTeam(awayId)) {
            return awayId;
        }
        return user.userManagesTeam(homeId) ? homeId : null;
    }

    private Lineup managedLineup(Match match) {
        var teamId = managedTeamId(match);
        if (teamId == null) {
            return null;
        }
        return teamId.equals(match.getMatchInfo().getAwayTeamId()) ? match.getAwayLineup() : match.getHomeLineup();
    }
}
