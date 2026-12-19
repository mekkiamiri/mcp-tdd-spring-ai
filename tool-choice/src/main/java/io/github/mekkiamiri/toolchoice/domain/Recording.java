package io.github.mekkiamiri.toolchoice.domain;

import java.time.LocalDate;
import java.util.List;

public record Recording(CatalogFingerprint fingerprint, String model, LocalDate date, List<Choice> choices) {

    public Recording {
        choices = List.copyOf(choices);
    }
}
