# Q8 : aucun client n'abandonne jamais

**Trouvé par** : Vutheary Lynn Thorng-Phoeung — **Corrigé par** : Vutheary Lynn Thorng-Phoeung — **Commit de la correction** : …

## Symptômes

En observant la simulation, la ligne "Abandon" n'augmente pas de valeur et reste toujours a 0. En augmentant la rapidite a x16 et en modifiant les valeurs dans flotte-uber (fleet.ubers), la valeur ne change toujours pas. Donc, on peut deduire qu'il y a un beug pour le code de la question 8.

### Étapes pour reproduire
1. Dans `src/main/resources/simulation.properties`, mettre temporairement :
   - `fleet.busCapacity = 2` (au lieu de 5) ;
   - `customers.patienceMinutes = 10` (au lieu de 60).
2. Lancer la simulation avec le scénario par défaut, puis passer en vitesse ×16.
3. Observation des Ubers, des clients et la file d'attente. On realise que les clients attendent encore malgre que le delai est passe. 
4. Remettre ensuite les valeurs originales (5 et 60).

## Résultat attendu / obtenu
- Attendu : les clients qui attendent plus de 10 minutes abandonnent, et le nombre d'abandons monte vite.
- Obtenu : La valeur de l'abandon reste encore a 0, donc les clients attendent encore pour un Uber.

## Recherche
- Aucun probleme avec `Customer.giveUp()` et `Metrics.recordGiveUp()`, il observe bien l'abandon.
- Un point d'arrêt dans la boucle `while (!queue.isEmpty() && ...)` de `Simulation.tick()` n'était jamais atteint :
  la file `queue` était toujours vide.
- En observant la simulation, on realise que les nouveaux clients n'étaient jamais ajoutés à la file, vu que la valeur reste 0.

## Cause
Dans `Simulation.tick()`, les lignes qui ajoutent les nouveaux clients dans la `PriorityQueue`
étaient placées avant la boucle qui crée les clients :

```java
int before = customers.size();
for (int i = before; i < customers.size(); i++) {   // before == size : la boucle ne s'exécute jamais
    queue.add(customers.get(i));
}
...
for (List<Ride> trip : spawner.nextTrips()) {       // les clients sont créés ici, après
    customers.add(new Customer(...));
}
```

Comme `before` vaut exactement `customers.size()`, aucun client n'entre dans la file. Personne n'atteint son delai, et `giveUp()` n'est jamais appelé.

## Correction
On a retiré ces lignes, puis ajouté a la zone Q8 une boucle qui met dans la file
les clients créés depuis le tick précédent. Un nouveau champ, `nextQueuedId`, retient le premier numéro de
client qui n'est pas encore dans la file :

```java
private int nextQueuedId; // Q8 : premier numéro de client pas encore mis dans la file
```

```java
for (int i = customers.size() - 1; i >= 0 && customers.get(i).id() >= nextQueuedId; i--) {
    queue.add(customers.get(i));
}
nextQueuedId = nextCustomerId;
```

Les nouveaux clients sont toujours à la fin de la liste, comme une file d'attente. La boucle part donc de la fin et s'arrête au premier ancien client, donc elle ne parcourt pas tous les clients.

Chaque nouveau client entre maintenant dans la file, un tick après sa création. Son échéance ne change pas, car elle est calculée avec `spawnTick()`.

## Test de non-régression
Dans les tests Engine, le nom du test est `CustomersWaitedTooLongAbandon` (fichier `src/test/java/com/transit/engine/CustoersWaitedTooLongAbandon.java`). On utilise les `Settings` de la simulation par defaut pour tester l'affichage des clients qui attendent le Uber et voir les delais d'attente ainsi que le nombre d'abandon.