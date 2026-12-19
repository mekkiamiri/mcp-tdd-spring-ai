package club.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.tool.ToolCallback;

public class NoeudOutils implements NodeAction<EtatAgent> {

    private final Map<String, ToolCallback> outils;

    public NoeudOutils(List<ToolCallback> outils) {
        this.outils = outils.stream().collect(Collectors.toMap(o -> o.getToolDefinition().name(), Function.identity()));
    }

    @Override
    public Map<String, Object> apply(EtatAgent etat) {
        List<Appel> faits = new ArrayList<>();
        for (AppelDemande demande : etat.aExecuter()) {
            ToolCallback outil = outils.get(demande.outil());
            String resultat = outil == null ? "Outil inconnu : " + demande.outil() + "."
                    : outil.call(demande.arguments());
            faits.add(new Appel(demande.id(), demande.outil(), demande.arguments(), resultat));
        }
        return Map.of(EtatAgent.APPELS, faits, EtatAgent.A_EXECUTER, List.of());
    }
}
