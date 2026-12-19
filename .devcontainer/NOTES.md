# Notes sur le devcontainer

**C'est quoi** : l'environnement de dev du dépôt (GraalVM 25, Maven, Node 24) décrit dans un fichier, pour l'ouvrir à l'identique dans VS Code, IntelliJ ou Codespaces.

**Objectif** : `./mvnw verify` vert dès l'ouverture, sans rien installer sur le poste.

**Pourquoi** : le talk promet un dépôt à copier ; un participant sous Windows ou sans JDK 25 doit pouvoir le lancer.

**Comment** :

- Les clés du modèle ne sont jamais écrites : `remoteEnv` relit `ANTHROPIC_BASE_URL`, `ANTHROPIC_AUTH_TOKEN` et `ANTHROPIC_API_KEY` du poste. Sans elles, `./mvnw verify` passe quand même (tests `@Tag("model")` exclus).
- Node sert à la suite de conformité MCP (`conformance/run.sh`, par `npx`).
- **Testcontainers** : le dépôt n'en a pas besoin aujourd'hui. Le serveur MCP du club démarre dans la JVM des tests (`SpringApplicationBuilder`), WireMock aussi. Si vous ajoutez un serveur MCP tiers en image, ajoutez la feature `ghcr.io/devcontainers/features/docker-in-docker:2`.
- **Podman** au lieu de Docker : VS Code lit `"dev.containers.dockerPath": "podman"`. Démarrez la VM pour le besoin (`podman machine start`), 8 Go suffisent, et arrêtez-la après (`podman machine stop`). Pour Testcontainers avec Podman : `DOCKER_HOST=unix://$(podman machine inspect --format '{{.ConnectionInfo.PodmanSocket.Path}}')` et `TESTCONTAINERS_RYUK_DISABLED=true`.
- Image native : pas dans le devcontainer. Elle se construit en CI (`.github/workflows/pr.yml`, job `native`).

- **Transport MODERN** : rien à régler pour un client sur le poste par le port renvoyé (`Host` et `Origin` restent `localhost`). Derrière un nom de domaine (Codespaces), poser `MCP_HOSTS` et `MCP_ORIGINS` au lancement du serveur.

**Exemple concret** : ouvrir le dossier, attendre la fin de `postCreateCommand`, puis `./mvnw verify` : 4 modules, 180 tests, 1 min 04 sur le portable de développement (Spring Boot 4.2.1, code en anglais) (`resultats/20261219-english/verify.txt`), sans clé.

Chaque ligne de `devcontainer.json` est expliquée dans [`docs/devcontainer.md`](../docs/devcontainer.md).
