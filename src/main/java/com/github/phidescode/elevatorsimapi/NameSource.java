package com.github.phidescode.elevatorsimapi;

import java.util.List;
import java.util.Random;

public class NameSource {

    private final List<String> names;
    private final Random random;

    public NameSource(List<String> names, Random random) {
        this.names = List.copyOf(names);
        this.random = random;
    }

    public String nextName() {
        return names.get(random.nextInt(names.size()));
    }
}
