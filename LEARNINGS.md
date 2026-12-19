# Learnings

Boîte de réception : une ligne par correction demandée sur le travail de l'agent de code.
Format : `AAAA-MM-JJ · ce qui a été corrigé · leçon concrète · règle possible`.

- 2026-12-19 · ressources de test posées dans `src/test/java/resources` au lieu de `src/test/resources` · Maven ne les copie pas, les tests de cassette ne trouvent rien · règle possible : vérifier `find */src -path '*java/resources*'` vide avant commit.
- 2026-12-19 · un test WireMock effaçait la cassette suivie (`resetMappings()` sur des fichiers de `src/`) · ne jamais servir une cassette depuis `src/` dans un test qui modifie les mappings · règle possible : copier la cassette dans `target/` (fait dans `RejeuWireMockTest` et `RejeuAgentTest`).
- 2026-12-19 · tests R10 rouges (`UnknownHostException emetteur.club.test`) · avec `issuer-uri` posé, Spring Boot 4 ignore `public-key-location` et va chercher la découverte OpenID · règle possible : émetteur de test servi par WireMock.
