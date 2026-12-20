package example.variants;

import java.util.List;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfilesResolver;

import example.club.McpServerApplication;
import example.club.TicketingTools;

@SpringBootConfiguration
@EnableAutoConfiguration
@ConfigurationPropertiesScan(basePackageClasses = McpServerApplication.class)
@ComponentScan(basePackageClasses = { McpServerApplication.class, CatalogVariants.class },
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = { McpServerApplication.class, TicketingTools.class }))
public class CatalogVariants {

    public static final List<String> VERSIONS = List.of("v1", "v1.1", "v2", "v3", "v1-neutral", "v1.1-bis",
            "v1.1-discreet", "v4");

    public static void main(String[] args) {
        SpringApplication.run(CatalogVariants.class, args);
    }

    public static ConfigurableApplicationContext start(String version, String... args) {
        if (!VERSIONS.contains(version)) {
            throw new IllegalArgumentException("Unknown catalog version: " + version);
        }
        SpringApplicationBuilder builder = "v1".equals(version) ? new SpringApplicationBuilder(McpServerApplication.class)
                : new SpringApplicationBuilder(CatalogVariants.class).profiles(version);
        return builder.run(args);
    }

    @Profile("v1")
    @Import(TicketingTools.class)
    static class Production {
    }

    public static final class Selected implements ActiveProfilesResolver {

        @Override
        public String[] resolve(Class<?> testClass) {
            return new String[] { System.getProperty("club.catalog", "v1") };
        }
    }
}
