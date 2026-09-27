package com.github.phidescode.elevatorsimapi;

import java.util.List;
import java.util.Random;

/**
 * Supplies random names from a fixed pool. Inject {@link Random} for
 * deterministic tests.
 */
public class NameSource {

    private final List<String> names;
    private final Random random;

    /**
     * @param names  Non-empty pool of names to choose from.
     * @param random Source of randomness for selection.
     */
    public NameSource(List<String> names, Random random) {
        this.names = List.copyOf(names);
        this.random = random;
    }

    /**
     * @return The next randomly chosen name from the pool.
     */
    public String nextName() {
        return names.get(random.nextInt(names.size()));
    }
}
