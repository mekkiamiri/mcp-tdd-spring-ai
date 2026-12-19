package io.github.mekkiamiri.choixoutil.mcp;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

public final class ServeurTemoin implements AutoCloseable {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String VERSION_PAR_DEFAUT = "2025-06-18";
    static final String REFUS = "choix-outil : exécution refusée. Ce serveur témoin montre le catalogue au modèle "
            + "et n'exécute aucun outil.";

    private final JsonNode toolsList;
    private final HttpServer serveur;
    private final List<String> outilsAppeles = new CopyOnWriteArrayList<>();

    private ServeurTemoin(JsonNode toolsList) {
        this.toolsList = toolsList;
        try {
            this.serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        serveur.createContext("/mcp", this::traiter);
        serveur.start();
    }

    public static ServeurTemoin demarrer(JsonNode toolsList) {
        return new ServeurTemoin(toolsList);
    }

    public URI url() {
        return URI.create("http://127.0.0.1:" + serveur.getAddress().getPort() + "/mcp");
    }

    public int appelsOutil() {
        return outilsAppeles.size();
    }

    public List<String> outilsAppeles() {
        return List.copyOf(outilsAppeles);
    }

    @Override
    public void close() {
        serveur.stop(0);
    }

    private void traiter(HttpExchange echange) throws IOException {
        try (echange) {
            if (!"POST".equals(echange.getRequestMethod())) {
                echange.sendResponseHeaders(405, -1);
                return;
            }
            JsonNode requete = JSON.readTree(echange.getRequestBody().readAllBytes());
            if (!requete.has("id")) {
                echange.sendResponseHeaders(202, -1);
                return;
            }
            ObjectNode reponse = JSON.createObjectNode().put("jsonrpc", "2.0");
            reponse.set("id", requete.get("id"));
            repondre(requete, reponse);
            byte[] corps = JSON.writeValueAsBytes(reponse);
            echange.getResponseHeaders().set("Content-Type", "application/json");
            echange.sendResponseHeaders(200, corps.length);
            try (OutputStream sortie = echange.getResponseBody()) {
                sortie.write(corps);
            }
        }
    }

    private void repondre(JsonNode requete, ObjectNode reponse) {
        switch (requete.path("method").asString("")) {
            case "initialize" -> {
                ObjectNode resultat = reponse.putObject("result");
                resultat.put("protocolVersion",
                        requete.path("params").path("protocolVersion").asString(VERSION_PAR_DEFAUT));
                resultat.putObject("capabilities").putObject("tools").put("listChanged", false);
                resultat.putObject("serverInfo").put("name", "choix-outil-temoin").put("version", "0.1.0");
            }
            case "tools/list" -> reponse.set("result", toolsList);
            case "tools/call" -> {
                outilsAppeles.add(requete.path("params").path("name").asString(""));
                ObjectNode resultat = reponse.putObject("result");
                resultat.putArray("content").addObject().put("type", "text").put("text", REFUS);
                resultat.put("isError", true);
            }
            case "ping" -> reponse.putObject("result");
            default -> reponse.putObject("error").put("code", -32601).put("message", "méthode non servie par le témoin");
        }
    }
}
