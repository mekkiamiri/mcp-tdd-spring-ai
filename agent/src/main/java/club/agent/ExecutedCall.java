package club.agent;

import java.io.Serializable;

public record ExecutedCall(String id, String tool, String arguments, String result) implements Serializable {
}
