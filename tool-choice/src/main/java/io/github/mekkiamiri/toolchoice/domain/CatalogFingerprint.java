package io.github.mekkiamiri.toolchoice.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

public record CatalogFingerprint(String value) {

    private static final char FIELD_SEPARATOR = '\u001F';
    private static final char TOOL_SEPARATOR = '\u001E';

    public CatalogFingerprint {
        if (value == null || !value.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalArgumentException("invalid fingerprint: " + value);
        }
        value = value.toLowerCase(Locale.ROOT);
    }

    public static CatalogFingerprint of(List<DescribedTool> tools) {
        StringBuilder text = new StringBuilder();
        tools.stream().sorted(Comparator.comparing(DescribedTool::name)).forEach(tool -> text.append(tool.name())
                .append(FIELD_SEPARATOR).append(tool.description()).append(FIELD_SEPARATOR).append(tool.schema())
                .append(TOOL_SEPARATOR));
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8));
            return new CatalogFingerprint(HexFormat.of().formatHex(hash));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public String abbreviated() {
        return value.substring(0, 12);
    }

    @Override
    public String toString() {
        return abbreviated();
    }
}
