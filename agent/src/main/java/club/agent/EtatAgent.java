package club.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

public class EtatAgent extends AgentState {

    public static final String DEMANDE = "demande";
    public static final String A_EXECUTER = "a_executer";
    public static final String APPELS = "appels";
    public static final String REPONSE = "reponse";
    public static final String JETONS_ENTREE = "jetons_entree";
    public static final String JETONS_SORTIE = "jetons_sortie";

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            A_EXECUTER, Channels.base(() -> List.<AppelDemande>of()),
            APPELS, Channels.appenderWithDuplicate(ArrayList::new),
            JETONS_ENTREE, Channels.<Long>base(Long::sum, () -> 0L),
            JETONS_SORTIE, Channels.<Long>base(Long::sum, () -> 0L));

    public EtatAgent(Map<String, Object> donnees) {
        super(donnees);
    }

    public String demande() {
        return this.<String>value(DEMANDE).orElse("");
    }

    public List<AppelDemande> aExecuter() {
        return this.<List<AppelDemande>>value(A_EXECUTER).orElse(List.of());
    }

    public List<Appel> appels() {
        return this.<List<Appel>>value(APPELS).orElse(List.of());
    }

    public List<String> trajectoire() {
        return appels().stream().map(Appel::outil).toList();
    }

    public long jetonsEntree() {
        return this.<Long>value(JETONS_ENTREE).orElse(0L);
    }

    public long jetonsSortie() {
        return this.<Long>value(JETONS_SORTIE).orElse(0L);
    }

    public String reponse() {
        return this.<String>value(REPONSE).orElse("");
    }
}
