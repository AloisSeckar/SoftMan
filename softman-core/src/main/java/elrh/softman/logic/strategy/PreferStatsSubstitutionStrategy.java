package elrh.softman.logic.strategy;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.core.data.PlayerInfo;
import java.util.random.RandomGenerator;

public class PreferStatsSubstitutionStrategy extends PreferSubstitutionStrategy {

    public PreferStatsSubstitutionStrategy(RandomGenerator random) {
        super(random);
    }

    // players without at-bats this season rank last
    @Override
    protected double rank(MatchSimulator sim, PlayerInfo candidate) {
        int year = sim.getWorld().getClock().getYear();
        var season = sim.getWorld().getPlayerById(candidate.getPlayerId()).getSeasonTotal(year);
        if (season.getBAB() == 0) {
            return -1;
        }
        return (double) season.getBH() / season.getBAB();
    }

}
