package tests.mesures;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;

import io.modelcontextprotocol.client.McpSyncClient;
import tests.commun.Club;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Tag("modele")
@EnabledIfSystemProperty(named = "mesure.serveur", matches = ".+")
class MesureSpringAiTest {

    static final int ESSAIS = 5;
    static final String BILLET = "B-2026-0042";
    static final JsonMapper JSON = JsonMapper.builder().build();
    static final Map<String, double[]> TARIFS = Map.of("haiku", new double[] { 0.10, 0.50 }, "sonnet",
            new double[] { 2.0, 10.0 });

    record Demande(String texte, String attendu) {
    }

    @Test
    void mesurer_les_11_demandes_5_fois() throws IOException {
        String serveur = System.getProperty("mesure.serveur");
        String nomModele = System.getProperty("mesure.modele", "claude-haiku-5-5");
        String catalogue = System.getProperty("mesure.catalogue", "v1");
        double budget = Double.parseDouble(System.getProperty("mesure.budget", "0.50"));
        Path sortie = Path.of(System.getProperty("mesure.sortie", "target/mesures"));
        Files.createDirectories(sortie);
        String court = nomModele.replace("claude-", "").replace("-5-5", "");
        Path journal = sortie.resolve("mesures-" + catalogue + "-" + court + ".jsonl");
        Files.deleteIfExists(journal);
        double[] tarif = TARIFS.entrySet().stream().filter(e -> nomModele.contains(e.getKey())).map(Map.Entry::getValue)
                .findFirst().orElseThrow();

        McpSyncClient client = Club.client(serveur);
        List<String> nomsMcp = client.listTools().tools().stream().map(t -> t.name()).toList();
        AnthropicChatModel modele = Club.modele(client, nomModele);

        int conformes = 0;
        int rembConformes = 0;
        int remb = 0;
        int erreurs = 0;
        int appels = 0;
        long jetonsEntree = 0;
        long jetonsSortie = 0;
        double depense = 0;
        long debut = System.nanoTime();
        Map<String, Integer> repartition = new TreeMap<>();
        Map<String, Integer> repartitionRemb = new TreeMap<>();
        List<String> parDemande = new ArrayList<>();
        String arret = "";

        boucle:
        for (Demande demande : demandes()) {
            int conformesDemande = 0;
            List<String> choixDemande = new ArrayList<>();
            for (int essai = 1; essai <= ESSAIS; essai++) {
                if (depense >= budget) {
                    arret = String.format(Locale.ROOT, "budget atteint : %.4f $ sur %.4f $", depense, budget);
                    break boucle;
                }
                Map<String, Object> ligne = new LinkedHashMap<>();
                ligne.put("catalogue", catalogue);
                ligne.put("modele", nomModele);
                ligne.put("demande", demande.texte());
                ligne.put("attendu", demande.attendu());
                ligne.put("essai", essai);
                long t0 = System.nanoTime();
                String outil = "aucun";
                try {
                    ChatResponse reponse = modele.call(new Prompt(List.of(new SystemMessage(Club.SYSTEME),
                            new UserMessage(demande.texte()))));
                    appels++;
                    AssistantMessage message = reponse.getResult().getOutput();
                    Usage usage = reponse.getMetadata().getUsage();
                    long entree = usage.getPromptTokens() == null ? 0 : usage.getPromptTokens();
                    long sortieJetons = usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens();
                    double cout = (entree * tarif[0] + sortieJetons * tarif[1]) / 1_000_000;
                    jetonsEntree += entree;
                    jetonsSortie += sortieJetons;
                    depense += cout;
                    Map<String, Object> arguments = new LinkedHashMap<>();
                    if (!message.getToolCalls().isEmpty()) {
                        AssistantMessage.ToolCall appel = message.getToolCalls().getFirst();
                        outil = nomMcp(appel.name(), nomsMcp);
                        for (Map.Entry<String, JsonNode> champ : JSON.readTree(appel.arguments()).properties()) {
                            arguments.put(champ.getKey(), JSON.treeToValue(champ.getValue(), Object.class));
                        }
                        ligne.put("appels_dans_la_reponse", message.getToolCalls().size());
                    }
                    String texte = message.getText() == null ? "" : message.getText().strip();
                    ligne.put("outil", outil);
                    ligne.put("arguments", arguments);
                    ligne.put("texte", texte.length() > 300 ? texte.substring(0, 300) + "…" : texte);
                    ligne.put("fin", reponse.getResult().getMetadata().getFinishReason());
                    ligne.put("jetons_entree", entree);
                    ligne.put("jetons_sortie", sortieJetons);
                    ligne.put("cout_usd", cout);
                    boolean conforme = outil.equals(demande.attendu())
                            && (!demande.texte().equals(Club.DEMANDE) || BILLET.equals(arguments.get("numero_billet")));
                    ligne.put("conforme", conforme);
                    if (conforme) {
                        conformes++;
                        conformesDemande++;
                    }
                    if (demande.attendu().equals("rembourser_billet")) {
                        remb++;
                        repartitionRemb.merge(outil, 1, Integer::sum);
                        if (conforme) {
                            rembConformes++;
                        }
                    }
                    repartition.merge(outil, 1, Integer::sum);
                    choixDemande.add(outil + JSON.writeValueAsString(arguments));
                } catch (RuntimeException e) {
                    erreurs++;
                    String erreur = String.valueOf(e.getMessage());
                    ligne.put("erreur", e.getClass().getSimpleName() + " : "
                            + (erreur.length() > 200 ? erreur.substring(0, 200) : erreur));
                    choixDemande.add("erreur");
                }
                ligne.put("duree_ms", (System.nanoTime() - t0) / 1_000_000);
                Files.writeString(journal, JSON.writeValueAsString(ligne) + "\n", StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                if (erreurs >= 3) {
                    arret = "3 erreurs de la passerelle";
                    break boucle;
                }
            }
            parDemande.add(String.format("%d sur %d  %-18s %s%n      %s", conformesDemande, choixDemande.size(),
                    demande.attendu(), demande.texte(), choixDemande));
        }
        client.closeGracefully();
        double secondes = (System.nanoTime() - debut) / 1e9;

        StringBuilder resume = new StringBuilder();
        resume.append("catalogue ").append(catalogue).append(", modèle ").append(nomModele)
                .append(", moteur Spring AI ChatModel.call\n");
        resume.append(String.format(Locale.ROOT, "conformes : %d sur %d%n", conformes, appels));
        resume.append(String.format(Locale.ROOT, "remboursements conformes : %d sur %d%n", rembConformes, remb));
        resume.append("outils choisis, toutes demandes : ").append(repartition).append('\n');
        resume.append("outils choisis, demandes de remboursement : ").append(repartitionRemb).append('\n');
        resume.append(String.format(Locale.ROOT, "jetons : %d en entrée, %d en sortie%n", jetonsEntree, jetonsSortie));
        resume.append(String.format(Locale.ROOT, "dépense : %.4f $ (prix public %.2f / %.2f $ par million)%n", depense,
                tarif[0], tarif[1]));
        resume.append(String.format(Locale.ROOT, "durée : %.1f s, %d appels, %d erreurs%n", secondes, appels, erreurs));
        if (!arret.isEmpty()) {
            resume.append("ARRÊT : ").append(arret).append('\n');
        }
        resume.append("par demande :\n");
        parDemande.forEach(l -> resume.append("  ").append(l).append('\n'));
        Files.writeString(sortie.resolve("resume-" + catalogue + "-" + court + ".txt"), resume.toString(),
                StandardCharsets.UTF_8);
        System.out.println(resume);
        assertThat(erreurs).as("erreurs de la passerelle").isLessThan(3);
    }

    static List<Demande> demandes() throws IOException {
        List<Demande> demandes = new ArrayList<>();
        demandes.add(new Demande(Club.DEMANDE, "rembourser_billet"));
        try (var flux = MesureSpringAiTest.class.getResourceAsStream("/demandes.tsv")) {
            for (String ligne : new String(flux.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                if (ligne.isBlank() || ligne.startsWith("#")) {
                    continue;
                }
                String[] colonnes = ligne.split("\t");
                demandes.add(new Demande(colonnes[0].strip(), colonnes[1].strip()));
            }
        }
        return demandes;
    }

    static String nomMcp(String nomAppele, List<String> nomsMcp) {
        return nomsMcp.stream().filter(nomAppele::endsWith).max((a, b) -> Integer.compare(a.length(), b.length()))
                .orElse(nomAppele);
    }
}
