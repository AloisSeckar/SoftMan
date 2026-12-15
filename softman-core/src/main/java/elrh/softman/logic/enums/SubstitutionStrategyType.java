package elrh.softman.logic.enums;

import elrh.softman.logic.interfaces.ISubstitutionStrategy;
import elrh.softman.logic.strategy.RandomSubstitutionStrategy;
import java.util.random.RandomGenerator;

public enum SubstitutionStrategyType {
    RANDOM;

    public ISubstitutionStrategy create(RandomGenerator random) {
        return switch (this) {
            case RANDOM -> new RandomSubstitutionStrategy(random);
        };
    }
}
