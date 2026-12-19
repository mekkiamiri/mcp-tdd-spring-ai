package example.club.domain;

import java.util.List;

public record ToolSpec(String name, String description, List<ToolField> fields) {

    public ToolSpec {
        fields = List.copyOf(fields);
    }
}
