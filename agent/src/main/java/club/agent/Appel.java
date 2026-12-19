package club.agent;

import java.io.Serializable;

public record Appel(String id, String outil, String arguments, String resultat) implements Serializable {
}
