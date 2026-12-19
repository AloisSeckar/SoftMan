package elrh.softman.utils;

import java.util.random.RandomGenerator;

/** Match-local generator whose state can be saved and restored. */
public final class MatchRandom implements RandomGenerator {

    private long state;

    public MatchRandom(long state) {
        this.state = state;
    }

    public long getState() {
        return state;
    }

    @Override
    public long nextLong() {
        long value = state += 0x9E3779B97F4A7C15L;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
