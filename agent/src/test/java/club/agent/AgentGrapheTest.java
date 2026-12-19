package club.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.bsc.langgraph4j.state.StateSnapshot;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

class AgentGrapheTest {

    static final String DEMANDE = "J'ai le billet B-2026-0042 pour samedi, je voudrais l'échanger contre le match de dimanche.";

    static ServeurClub serveur;

    @BeforeAll
    static void demarrer() {
        serveur = ServeurClub.demarrer("v1", "B-2026-0042");
    }

    @AfterAll
    static void arreter() {
        serveur.close();
    }

    @Test
    void l_agent_cherche_le_match_puis_echange_le_billet_avec_un_modele_simule() throws Exception {
        ScriptedChatModel modele = new ScriptedChatModel()
                .replyWithToolCall("chercher_match", "{\"competition\":\"championnat\"}")
                .replyWithToolCall("echanger_billet", "{\"numero_billet\":\"B-2026-0042\",\"match_cible\":\"M-09\"}")
                .reply("Votre billet est échangé contre le match de dimanche.");

        try (ClubMcp club = ClubMcp.connecter(serveur.url())) {
            MemorySaver memoire = new MemorySaver();
            CompiledGraph<EtatAgent> graphe = AgentEchange.compiler(modele, club.outils(), memoire);
            RunnableConfig config = RunnableConfig.builder().threadId("supporter-42").build();

            EtatAgent fin = graphe.invoke(Map.of(EtatAgent.DEMANDE, DEMANDE), config).orElseThrow();

            assertThat(fin.trajectoire()).containsExactly("chercher_match", "echanger_billet");
            assertThat(fin.appels().get(1).resultat()).contains("B-2026-0042 échangé contre une place pour M-09");
            assertThat(fin.reponse()).isEqualTo("Votre billet est échangé contre le match de dimanche.");

            assertThat(modele.getPrompts()).hasSize(3);
            ToolCallingChatOptions options = (ToolCallingChatOptions) modele.getPrompts().getFirst().getOptions();
            assertThat(options.getToolCallbacks()).extracting(outil -> outil.getToolDefinition().name())
                    .contains("chercher_match", "echanger_billet");
            assertThat(modele.getPrompts().get(1).getInstructions())
                    .filteredOn(ToolResponseMessage.class::isInstance)
                    .extracting(message -> ((ToolResponseMessage) message).getResponses().getFirst().responseData())
                    .singleElement().asString().contains("M-09 dimanche 16h");

            List<String> noeuds = new ArrayList<>(graphe.getStateHistory(config).stream().map(StateSnapshot::node).toList());
            Collections.reverse(noeuds);
            assertThat(noeuds).containsSubsequence("modele", "outils", "modele", "outils", "modele");
            assertThat(serveur.appelsOutil()).isEqualTo(2);
        }
    }
}
