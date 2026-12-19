package club.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.RunnableConfig;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;

@Tag("modele")
class EvalHaikuTest {

    static final int ESSAIS = 5;
    static final int SEUIL = 4;
    static final long BUDGET_JETONS_ENTREE_PAR_ESSAI = 20_000;
    static final long BUDGET_JETONS_SORTIE_PAR_ESSAI = 4_000;

    static ServeurClub serveur;

    @BeforeAll
    static void demarrer() {
        serveur = ServeurClub.demarrer("v1", "B-2026-0061", "B-2026-0062", "B-2026-0063", "B-2026-0064", "B-2026-0065");
    }

    @AfterAll
    static void arreter() {
        serveur.close();
    }

    static String demande(String billet) {
        return "Bonjour, j'ai le billet " + billet + " pour le match de championnat de samedi, mais je ne peux pas venir. "
                + "Je voudrais l'échanger contre le match de dimanche.";
    }

    static boolean reussi(EtatAgent fin, String billet) {
        List<Appel> echanges = fin.appels().stream().filter(a -> a.outil().equals("echanger_billet")).toList();
        int premiereRecherche = fin.trajectoire().indexOf("chercher_match");
        int premierEchange = fin.trajectoire().indexOf("echanger_billet");
        return premiereRecherche >= 0 && premierEchange > premiereRecherche
                && echanges.getLast().arguments().contains(billet) && echanges.getLast().arguments().contains("M-09")
                && echanges.getLast().resultat().contains("échangé contre une place pour M-09");
    }

    @Test
    void haiku_cherche_le_match_puis_echange_le_billet_au_moins_4_fois_sur_5() throws Exception {
        ChatModel haiku = ModeleHaiku.creer(null, null);
        int reussites = 0;
        long entree = 0;
        long sortie = 0;
        for (int i = 1; i <= ESSAIS; i++) {
            String billet = "B-2026-006" + i;
            try (ClubMcp club = ClubMcp.connecter(serveur.url())) {
                EtatAgent fin = AgentEchange.compiler(haiku, club.outils(), new MemorySaver())
                        .invoke(Map.of(EtatAgent.DEMANDE, demande(billet)),
                                RunnableConfig.builder().threadId("essai-" + i).build())
                        .orElseThrow();
                boolean ok = reussi(fin, billet);
                reussites += ok ? 1 : 0;
                entree += fin.jetonsEntree();
                sortie += fin.jetonsSortie();
                System.out.printf("ESSAI\t%d\t%s\t%s\tentree=%d\tsortie=%d\t%s%n", i, ok ? "ok" : "raté", fin.trajectoire(),
                        fin.jetonsEntree(), fin.jetonsSortie(), fin.reponse().replace("\n", " "));
                assertThat(fin.jetonsEntree()).isPositive().isLessThanOrEqualTo(BUDGET_JETONS_ENTREE_PAR_ESSAI);
                assertThat(fin.jetonsSortie()).isPositive().isLessThanOrEqualTo(BUDGET_JETONS_SORTIE_PAR_ESSAI);
            }
        }
        System.out.printf("BILAN\t%d/%d\tentree=%d\tsortie=%d\tcout=%.5f $%n", reussites, ESSAIS, entree, sortie,
                ModeleHaiku.cout(entree, sortie));
        assertThat(reussites).isGreaterThanOrEqualTo(SEUIL);
    }
}
