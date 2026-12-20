# La stratégie FIFO des Uber n'est jamais utilisée

**Trouvé par** : Manuel Marcelo Baechle — **Corrigé par** : Manuel Marcelo Baechle — **Commit de la correction** : 11ed512b6bc69212d109c4be3946afa87a9ec54a

## Symptôme
Avec `fleet.uberDispatch = fifo`, les Uber servent quand même le client le plus proche et non le
plus ancien. Les chiffres de comparaison `nearest` / `fifo` de `docs/answers/Q6.md` ne mesurent donc
pas deux stratégies différentes.

## Étapes pour reproduire
1. Ajouter `fleet.uberDispatch = fifo` dans `src/main/resources/simulation.properties`.
2. Sur `TestMaps.street()`, placer un Uber au nœud 3, un client ancien (tick 0) au nœud 0 et un
   client plus récent (tick 50) au nœud 2, tous deux en attente d'un Uber.
3. Appeler `uber.update(60)` et regarder l'état des deux clients.

## Résultat attendu / obtenu
- Attendu : le client ancien (nœud 0) est réservé (`ASSIGNED`).
- Obtenu : c'est le client le plus proche (nœud 2) qui est réservé ; le client ancien reste `WAITING`.

## Recherche
Le Javadoc de `claimFifoRequest` annonce une stratégie FIFO, mais le résultat ne change pas. Recherche
de `claimRequest` dans tout le projet : la méthode est définie dans `Uber` et n'est appelée nulle part.
Seul `claimNearestRequest` est appelé, depuis `update`. En relisant le code de `UberRequests`, un second
problème est apparu : `pollFifo` retire dans un `ArrayDeque` partagé que plusieurs Uber vident en
parallèle (`ubers.parallelStream()` dans `Simulation.tick`).

## Cause
1. `Uber.update()` appelle directement `claimNearestRequest()` au lieu de `claimRequest()`, la méthode
   qui choisit la stratégie. Le code FIFO ne s'exécute jamais.
2. `UberRequests.fifoQueue` est un `ArrayDeque`, qui n'est pas thread-safe. Dès que la stratégie FIFO
   est réellement utilisée, deux Uber peuvent retirer le même client, et des clients peuvent se perdre.
   Mesuré avec 8 threads sur 200 000 éléments : entre 3 et 316 doublons selon l'exécution.

## Correction
1. `Uber.update()` appelle maintenant `claimRequest()`.
2. `fifoQueue` est un `ConcurrentLinkedDeque` : `pollFirst()` y est atomique, donc chaque client
   sort exactement une fois.
3. Un second constructeur de `Uber` reçoit la stratégie en paramètre. Le constructeur d'origine l'appelle
   avec la valeur lue dans `simulation.properties`, donc rien ne change pour le reste du projet, et un
   test peut choisir sa stratégie.

## Test de non-régression
`UberDispatchTest` (paquetage `agent`) :
- `fifoServesTheOldestWaitingCustomerEvenIfAnotherIsCloser` : reproduit le bug (rouge avant, vert après) ;
- `nearestStillServesTheClosestCustomer` : la stratégie `nearest` n'a pas changé ;
- `fifoQueueGivesEachCustomerToExactlyOneThread` : 8 threads vident la file, aucun client ne sort deux fois.

## Observation
- Les chiffres de `docs/answers/Q6.md` (84 contre 87 courses) ont été mesurés avec un code qui faisait toujours `nearest`. Une fois la correction faite, relancer la comparaison `nearest` contre `fifo` et mettre à jour ces chiffres.
- La stratégie vient de `simulation.properties`, et pas des fichiers de scénario. Pour comparer les deux, il faut donc modifier ce fichier (`fleet.uberDispatch = fifo`), pas créer un scénario. Ce n'est pas un bug corrigé ici.