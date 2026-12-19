package elrh.softman.logic;

import elrh.softman.logic.core.Match;
import elrh.softman.utils.ErrorUtils;
import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.RecursiveTask;

/** Simulates the unfinished matches of one day, in parallel when there is more than one. */
final class DayMatchSimulation extends RecursiveTask<DayMatchSimulation.Tally> {

    /**
     * Counts of matches played and matches that raised an error.
     *
     * @param simulated matches played
     * @param failed    matches that raised an error
     */
    record Tally(int simulated, int failed) {

        static final Tally NONE = new Tally(0, 0);

        Tally plus(Tally other) {
            return new Tally(simulated + other.simulated, failed + other.failed);
        }
    }

    private final World world;
    private final List<Match> matches;

    private DayMatchSimulation(World world, List<Match> matches) {
        this.world = world;
        this.matches = matches;
    }

    /**
     * Simulates the given matches of one day.
     *
     * @param world   world providing the per-match random generators
     * @param matches matches scheduled for the day
     * @return counts of played and failed matches
     */
    static Tally run(World world, List<Match> matches) {
        var task = new DayMatchSimulation(world, matches);
        // a single match runs inline, the pool would only add overhead
        return matches.size() <= 1 ? task.compute() : ForkJoinPool.commonPool().invoke(task);
    }

    @Override
    protected Tally compute() {
        if (matches.size() <= 1) {
            return matches.isEmpty() ? Tally.NONE : simulate(matches.get(0));
        }
        var subtasks = matches.stream().map(match -> new DayMatchSimulation(world, List.of(match))).toList();
        return ForkJoinTask.invokeAll(subtasks).stream()
                .map(DayMatchSimulation::join)
                .reduce(Tally.NONE, Tally::plus);
    }

    private Tally simulate(Match match) {
        if (match.isFinished()) {
            return Tally.NONE;
        }
        try {
            var simulator = match.isActive() ? world.getLiveSimulator(match.getId()) : new MatchSimulator(world, match);
            simulator.simulateMatch();
            return new Tally(1, 0);
        } catch (Exception ex) {
            ErrorUtils.handleException("DayMatchSimulation.simulate", ex);
            return new Tally(0, 1);
        }
    }
}
