package exemple.club;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import exemple.club.domaine.Billetterie;
import exemple.club.domaine.CatalogueBilletterie;
import exemple.club.domaine.ChampOutil;
import exemple.club.domaine.DefinitionOutil;
import exemple.club.domaine.Reponse;
import exemple.club.domaine.ServiceOutils;
import exemple.club.domaine.StyleErreurs;
import exemple.club.domaine.VersionCatalogue;
import io.modelcontextprotocol.modern.McpSchema;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;

@Configuration(proxyBeanMethods = false)
class OutilsMcp {

    @Bean
    VersionCatalogue versionCatalogue(@Value("${catalogue.version:v1}") String version) {
        return VersionCatalogue.depuis(version);
    }

    @Bean
    StyleErreurs styleErreurs(@Value("${erreurs:explicites}") String style) {
        return StyleErreurs.depuis(style);
    }

    @Bean
    Billetterie billetterie(@Value("${billetterie.achetes:B-2026-0042}") List<String> achetes) {
        Billetterie billetterie = new Billetterie();
        achetes.forEach(billetterie::acheter);
        return billetterie;
    }

    @Bean
    CompteurAppels compteurAppels() {
        return new CompteurAppels();
    }

    @Bean
    List<McpSyncTool> outils(VersionCatalogue version, Billetterie billetterie, StyleErreurs style,
            CompteurAppels compteur) {
        ServiceOutils service = new ServiceOutils(version, billetterie, style);
        return CatalogueBilletterie.pour(version).stream()
                .map(definition -> McpSyncTool.of(outil(definition), (contexte, requete) -> {
                    compteur.compter();
                    Reponse reponse = service.appeler(requete.name(),
                            requete.arguments() == null ? Map.of() : requete.arguments());
                    return McpSyncResponse.result(McpSchema.CallToolResult.builder()
                            .addContent(McpSchema.TextContent.builder(reponse.texte()).build())
                            .isError(reponse.erreur()).build());
                }))
                .toList();
    }

    static McpSchema.Tool outil(DefinitionOutil definition) {
        Map<String, Object> proprietes = new LinkedHashMap<>();
        for (ChampOutil champ : definition.champs()) {
            Map<String, Object> propriete = new LinkedHashMap<>();
            propriete.put("type", champ.type());
            propriete.put("description", champ.description());
            proprietes.put(champ.nom(), propriete);
        }
        List<String> requis = definition.champs().stream().filter(ChampOutil::requis).map(ChampOutil::nom).toList();
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", proprietes);
        schema.put("required", requis);
        return McpSchema.Tool.builder(definition.nom(), schema).description(definition.description()).build();
    }
}
