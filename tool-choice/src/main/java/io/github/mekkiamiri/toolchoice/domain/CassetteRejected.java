package io.github.mekkiamiri.toolchoice.domain;

public class CassetteRejected extends AssertionError {

    public CassetteRejected(String message) {
        super(message);
    }
}
