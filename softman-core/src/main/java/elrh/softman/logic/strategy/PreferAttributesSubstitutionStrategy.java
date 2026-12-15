package elrh.softman.logic.strategy;

import elrh.softman.logic.MatchSimulator;
import elrh.softman.logic.core.data.PlayerInfo;
import java.util.random.RandomGenerator;

public class PreferAttributesSubstitutionStrategy extends PreferSubstitutionStrategy {

    public PreferAttributesSubstitutionStrategy(RandomGenerator random) {
        super(random);
    }

    @Override
    protected double rank(MatchSimulator sim, PlayerInfo candidate) {
        return candidate.getAttributes().getBattingSkill();
    }

}
