package io.github.mekkiamiri.toolchoice.model;

import java.util.Locale;

public record Pricing(double inputPerMillion, double outputPerMillion) {

    public static final Pricing FREE = new Pricing(0, 0);
    public static final Pricing HAIKU = new Pricing(0.10, 0.50);

    public Pricing {
        if (inputPerMillion < 0 || outputPerMillion < 0) {
            throw new IllegalArgumentException("impossible pricing: " + inputPerMillion + " / " + outputPerMillion);
        }
    }

    public static Pricing from(String text) {
        String[] prices = text.strip().split("/");
        if (prices.length != 2) {
            throw new IllegalArgumentException("pricing expected as input/output in $ per million tokens: "
                    + text);
        }
        return new Pricing(Double.parseDouble(prices[0].strip()), Double.parseDouble(prices[1].strip()));
    }

    public static Pricing forModel(String model) {
        return model.toLowerCase(Locale.ROOT).contains("haiku") ? HAIKU : FREE;
    }

    public double cost(long inputTokens, long outputTokens) {
        return (inputTokens * inputPerMillion + outputTokens * outputPerMillion) / 1_000_000;
    }
}
