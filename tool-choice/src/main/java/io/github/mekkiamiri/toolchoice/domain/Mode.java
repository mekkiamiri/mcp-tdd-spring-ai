package io.github.mekkiamiri.toolchoice.domain;

import java.util.Locale;

public enum Mode {
    REPLAY("replay", false),
    LIVE("live", true),
    RECORD("record", true);

    private final String code;
    private final boolean callsTheModel;

    Mode(String code, boolean callsTheModel) {
        this.code = code;
        this.callsTheModel = callsTheModel;
    }

    public static Mode from(String value) {
        if (value == null || value.isBlank()) {
            return REPLAY;
        }
        String read = value.strip().toLowerCase(Locale.ROOT);
        for (Mode mode : values()) {
            if (mode.code.equals(read)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("unknown mode: " + value + " (replay, live or record)");
    }

    public boolean callsTheModel() {
        return callsTheModel;
    }

    @Override
    public String toString() {
        return code;
    }
}
