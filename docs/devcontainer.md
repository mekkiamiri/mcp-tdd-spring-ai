# Le devcontainer du dépôt, ligne par ligne

**C'est quoi** : un devcontainer, c'est le poste de développement décrit dans un fichier JSON. L'éditeur (VS Code, IntelliJ, GitHub Codespaces) lit `.devcontainer/devcontainer.json`, construit un conteneur avec les bons outils, et ouvre le dépôt dedans.

**Objectif** : cloner, ouvrir, attendre la fin de l'installation, puis lancer `./mvnw verify` et le voir vert, sans rien installer sur sa machine.

**Pourquoi** : ce dépôt demande Java 25 (GraalVM), Maven et Node 24 (pour la suite de conformité MCP). Un participant au talk sous Windows, ou avec un autre JDK, n'a pas à toucher à son poste : le conteneur porte tout.

**Comment** : un fichier, [`.devcontainer/devcontainer.json`](../.devcontainer/devcontainer.json). Chaque clé est expliquée ci-dessous, dans l'ordre du fichier.

**Exemple concret** : dans VS Code, avec l'extension Dev Containers, « Reopen in Container » ; ou sur GitHub, bouton « Code », onglet « Codespaces ». Puis `./mvnw verify` : 4 modules, 180 tests verts sur le portable de développement le 19/12/2026 (`resultats/20261219-modern/verify.txt`).

> Ce conteneur n'a pas été lancé pendant la rédaction de cette page : le poste de rédaction ne le permettait pas. Le fichier a été relu contre le pom (Java 25), la CI (GraalVM Community 25, Node 24) et la configuration du serveur (transport MODERN). Le premier lancement réel reste à faire et à noter ici.

## Le fichier

```json
{
  "name": "mcp-tdd-spring-ai",
  "image": "mcr.microsoft.com/devcontainers/base:ubuntu-24.04",
  "features": {
    "ghcr.io/devcontainers/features/java:1": {
      "version": "25",
      "jdkDistro": "graalce",
      "installMaven": "true"
    },
    "ghcr.io/devcontainers/features/node:1": {
      "version": "24"
    }
  },
  "hostRequirements": {
    "cpus": 4,
    "memory": "8gb"
  },
  "remoteEnv": {
    "ANTHROPIC_BASE_URL": "${localEnv:ANTHROPIC_BASE_URL}",
    "ANTHROPIC_AUTH_TOKEN": "${localEnv:ANTHROPIC_AUTH_TOKEN}",
    "ANTHROPIC_API_KEY": "${localEnv:ANTHROPIC_API_KEY}"
  },
  "forwardPorts": [8080],
  "postCreateCommand": "./mvnw -B -q -DskipTests install",
  "customizations": {
    "vscode": {
      "extensions": ["vscjava.vscode-java-pack"]
    }
  }
}
```

## `"name": "mcp-tdd-spring-ai"`

- **C'est quoi** : le nom affiché du conteneur.
- **Objectif** : reconnaître le bon conteneur quand on en a plusieurs.
- **Pourquoi** : sans nom, l'éditeur affiche un identifiant généré, illisible.
- **Comment** : une chaîne libre ; elle ne change rien au contenu.
- **Exemple concret** : la barre d'état de VS Code affiche « Dev Container: mcp-tdd-spring-ai ».

## `"image": "mcr.microsoft.com/devcontainers/base:ubuntu-24.04"`

- **C'est quoi** : l'image de départ, un Ubuntu 24.04 minimal préparé pour les devcontainers (utilisateur non root `vscode`, git, curl, zsh).
- **Objectif** : partir d'un système connu, puis ajouter seulement ce dont le dépôt a besoin.
- **Pourquoi** : une image « base » plutôt qu'une image Java toute faite, pour choisir soi-même la distribution du JDK (ici GraalVM, comme en CI). Le tag `ubuntu-24.04` fige la version du système : la même image demain qu'aujourd'hui, au correctif de sécurité près.
- **Comment** : l'éditeur télécharge l'image, puis applique les `features` par-dessus.
- **Exemple concret** : `cat /etc/os-release` dans le terminal du conteneur affiche `Ubuntu 24.04`.

## `"features"`

- **C'est quoi** : des briques d'installation réutilisables, publiées comme des images OCI (`ghcr.io/devcontainers/features/...`). Chaque feature est un script d'installation avec des options.
- **Objectif** : installer Java et Node sans écrire de `Dockerfile`.
- **Pourquoi** : moins de code à maintenir ; la feature sait gérer les versions et les variables d'environnement (`JAVA_HOME`, `PATH`).
- **Comment** : la clé est l'adresse de la feature avec sa version majeure (`:1`), la valeur ses options.
- **Exemple concret** : passer de Node 24 à Node 26 tient en un caractère changé, sans toucher à une ligne de shell.

### `"ghcr.io/devcontainers/features/java:1"`

- **C'est quoi** : la feature officielle qui installe un JDK, par SDKMAN.
- **Objectif** : le même JDK que le pom (`<java.version>25</java.version>`) et que la CI (`actions/setup-java`, `distribution: graalvm-community`, `java-version: '25'`).
- **Pourquoi** : un test qui passe en CI et rougit dans le conteneur, parce que le JDK diffère, fait perdre une après-midi.
- **Comment** : trois options, ci-dessous.
- **Exemple concret** : `java -version` affiche une GraalVM Community 25.

#### `"version": "25"`

- **C'est quoi** : la version majeure du JDK.
- **Objectif** : compiler avec `release 25`, comme le pom.
- **Pourquoi** : le pom compile en `release 25` ; un JDK plus ancien refuse cette cible.
- **Comment** : SDKMAN prend la dernière 25.x de la distribution choisie.
- **Exemple concret** : avec `"21"`, `./mvnw verify` échouerait dès la compilation, sur la version cible 25.

#### `"jdkDistro": "graalce"`

- **C'est quoi** : la distribution du JDK : GraalVM Community Edition.
- **Objectif** : avoir `native-image` sous la main, comme en CI.
- **Pourquoi** : le serveur est prévu pour une image native (hints AOT, `reachability-metadata.json`) ; la construire demande GraalVM. Dans le conteneur, on reste sur la JVM : l'image native se construit en CI (job `natif` de `.github/workflows/pr.yml`), parce qu'elle demande beaucoup de mémoire.
- **Comment** : identifiant SDKMAN `graalce`.
- **Exemple concret** : `native-image --version` répond dans le conteneur ; on peut faire le contrôle AOT léger sur la JVM (`./mvnw -Pnative package`, puis le jar avec `-Dspring.aot.enabled=true`).

#### `"installMaven": "true"`

- **C'est quoi** : installe aussi Maven dans le conteneur.
- **Objectif** : pouvoir taper `mvn` comme `./mvnw`.
- **Pourquoi** : le dépôt a son wrapper (`./mvnw`), qui suffit ; Maven installé sert aux extensions de l'éditeur qui l'appellent directement.
- **Comment** : la feature installe un Maven récent et l'ajoute au `PATH`.
- **Exemple concret** : `mvn -v` et `./mvnw -v` répondent tous deux ; les commandes du README utilisent `./mvnw`, qui fige la version de Maven.

### `"ghcr.io/devcontainers/features/node:1"` et `"version": "24"`

- **C'est quoi** : la feature officielle qui installe Node.js, ici la version 24.
- **Objectif** : lancer la suite officielle de conformité MCP, distribuée sur npm.
- **Pourquoi** : `conformite/lancer.sh` appelle `npx @modelcontextprotocol/conformance@0.2.0` contre le jar du serveur, en spec 2026-07-28. La CI utilise Node 24 (`actions/setup-node`, `node-version: '24'`).
- **Comment** : la feature installe Node et npm, donc `npx`.
- **Exemple concret** : après `./mvnw -B -q -DskipTests install`, `conformite/lancer.sh` doit afficher le même total que le 19/12/2026 : 78 vérifications vertes, 29 rouges, toutes attendues dans `conformite/attendus.yml`.

## `"hostRequirements"`

- **C'est quoi** : le minimum de machine demandé à l'hôte : 4 processeurs, 8 Go de mémoire.
- **Objectif** : que Codespaces choisisse une machine assez grosse, et prévienne sinon.
- **Pourquoi** : `./mvnw verify` démarre plusieurs serveurs Spring Boot dans les tests, plus WireMock ; avec 2 processeurs, il passe, mais lentement.
- **Comment** : Codespaces lit la clé ; VS Code en local l'ignore (c'est votre machine).
- **Exemple concret** : sur Codespaces, la machine 2 cœurs n'est pas proposée ; la 4 cœurs, 16 Go, l'est.

## `"remoteEnv"`

- **C'est quoi** : des variables d'environnement posées dans le conteneur, recopiées depuis le poste (`${localEnv:NOM}`).
- **Objectif** : lancer les tests avec un vrai modèle (`-Dgroups=modele`) sans écrire de clé dans un fichier.
- **Pourquoi** : une clé dans `devcontainer.json` partirait dans git. Ici, le fichier ne contient que le nom de la variable ; sa valeur reste sur le poste.
- **Comment** : définissez `ANTHROPIC_API_KEY` (ou `ANTHROPIC_BASE_URL` et `ANTHROPIC_AUTH_TOKEN` pour une passerelle) dans votre shell **avant** d'ouvrir le conteneur ; sur Codespaces, dans les secrets du dépôt ou de votre compte. Sans elles, `./mvnw verify` passe quand même : les tests `@Tag("modele")` en sont exclus.
- **Exemple concret** : `export ANTHROPIC_API_KEY=...`, « Reopen in Container », puis `./mvnw test -pl tests-serveur,agent -Dexclus=aucun -Dgroups=modele -Dsurefire.failIfNoSpecifiedTests=false` : 7 tests verts avec Haiku le 19/12/2026, environ 0,005 $.

## `"forwardPorts": [8080]`

- **C'est quoi** : le port du conteneur rendu visible depuis le poste.
- **Objectif** : joindre le serveur MCP lancé dans le conteneur (`java -jar serveur-club/target/serveur-club-0.1.0-SNAPSHOT-exec.jar`, port 8080, chemin `/mcp`) depuis un client sur le poste, par exemple MCP Inspector.
- **Pourquoi** : sans renvoi de port, le serveur n'est joignable que de l'intérieur du conteneur.
- **Comment** : l'éditeur ouvre un tunnel du port 8080 du conteneur vers un port du poste.
- **Exemple concret, et piège du transport MODERN** : en local, VS Code renvoie vers `localhost:8080` ; les en-têtes `Host` et `Origin` restent `localhost`, et le bean `ProtectionDnsRebinding` les accepte. Sur Codespaces, l'adresse renvoyée ressemble à `https://<nom>-8080.app.github.dev` : si `Host` et `Origin` arrivent avec ce nom au lieu de `localhost`, le serveur répond **403** (non vérifié ici, faute d'avoir lancé un Codespace). C'est voulu (protection contre le DNS rebinding, test `tests.r4.ProtectionDnsRebindingTest`). Pour ce cas, lancez le serveur avec les deux variables réglables : `MCP_HOTES='<nom>-8080.app.github.dev'` et `MCP_ORIGINES='https://<nom>-8080.app.github.dev'`, en gardant les valeurs locales si besoin (listes séparées par des virgules).

## `"postCreateCommand": "./mvnw -B -q -DskipTests install"`

- **C'est quoi** : une commande lancée une fois, juste après la création du conteneur.
- **Objectif** : télécharger les dépendances Maven et installer les modules dans le dépôt Maven local du conteneur.
- **Pourquoi** : les commandes du README qui ciblent un module (`-pl tests-serveur`) ont besoin de `serveur-club` et `choix-outil` déjà installés ; et le premier `./mvnw verify` est plus rapide quand tout est déjà téléchargé.
- **Comment** : `-B` mode non interactif, `-q` silencieux, `-DskipTests` pour ne pas lancer les tests à la création.
- **Exemple concret** : la première ouverture prend quelques minutes (téléchargements) ; les suivantes non, le conteneur est réutilisé.

## `"customizations"` et `"vscode.extensions"`

- **C'est quoi** : des réglages propres à un éditeur ; ici, l'extension Java de VS Code (`vscjava.vscode-java-pack` : langage, débogueur, tests JUnit, Maven).
- **Objectif** : voir et lancer les tests JUnit dans l'éditeur, comme dans IntelliJ.
- **Pourquoi** : sans elle, VS Code ouvre les fichiers Java en texte brut.
- **Comment** : VS Code installe l'extension dans le conteneur à la création. IntelliJ ignore cette clé.
- **Exemple concret** : l'onglet « Testing » de VS Code liste `EnregistrementTest`, `AppelTest`, etc., avec un bouton pour chacun.

## Ce qui n'est pas dans le conteneur, et pourquoi

- **Image native** : pas de construction dans le conteneur ; elle se fait en CI (`.github/workflows/pr.yml`, job `natif`, test de fumée du binaire en requête MODERN).
- **Docker dans le conteneur** : le dépôt n'en a pas besoin. Le serveur MCP du club et WireMock démarrent dans la JVM des tests. Si vous ajoutez un serveur MCP tiers en image (Testcontainers), ajoutez la feature `ghcr.io/devcontainers/features/docker-in-docker:2`.
- **Podman** au lieu de Docker : VS Code lit `"dev.containers.dockerPath": "podman"` dans ses réglages. Démarrez la machine Podman pour le besoin (`podman machine start`), 8 Go suffisent, et arrêtez-la après (`podman machine stop`).

## Ce qui reste à vérifier

Au premier lancement réel du conteneur, noter ici : la durée de `postCreateCommand`, le résultat de `./mvnw verify` (attendu : 180 tests verts), celui de `conformite/lancer.sh` (attendu : 78 vertes, 29 rouges attendues) et une requête au serveur par le port renvoyé.
