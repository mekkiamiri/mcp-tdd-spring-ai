package club.e2e;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import tools.jackson.databind.json.JsonMapper;

public final class Cassette {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String RECORD = "run with E2E_MODE=record and a model key";

    private final Path file;

    public Cassette(Path file) {
        this.file = file;
    }

    public List<Trial> trials(String words, String fingerprint, int attempts) {
        Recording recording = read().get(words);
        if (recording == null) {
            throw new AssertionError("no trial recorded for \"" + words + "\" in " + file + ": " + RECORD);
        }
        if (!recording.fingerprint().equals(fingerprint)) {
            throw new AssertionError("stale e2e cassette for \"" + words + "\": the tools/list read by the model changed "
                    + "since the recording (recorded " + abbreviated(recording.fingerprint()) + ", current "
                    + abbreviated(fingerprint) + "). Run the model again (E2E_MODE=live), read the trials, then record "
                    + "(E2E_MODE=record).");
        }
        if (recording.trials().size() < attempts) {
            throw new AssertionError("the cassette holds " + recording.trials().size() + " trials for \"" + words
                    + "\", the scenario asks for " + attempts + ": " + RECORD);
        }
        return recording.trials().subList(0, attempts);
    }

    public void write(String words, Recording recording) {
        TreeMap<String, Recording> all = new TreeMap<>(read());
        all.put(words, recording);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(new Content(all)) + "\n");
        } catch (java.io.IOException e) {
            throw new IllegalStateException("cannot write " + file, e);
        }
    }

    private Map<String, Recording> read() {
        if (!Files.exists(file)) {
            return Map.of();
        }
        return JSON.readValue(file.toFile(), Content.class).requests();
    }

    private static String abbreviated(String fingerprint) {
        return fingerprint.substring(0, Math.min(12, fingerprint.length()));
    }

    record Content(TreeMap<String, Recording> requests) {
    }
}
