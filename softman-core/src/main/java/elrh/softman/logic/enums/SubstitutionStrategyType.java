package elrh.softman.logic.enums;

import elrh.softman.logic.interfaces.ISubstitutionStrategy;
import elrh.softman.logic.strategy.PreferAttributesSubstitutionStrategy;
import elrh.softman.logic.strategy.PreferStatsSubstitutionStrategy;
import elrh.softman.logic.strategy.PreferYoungSubstitutionStrategy;
import elrh.softman.logic.strategy.RandomSubstitutionStrategy;
import java.util.random.RandomGenerator;

public enum SubstitutionStrategyType {
    RANDOM,
    PREFER_ATTRIBUTES,
    PREFER_STATS,
    PREFER_YOUNG;

    public ISubstitutionStrategy create(RandomGenerator random) {
        return switch (this) {
            case RANDOM -> new RandomSubstitutionStrategy(random);
            case PREFER_ATTRIBUTES -> new PreferAttributesSubstitutionStrategy(random);
            case PREFER_STATS -> new PreferStatsSubstitutionStrategy(random);
            case PREFER_YOUNG -> new PreferYoungSubstitutionStrategy(random);
        };
    }
}
