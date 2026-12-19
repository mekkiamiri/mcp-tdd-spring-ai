package club.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

class NoeudOutilsTest {

    static final String ARGUMENTS = "{\"competition\":\"championnat\"}";

    record OutilFactice(String nom, String reponse, List<String> recus) implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return ToolDefinition.builder().name(nom).description(nom).inputSchema("{}").build();
        }

        @Override
        public String call(String arguments) {
            recus.add(arguments);
            return reponse;
        }
    }

    @Test
    void le_noeud_outils_execute_l_appel_demande_et_l_ajoute_a_la_trajectoire() throws Exception {
        List<String> recus = new ArrayList<>();
        NoeudOutils noeud = new NoeudOutils(List.of(new OutilFactice("chercher_match", "M-09 dimanche 16h", recus)));
        EtatAgent etat = new EtatAgent(Map.of(EtatAgent.A_EXECUTER,
                List.of(new AppelDemande("c1", "chercher_match", ARGUMENTS))));

        Map<String, Object> miseAJour = noeud.apply(etat);

        assertThat(recus).containsExactly(ARGUMENTS);
        assertThat(miseAJour).containsEntry(EtatAgent.APPELS,
                List.of(new Appel("c1", "chercher_match", ARGUMENTS, "M-09 dimanche 16h")));
        assertThat(miseAJour).containsEntry(EtatAgent.A_EXECUTER, List.of());
    }

    @Test
    void un_outil_inconnu_rend_une_erreur_lisible_au_modele_sans_exception() throws Exception {
        NoeudOutils noeud = new NoeudOutils(List.of());
        EtatAgent etat = new EtatAgent(Map.of(EtatAgent.A_EXECUTER,
                List.of(new AppelDemande("c1", "annuler_match", "{}"))));

        Map<String, Object> miseAJour = noeud.apply(etat);

        assertThat(miseAJour).containsEntry(EtatAgent.APPELS,
                List.of(new Appel("c1", "annuler_match", "{}", "Outil inconnu : annuler_match.")));
    }

    @Test
    void l_arete_va_aux_outils_tant_que_le_modele_demande_un_appel() {
        EtatAgent avecAppel = new EtatAgent(Map.of(EtatAgent.A_EXECUTER,
                List.of(new AppelDemande("c1", "chercher_match", ARGUMENTS))));
        EtatAgent sansAppel = new EtatAgent(Map.of(EtatAgent.A_EXECUTER, List.of()));

        assertThat(Routage.apresModele(avecAppel)).isEqualTo(Routage.OUTILS);
        assertThat(Routage.apresModele(sansAppel)).isEqualTo(Routage.FIN);
    }
}
