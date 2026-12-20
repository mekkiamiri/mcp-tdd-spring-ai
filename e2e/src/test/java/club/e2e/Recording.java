package club.e2e;

import java.util.List;

public record Recording(String fingerprint, String model, String date, List<Trial> trials) {

    public Recording {
        trials = List.copyOf(trials);
    }
}
