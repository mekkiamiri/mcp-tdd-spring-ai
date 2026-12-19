package exemple.club.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

class DoubleAppelTest {

    static final int BILLETS = 2_000;
    static final int APPELS_SIMULTANES = 4;

    @Test
    void l_agent_qui_rappelle_rembourser_billet_en_meme_temps_ne_rembourse_le_billet_qu_une_fois() throws Exception {
        Billetterie billetterie = new Billetterie();
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, billetterie);
        List<String> rembourses = new ArrayList<>();
        try (ExecutorService executeur = Executors.newFixedThreadPool(APPELS_SIMULTANES)) {
            for (int i = 0; i < BILLETS; i++) {
                String numero = String.format("B-2026-%04d", i);
                billetterie.acheter(numero);
                CyclicBarrier depart = new CyclicBarrier(APPELS_SIMULTANES);
                Callable<Reponse> appel = () -> {
                    depart.await();
                    return outils.appeler("rembourser_billet", Map.of("numero_billet", numero));
                };
                List<Future<Reponse>> reponses = new ArrayList<>();
                for (int a = 0; a < APPELS_SIMULTANES; a++) {
                    reponses.add(executeur.submit(appel));
                }
                long succes = 0;
                for (Future<Reponse> reponse : reponses) {
                    if (!reponse.get().erreur()) {
                        succes++;
                    }
                }
                if (succes > 1) {
                    rembourses.add(numero + " remboursé " + succes + " fois");
                }
            }
        }
        assertThat(rembourses).isEmpty();
    }

    @Test
    void le_rappel_d_un_remboursement_deja_fait_ne_rembourse_rien_de_plus() {
        Billetterie billetterie = new Billetterie();
        billetterie.acheter("B-2026-0042");
        ServiceOutils outils = new ServiceOutils(VersionCatalogue.V1, billetterie);

        Reponse premier = outils.appeler("rembourser_billet", Map.of("numero_billet", "B-2026-0042"));
        Map<String, Billetterie.Etat> apres = billetterie.instantane();
        Reponse rappel = outils.appeler("rembourser_billet", Map.of("numero_billet", "B-2026-0042"));

        assertThat(premier.erreur()).isFalse();
        assertThat(rappel.erreur()).isTrue();
        assertThat(billetterie.instantane()).isEqualTo(apres);
    }
}
