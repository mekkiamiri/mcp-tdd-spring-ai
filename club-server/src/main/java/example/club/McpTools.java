package example.club;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import example.club.domain.CatalogVersion;
import example.club.domain.ErrorStyle;
import example.club.domain.TicketOffice;
import example.club.domain.TicketingCatalog;
import example.club.domain.ToolField;
import example.club.domain.ToolReply;
import example.club.domain.ToolService;
import example.club.domain.ToolSpec;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;

@Configuration(proxyBeanMethods = false)
class McpTools {

    @Bean
    CatalogVersion catalogVersion(@Value("${catalog.version:v1}") String version) {
        return CatalogVersion.from(version);
    }

    @Bean
    ErrorStyle errorStyle(@Value("${errors:explicit}") String style) {
        return ErrorStyle.from(style);
    }

    @Bean
    TicketOffice ticketOffice(@Value("${ticketing.purchased:B-2026-0042}") List<String> purchased) {
        TicketOffice office = new TicketOffice();
        purchased.forEach(office::buy);
        return office;
    }

    @Bean
    CallCounter callCounter() {
        return new CallCounter();
    }

    @Bean
    List<McpSyncTool> tools(CatalogVersion version, TicketOffice office, ErrorStyle style, CallCounter counter) {
        ToolService service = new ToolService(version, office, style);
        return TicketingCatalog.of(version).stream()
                .map(spec -> McpSyncTool.of(tool(spec), (context, request) -> {
                    counter.count();
                    ToolReply reply = service.call(request.name(),
                            request.arguments() == null ? Map.of() : request.arguments());
                    return McpSyncResponse.result(McpSchema.CallToolResult.builder()
                            .addContent(McpSchema.TextContent.builder(reply.text()).build())
                            .isError(reply.error()).build());
                }))
                .toList();
    }

    static McpSchema.Tool tool(ToolSpec spec) {
        Map<String, Object> properties = new LinkedHashMap<>();
        for (ToolField field : spec.fields()) {
            Map<String, Object> property = new LinkedHashMap<>();
            property.put("type", field.type());
            property.put("description", field.description());
            properties.put(field.name(), property);
        }
        List<String> required = spec.fields().stream().filter(ToolField::required).map(ToolField::name).toList();
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", required);
        return McpSchema.Tool.builder(spec.name(), schema).description(spec.description()).build();
    }
}
