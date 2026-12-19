package club.agent;

import java.io.Serializable;

public record AppelDemande(String id, String outil, String arguments) implements Serializable {
}
