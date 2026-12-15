package elrh.softman.logic.strategy;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.core.data.PlayerInfo;
import java.util.random.RandomGenerator;

public class PreferYoungSubstitutionStrategy extends PreferSubstitutionStrategy {

    public PreferYoungSubstitutionStrategy(RandomGenerator random) {
        super(random);
    }

    // a later birth year means a younger player
    @Override
    protected double rank(MatchSimulator sim, PlayerInfo candidate) {
        return candidate.getBirth();
    }

}
