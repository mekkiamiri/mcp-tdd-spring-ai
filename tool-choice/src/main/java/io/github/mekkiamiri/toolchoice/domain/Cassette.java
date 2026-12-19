package io.github.mekkiamiri.toolchoice.domain;

import java.util.Collections;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

public record Cassette(SortedMap<String, Recording> requests) {

    private static final String RECORD = "run with -Dtoolchoice.mode=record";

    public Cassette {
        requests = Collections.unmodifiableSortedMap(new TreeMap<>(requests));
    }

    public static Cassette empty() {
        return new Cassette(new TreeMap<>());
    }

    public Cassette with(String request, Recording recording) {
        TreeMap<String, Recording> next = new TreeMap<>(requests);
        next.put(request, recording);
        return new Cassette(next);
    }

    public boolean stale(String request, CatalogFingerprint current) {
        Recording recording = requests.get(request);
        return recording == null || !recording.fingerprint().equals(current);
    }

    public List<Choice> choicesFor(String request, CatalogFingerprint current, int attempts) {
        Recording recording = requests.get(request);
        if (recording == null) {
            throw new CassetteRejected("no choice recorded for \"" + request + "\": " + RECORD);
        }
        if (!recording.fingerprint().equals(current)) {
            throw new CassetteRejected("stale cassette for \"" + request + "\": the tool descriptions changed "
                    + "since the recording (recorded fingerprint " + recording.fingerprint().abbreviated()
                    + ", current catalog " + current.abbreviated() + "). Run again in live mode (-Dtoolchoice.mode=live), "
                    + "read the choices, then record (-Dtoolchoice.mode=record).");
        }
        if (recording.choices().size() < attempts) {
            throw new CassetteRejected("the cassette holds " + recording.choices().size() + " choices for \""
                    + request + "\", the test asks for " + attempts + ": " + RECORD);
        }
        return recording.choices().subList(0, attempts);
    }

}
