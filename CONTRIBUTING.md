# Contribuer

**C'est quoi** : les règles pour proposer un changement à ce dépôt.

**Objectif** : que chaque PR garde `./mvnw verify` vert sans modèle, et que chaque exigence garde son test.

**Pourquoi** : le dépôt sert de support à une conférence ; un test qui ment casse la démonstration.

**Comment** :

1. Ouvrez le dépôt dans le devcontainer, ou installez GraalVM 25 et Node 24.
2. Écrivez le test rouge d'abord, dans le paquet de l'exigence (`tests-serveur/src/test/java/tests/rN`). Lancez-le, voyez-le rougir pour la bonne raison.
3. Écrivez le code qui le rend vert. Pas de commentaire ni de docstring : le nom du test porte l'intention.
4. `./mvnw verify` doit passer sans clé. Si vous touchez `choix-outil` : `./mvnw verify -Ppit -pl choix-outil` (seuil 80 %).
5. Un test qui appelle un vrai modèle porte `@Tag("modele")`. Donnez son coût mesuré dans la PR.
6. Une cassette enregistrée se relit avant commit : en-têtes de réponse réduits à `Content-Type`, aucun jeton, aucune dépense, aucun chemin personnel.
7. Si vous changez une description d'outil, `ApprobationToolsListTest` rougit : copiez `target/catalogue-recu.json` vers `catalogue-approuve.json` dans la même PR, et réenregistrez les cassettes la nuit.
8. Messages de commit : `type(portée): description`, en français.

**Exemple concret** : ajouter un outil `transferer_billet` = un test R1 (logique), un test R2 (listé), le catalogue approuvé mis à jour (R5), une ligne dans `demandes.tsv` (R7) et une cassette réenregistrée (R8).
