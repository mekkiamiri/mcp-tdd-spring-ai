# Décisions

Format : date · décision · pourquoi · conséquence.

- 2026-12-19 · Le fil du dépôt est le TDD, exigence par exigence (R1 à R13) · c'est la promesse du talk : chaque exigence a un test rouge, puis vert · un paquet de test par exigence dans `tests-serveur`.
- 2026-12-19 · Ordre de recherche : Spring (AI, Boot, Security), puis le SDK Java MCP, puis une bibliothèque open source · dire sur scène qui fournit quoi, avec la preuve · colonne « qui le fournit » du README.
- 2026-12-19 · Les tests qui appellent un modèle portent `@Tag("modele")` et sont exclus de `verify` · une PR ne doit ni coûter ni dépendre d'un modèle · `nuit.yml` les lance avec un secret.
- 2026-12-19 · `spring-ai-mcp` en portée `compile` dans `serveur-club` · en portée `test`, le jar ne démarrait pas (`NoClassDefFoundError`) alors que tous les tests passaient · `resultats/20261219/jar-demarrage.txt`.
- 2026-12-19 · R10 testé avec un émetteur WireMock qui sert la découverte OpenID et la clé publique · avec `public-key-location`, Spring Boot ignore la clé dès que `issuer-uri` est posé ; le test garde la configuration de production (`issuer-uri` + `audiences`) · `tests.r10.Jetons`.
- 2026-12-19 · Les rejeux WireMock lisent une copie de la cassette dans `target/`, l'enregistrement écrit dans `target/wiremock-enregistrement` · `resetMappings()` de WireMock efface les fichiers de la cassette quand elle est servie depuis `src/` · la cassette suivie ne bouge plus pendant les tests.
- 2026-12-19 · Agent repris de l'étude `agent-tdd` (LangGraph4j, `ScriptedChatModel` de l'incubateur `spring-ai-agent-test` 0.8.1) plutôt qu'un agent écrit pour l'occasion · c'est le code qui a tourné en TDD, avec ses deux pièges trouvés · `agent/`.
- 2026-12-19 · Conformité MCP par `npx @modelcontextprotocol/conformance@0.2.0` avec une liste d'échecs attendus · pas de `package.json` ni de lockfile à maintenir ; la CI rougit sur un échec nouveau · `conformite/attendus.yml`.
- 2026-12-19 · Sur le poste : JVM seulement, contrôle AOT par `-Dspring.aot.enabled=true` ; image native en CI · alléger le poste de développement · job `natif` de `pr.yml`.
- 2026-12-19 · Les chiffres du talk refaits avec le moteur Spring AI (`SyncMcpToolCallbackProvider` + `ChatModel.call`), contre le jar, et la cassette suivie réenregistrée avec le moteur Spring AI de `choix-outil` · le talk promet Spring AI, les chiffres venaient d'une CLI d'agent · `resultats/PROTOCOLE-SPRING.md`, `resultats/SPRING-AI-MESURES.md`.
