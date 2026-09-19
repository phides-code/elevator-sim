package com.github.phidescode.elevatorsimapi;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

public class NameSourceTest {

    @Test
    void nextName_returnsNameFromPoolUsingRandom() {
        NameSource names = new NameSource(
                List.of("Alice", "Bob", "Carol"),
                new Random(0) // fixed seed → deterministic
        );

        String name = names.nextName();

        assertThat(name).isIn("Alice", "Bob", "Carol");
    }
}
