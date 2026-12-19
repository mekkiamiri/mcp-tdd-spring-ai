package io.github.mekkiamiri.choixoutil.modele;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

import io.github.mekkiamiri.choixoutil.domaine.Choix;
import io.github.mekkiamiri.choixoutil.mcp.ServeurTemoin;
import tools.jackson.databind.json.JsonMapper;

class ModeleSpringAiTest {

    static final String CATALOGUE = """
            {"tools":[
              {"name":"rembourser_billet","description":"Rembourse un billet acheté.",
               "inputSchema":{"type":"object","properties":{"numero_billet":{"type":"string"}}}},
              {"name":"chercher_match","description":"Cherche les matchs.","inputSchema":{"type":"object","properties":{}}}
            ]}""";

    ServeurTemoin temoin;
    List<Prompt> prompts = new ArrayList<>();

    @BeforeEach
    void demarrer() {
        temoin = ServeurTemoin.demarrer(JsonMapper.builder().build().readTree(CATALOGUE));
    }

    @AfterEach
    void arreter() {
        temoin.close();
    }

    ContexteModele contexte() {
        return new ContexteModele(temoin.url(), "Tu es l'assistant billetterie.", "petit-modele", 0.5);
    }

    FabriqueSpringAi fabrique(AssistantMessage reponse) {
        return fabrique(new ChatResponse(List.of(new Generation(reponse))), Tarif.GRATUIT);
    }

    FabriqueSpringAi fabrique(ChatResponse reponse, Tarif tarif) {
        return new FabriqueSpringAi() {
            @Override
            protected Tarif tarif(ContexteModele contexte) {
                return tarif;
            }

            @Override
            protected Budget budget(ContexteModele contexte) {
                return new Budget(contexte.budget());
            }

            @Override
            protected ChatModel chatModel(ContexteModele contexte) {
                return new ChatModel() {
                    @Override
                    public ChatResponse call(Prompt prompt) {
                        prompts.add(prompt);
                        return reponse;
                    }

                    @Override
                    public ChatOptions getOptions() {
                        return ToolCallingChatOptions.builder().build();
                    }
                };
            }
        };
    }

    @Test
    void l_appel_d_outil_demande_par_le_modele_est_lu_sans_etre_execute() {
        String nom = "rembourser_billet";
        Modele modele = fabrique(AssistantMessage.builder().toolCalls(List.of(new AssistantMessage.ToolCall("1",
                "function", nom, "{\"numero_billet\":\"B-2026-0042\"}"))).build()).creer(contexte());

        Choix choix = modele.choisir("Je suis malade.");

        assertThat(choix).isEqualTo(Choix.outil("rembourser_billet", Map.of("numero_billet", "B-2026-0042")));
        assertThat(temoin.appelsOutil()).isZero();
        assertThat(prompts).hasSize(1);
        assertThat(modele.nom()).isEqualTo("petit-modele");
    }

    @Test
    void le_modele_recoit_le_message_systeme_la_demande_et_les_outils_du_temoin() {
        fabrique(AssistantMessage.builder().content("Bonjour.").build()).creer(contexte()).choisir("Je suis malade.");

        Prompt prompt = prompts.getFirst();
        assertThat(prompt.getInstructions()).extracting(m -> m.getMessageType())
                .containsExactly(MessageType.SYSTEM, MessageType.USER);
        assertThat(prompt.getInstructions().getFirst().getText()).isEqualTo("Tu es l'assistant billetterie.");
        assertThat(prompt.getInstructions().getLast().getText()).isEqualTo("Je suis malade.");
        assertThat(((ToolCallingChatOptions) prompt.getOptions()).getToolCallbacks())
                .extracting(c -> c.getToolDefinition().description())
                .containsExactlyInAnyOrder("Rembourse un billet acheté.", "Cherche les matchs.");
    }

    @Test
    void sans_appel_d_outil_la_reponse_est_citee() {
        Choix choix = fabrique(AssistantMessage.builder().content("Je ne peux pas rembourser.").build())
                .creer(contexte()).choisir("Je suis malade.");
        assertThat(choix).isEqualTo(Choix.aucun("Je ne peux pas rembourser."));
    }

    @Test
    void sans_message_systeme_seule_la_demande_part() {
        fabrique(AssistantMessage.builder().content("ok").build())
                .creer(new ContexteModele(temoin.url(), "", "m", 0.5)).choisir("Je suis malade.");
        assertThat(prompts.getFirst().getInstructions()).extracting(m -> m.getMessageType())
                .containsExactly(MessageType.USER);
    }

    @Test
    void un_nom_prefixe_par_spring_ai_revient_au_nom_mcp() {
        assertThat(ModeleSpringAi.nomMcp("billetterie_rembourser_billet", List.of("chercher_match", "rembourser_billet")))
                .isEqualTo("rembourser_billet");
        assertThat(ModeleSpringAi.nomMcp("inconnu", List.of("chercher_match"))).isEqualTo("inconnu");
    }

    @Test
    void chaque_choix_ajoute_son_cout_au_budget_partage_et_le_budget_atteint_arrete_le_mode_reel() {
        ChatResponse reponse = new ChatResponse(List.of(new Generation(AssistantMessage.builder().content("ok").build())),
                ChatResponseMetadata.builder().usage(new DefaultUsage(1_000_000, 200_000)).build());
        Modele modele = fabrique(reponse, Tarif.HAIKU)
                .creer(new ContexteModele(temoin.url(), "", "claude-haiku-5-5", 0.2));

        modele.choisir("Je suis malade.");

        assertThat(modele.depense()).isCloseTo(0.2, within(1e-9));
        assertThatIllegalStateException().isThrownBy(() -> modele.choisir("Je suis malade."))
                .withMessageContaining("budget du mode réel atteint");
        assertThat(prompts).hasSize(1);
    }

    @Test
    void des_jetons_absents_comptent_zero() {
        assertThat(ModeleSpringAi.jetons(null)).isZero();
        assertThat(ModeleSpringAi.jetons(7)).isEqualTo(7);
    }

    @Test
    void sans_budget_fourni_la_fabrique_partage_un_budget_par_plafond() {
        FabriqueSpringAi fabrique = new FabriqueSpringAi() {
            @Override
            protected ChatModel chatModel(ContexteModele contexte) {
                return null;
            }
        };
        ContexteModele contexte = new ContexteModele(temoin.url(), "", "m", 0.0123);

        assertThat(fabrique.budget(contexte)).isSameAs(fabrique.budget(contexte));
        assertThat(fabrique.budget(contexte).plafond()).isEqualTo(0.0123);
        assertThat(fabrique.tarif(contexte)).isEqualTo(Tarif.GRATUIT);
    }
}
