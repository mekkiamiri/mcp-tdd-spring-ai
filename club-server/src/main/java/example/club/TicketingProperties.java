package example.club;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import example.club.domain.ErrorStyle;

@ConfigurationProperties("ticketing")
public record TicketingProperties(@DefaultValue("B-2026-0042") List<String> purchased,
        @DefaultValue("explicit") ErrorStyle errors) {
}
