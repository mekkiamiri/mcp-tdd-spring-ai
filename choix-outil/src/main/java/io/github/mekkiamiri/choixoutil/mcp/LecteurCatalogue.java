package io.github.mekkiamiri.choixoutil.mcp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import io.github.mekkiamiri.choixoutil.domaine.OutilDecrit;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

public final class LecteurCatalogue {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String SESSION = "Mcp-Session-Id";

    private final URI serveur;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public LecteurCatalogue(URI serveur) {
        this.serveur = serveur;
    }

    public JsonNode toolsList() {
        HttpResponse<String> initialisation = poster(Optional.empty(), """
                {"jsonrpc":"2.0","id":"initialisation","method":"initialize","params":{"protocolVersion":"2025-06-18",\
                "capabilities":{},"clientInfo":{"name":"choix-outil","version":"0.1.0"}}}""");
        lire(initialisation, "initialisation");
        Optional<String> session = initialisation.headers().firstValue(SESSION);
        poster(session, "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");
        return lire(poster(session, "{\"jsonrpc\":\"2.0\",\"id\":\"liste\",\"method\":\"tools/list\"}"), "liste")
                .path("result");
    }

    public List<OutilDecrit> outils() {
        List<OutilDecrit> outils = new ArrayList<>();
        for (JsonNode outil : toolsList().path("tools")) {
            outils.add(new OutilDecrit(outil.path("name").asString(), outil.path("description").asString(""),
                    JSON.writeValueAsString(trie(outil.path("inputSchema")))));
        }
        return outils;
    }

    static JsonNode message(String typeContenu, String corps, String id) {
        JsonNode message = typeContenu.startsWith("text/event-stream") ? depuisFlux(corps, id) : JSON.readTree(corps);
        if (message.has("error")) {
            throw new IllegalStateException("le serveur MCP refuse " + id + " : "
                    + message.path("error").path("message").asString());
        }
        return message;
    }

    private static JsonNode depuisFlux(String corps, String id) {
        for (String ligne : corps.split("\n")) {
            if (ligne.startsWith("data:")) {
                JsonNode message = JSON.readTree(ligne.substring("data:".length()).trim());
                if (id.equals(message.path("id").asString())) {
                    return message;
                }
            }
        }
        throw new IllegalStateException("aucune réponse à " + id + " dans le flux du serveur MCP");
    }

    private static JsonNode lire(HttpResponse<String> reponse, String id) {
        return message(reponse.headers().firstValue("Content-Type").orElse("application/json"), reponse.body(), id);
    }

    private HttpResponse<String> poster(Optional<String> session, String corps) {
        HttpRequest.Builder requete = HttpRequest.newBuilder(serveur).timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(corps));
        session.ifPresent(s -> requete.header(SESSION, s));
        try {
            return http.send(requete.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("serveur MCP injoignable : " + serveur, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("lecture du catalogue interrompue : " + serveur, e);
        }
    }

    private static JsonNode trie(JsonNode noeud) {
        if (noeud.isObject()) {
            TreeMap<String, JsonNode> champs = new TreeMap<>();
            for (Map.Entry<String, JsonNode> champ : noeud.properties()) {
                champs.put(champ.getKey(), trie(champ.getValue()));
            }
            ObjectNode trie = JSON.createObjectNode();
            champs.forEach(trie::set);
            return trie;
        }
        if (noeud.isArray()) {
            ArrayNode tableau = JSON.createArrayNode();
            noeud.forEach(element -> tableau.add(trie(element)));
            return tableau;
        }
        return noeud;
    }
}
