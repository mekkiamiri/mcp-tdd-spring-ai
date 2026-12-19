package io.github.mekkiamiri.toolchoice.model;

import java.net.URI;

public record ModelContext(URI witnessServer, String system, String modelName, double budget) {
}
