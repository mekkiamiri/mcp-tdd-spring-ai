package club.agent;

import java.io.Serializable;

public record RequestedCall(String id, String tool, String arguments) implements Serializable {
}
