package elrh.softman.logic.strategy;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.core.Lineup;
import elrh.softman.logic.core.data.PlayerInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.random.RandomGenerator;

// pinch hits for batters without H/BB/HP after 2 PAs, choosing the best available replacement by rank()
public abstract class PreferSubstitutionStrategy extends RandomSubstitutionStrategy {

    private static final int ELIGIBLE_PA = 2;

    // odds of the pull are (PA - 1) in 3: 33% after 2 PAs, 66% after 3 PAs, 100% from 4 PAs on
    private static final int PULL_ODDS_BASE = 3;

    protected PreferSubstitutionStrategy(RandomGenerator random) {
        super(random);
    }

    // higher rank is better; ties are broken randomly
    protected abstract double rank(MatchSimulator sim, PlayerInfo candidate);

    @Override
    public List<PlayerInfo> rankCandidates(MatchSimulator sim, List<PlayerInfo> candidates) {
        var ranked = super.rankCandidates(sim, candidates);
        ranked.sort(Comparator.comparingDouble((PlayerInfo player) -> rank(sim, player)).reversed());
        return ranked;
    }

    @Override
    protected void evaluatePinchHitter(MatchSimulator sim, Lineup lineup) {
        int batOrder = sim.getUpcomingBatOrder(lineup);
        var batter = lineup.getCurrentBatter(batOrder);
        if (batter == null) {
            return;
        }
        var stats = batter.getStats();
        if (stats.getBPA() < ELIGIBLE_PA || stats.getBH() + stats.getBBB() + stats.getBHP() > 0) {
            return;
        }
        if (random.nextInt(PULL_ODDS_BASE) >= stats.getBPA() - 1) {
            return;
        }

        var candidates = lineup.getAvailableReplacements(batOrder, true);
        if (candidates.isEmpty()) {
            return;
        }
        double best = Double.NEGATIVE_INFINITY;
        var top = new ArrayList<PlayerInfo>();
        for (var candidate : candidates) {
            double value = rank(sim, candidate);
            if (value > best) {
                best = value;
                top.clear();
            }
            if (value == best) {
                top.add(candidate);
            }
        }
        substituteOffensive(sim, lineup, batOrder, top.get(random.nextInt(top.size())));
    }

}
