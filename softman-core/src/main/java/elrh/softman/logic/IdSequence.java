package elrh.softman.logic;

import java.util.concurrent.atomic.AtomicLong;

/** Allocates positive identifiers within one world, including from parallel matches. */
public final class IdSequence {

    private final AtomicLong next = new AtomicLong(1);

    /**
     * Allocates the next identifier.
     *
     * @return an identifier unique in this world
     */
    public long allocate() {
        return next.getAndUpdate(value -> {
            if (value == Long.MAX_VALUE) {
                throw new IllegalStateException("World identifier sequence exhausted");
            }
            return value + 1;
        });
    }

    /**
     * Returns the next identifier for persistence.
     *
     * @return next unused identifier
     */
    public long nextValue() {
        return next.get();
    }

    /**
     * Restores the next identifier from a save.
     *
     * @param value next unused positive identifier
     */
    public void restore(long value) {
        if (value <= 0) {
            throw new IllegalArgumentException("Invalid world identifier sequence");
        }
        next.set(value);
    }
}
