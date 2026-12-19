package club.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;

public class NoeudModele implements NodeAction<EtatAgent> {

    public static final String SYSTEME = "Tu es l'assistant billetterie d'un club de football. "
            + "Traite la demande du supporter avec les outils fournis, sans lui poser de question.";

    private final ChatModel modele;
    private final List<ToolCallback> outils;

    public NoeudModele(ChatModel modele, List<ToolCallback> outils) {
        this.modele = modele;
        this.outils = outils;
    }

    @Override
    public Map<String, Object> apply(EtatAgent etat) {
        ChatResponse reponse = modele.call(new Prompt(conversation(etat), optionsAvecOutils()));
        AssistantMessage sortie = reponse.getResult().getOutput();
        Usage usage = reponse.getMetadata().getUsage();
        Map<String, Object> miseAJour = new HashMap<>();
        miseAJour.put(EtatAgent.JETONS_ENTREE, jetons(usage.getPromptTokens()));
        miseAJour.put(EtatAgent.JETONS_SORTIE, jetons(usage.getCompletionTokens()));
        if (sortie.getToolCalls().isEmpty()) {
            miseAJour.put(EtatAgent.REPONSE, sortie.getText() == null ? "" : sortie.getText());
            miseAJour.put(EtatAgent.A_EXECUTER, List.of());
            return miseAJour;
        }
        miseAJour.put(EtatAgent.A_EXECUTER, sortie.getToolCalls().stream()
                .map(appel -> new AppelDemande(appel.id(), appel.name(), appel.arguments())).toList());
        return miseAJour;
    }

    private ChatOptions optionsAvecOutils() {
        if (modele.getOptions() instanceof ToolCallingChatOptions defaut) {
            return defaut.mutate().toolCallbacks(outils).build();
        }
        return ToolCallingChatOptions.builder().toolCallbacks(outils).build();
    }

    private static long jetons(Integer nombre) {
        return nombre == null ? 0L : nombre.longValue();
    }

    static List<Message> conversation(EtatAgent etat) {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(SYSTEME));
        messages.add(new UserMessage(etat.demande()));
        for (Appel appel : etat.appels()) {
            messages.add(AssistantMessage.builder().content("").properties(Map.of())
                    .toolCalls(List.of(new AssistantMessage.ToolCall(appel.id(), "function", appel.outil(), appel.arguments())))
                    .build());
            messages.add(ToolResponseMessage.builder()
                    .responses(List.of(new ToolResponseMessage.ToolResponse(appel.id(), appel.outil(), appel.resultat())))
                    .build());
        }
        return messages;
    }
}
