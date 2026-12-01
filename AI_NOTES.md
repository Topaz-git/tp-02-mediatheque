# AI_NOTES

Nom :
Outil(s) d'IA utilisé(s) : Copilot / ChatGPT / autre :

Pour chaque ticket, notez les prompts importants, ce que vous avez gardé, ce que vous
avez rejeté ou modifié, et pourquoi. Quelques lignes suffisent : on cherche vos
décisions, pas un roman.

## MED-201 - La pénalité de Mme Lefèvre

**Étape 1 (tests à partir du code)**
- Prompt : Produit des tests JUnit 5 à partir uniquement de `CalculateurPenalites.java`.
- Résultat des tests : Les tests qui suivent les valeurs calculées par le code peuvent passer, notamment ceux construits autour du décompte `joursDeRetard + 1`.

**Étape 2 (tests à partir de la spécification)**
- Prompt : Produit des tests JUnit 5 à partir uniquement de la section « Pénalités de retard » de `PROJET.md` et des signatures publiques de `CalculateurPenalites`.
- Résultat des tests : La spécification conduit à tester les limites de tolérance et les montants exacts ; le cas des 3 jours de Mme Lefèvre doit être à `0.00 €`.

**Pourquoi les tests de l'étape 1 étaient verts :**
- Ils réutilisaient implicitement la javadoc/les règles présentes dans le code, plutôt que la spécification métier indépendante. Dans l'ancien code, `joursDeRetard` comptait le jour de retour avec `+ 1`, puis soustrayait la tolérance : cette convention produisait exactement les montants attendus par un test qui vérifiait seulement une pénalité positive. Elle masquait donc l'écart aux limites réelles.

Question pour le débrief :
- Quand on demande à une IA de tester un code, qu'est-ce qu'elle teste vraiment ?

Réponse débrief :
- Elle teste principalement le comportement qu'elle déduit du code, de ses noms, de ses commentaires et des exemples qu'elle reçoit. Si son prompt ne contient pas la spécification indépendante, elle peut reproduire les hypothèses et conventions déjà codées au lieu de vérifier les exigences métier. Elle a donc tendance à produire des tests qui confirment l'implémentation, pas nécessairement les attentes réelles.

## MED-202 - Mesurer la force des tests

| | Avant | Après |
|---|---|---|
| Couverture de lignes | 75 % | 75 % |
| Score de mutation | 74 % (43/58) | 76 % (44/58) |

**Mutants survivants**

| Classe, ligne | Mutant | Tué par quel test, ou pourquoi il ne peut pas l'être |
|---|---|---|
| EmpruntRepositoryEnMemoire, ligne 29 | `replaced boolean return with true` pour `emprunt.adherent().numero().equals(numeroAdherent)` | Tué par `le_nombre_d_emprunts_ne_compte_que_le_numero_de_l_adherent` : il enregistre un emprunt pour chaque adhérent et vérifie que chaque compteur reste à 1. |
| CalculateurPenalites, ligne 29 | `changed conditional boundary` : `<` remplace `<= 0` | Équivalent dans une grille tarifaire valide : à exactement zéro jour facturable, les deux variantes rendent le même `0.00` sans différence observable, sans valeur entière entre 0 et 0. `quatre_jours_de_retard_depasse_la_tolerance_d_un_seul_jour` teste la vraie limite voisine. |

**Test proposé par l'IA, modifié ou rejeté :**
- J'ai conservé le test de frontière à 4 jours avec un montant exact de `0.20 €`. Pour tuer le mutant du dépôt mémoire, j'ai modifié une proposition trop limitée à un seul adhérent : j'ai ajouté un deuxième adhérent, sans quoi remplacer le filtre par `true` pouvait continuer à donner le même résultat.

Question pour le débrief :
- 93 % de couverture de lignes sur les pénalités, et un bug qui facturait les adhérents à tort. Que mesurait vraiment la couverture ?

Réponse débrief :
- La couverture mesurait les lignes exécutées par les tests, pas leur capacité à détecter un mauvais résultat. Le test existant pouvait traverser les lignes concernées tout en restant trop faible, par exemple en vérifiant seulement qu'un montant est positif au lieu de vérifier `0.00 €` aux limites. Une ligne couvrée peut donc contenir une mauvaise logique que les assertions ne voient pas.

## MED-203 - Les réservations

**Cas listés sans IA**

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| R1 | Accepter la réservation d'un document emprunté | Nominal |
| R1 | Refuser la réservation d'un document disponible en rayon | Erreur |
| R2 | Refuser qu'un adhérent réserve une deuxième fois le même document alors qu'une réservation est en attente | Erreur |
| R3 | Accepter 3 réservations en attente pour un adhérent | Limite |
| R3 | Refuser une quatrième réservation en attente pour un adhérent | Erreur |
| R3 | Accepter 1 réservation en attente pour un enfant | Limite |
| R3 | Refuser une deuxième réservation en attente pour un enfant | Erreur |
| R4 | Accepter une réservation avec le statut EN_ATTENTE | Nominal |
| R5 | Lors du retour d'un document réservé, mettre disponible la plus ancienne réservation en attente | Nominal |
| R5 | Mettre disponible la première réservation en attente sans modifier les réservations suivantes | Limite |
| R6 | Calculer la date limite par retour + 3 jours | Nominal |
| R6 | Reporter au mardi une date limite tombant un dimanche | Limite |
| R6 | Reporter au mardi une date limite tombant un lundi | Limite |
| R7 | Rendre un document sans réservation en attente sans en changer le statut ni créer de disponibilité | Nominal |
| R8 | Une réservation disponible reste valide le jour de sa date limite | Limite |
| R8 | Une réservation disponible expire le lendemain de sa date limite | Nominal |
| R8 | Ne pas expirer une réservation disponible dont la date limite n'est pas dépassée | Limite |
| R9 | Lors de l'expiration, mettre disponible la réservation en attente suivante sur le même document | Nominal |
| R9 | Calculer la nouvelle date limite à partir du jour d'expiration + 3 jours | Nominal |
| R9 | Reporter au mardi la nouvelle date limite tombant un dimanche ou un lundi | Limite |
| R9 | Ne promouvoir aucune réservation si aucune réservation en attente ne reste sur le document | Limite |
| Exemple complet | Mme Dupont rend Les Misérables : M. Petit devient disponible, puis expire le 25/11 et Mme Leroy devient disponible | Nominal |

**Comparaison avec les tests générés par l'IA**
- Résultat au lancement : 18 tests ont été compilés ; avant implémentation, 17 levèrent `UnsupportedOperationException` sur les méthodes du squelette et 1 test échoua parce que le squelette ne renvoyait pas encore `ReservationRefuseeException`.
- Trouvés par l'IA, pas par moi : un test distinct pour chaque jour de fermeture R6, la validité incluse à la date limite R8, le remplacement de la réservation expirée R9, et l'exemple complet des Misérables.
- Trouvés par moi, pas par l'IA : les limites exactes des quotas de réservation (3 adultes, 1 enfant) et les tests du refus de réserve sur un document disponible.
- Règles supposées par l'IA, absentes de la spécification : l'IA a supposé que les réservations disponibles ne sont pas comptées comme « en cours » pour R2/R3. Cette hypothèse n'est pas utilisée dans les tests tant que Nadia ne l'a pas validée ; elle correspond à l'indice du TP selon lequel une réservation disponible n'est peut-être plus en cours.
- Résultat après implémentation : 21 tests JUnit de réservation passent. Les tests couvrent R1 à R9 et l'exemple complet.
- PIT réservation : couverture de lignes 100 % (64/64) et score de mutation 100 % (34/34).
- Tests ajoutés pour tuer les mutants des filtres : distinction entre réservation DISPONIBLE et EN_ATTENTE, filtrage par adhérent dans le dépôt, et absence de promotion lorsqu'il n'y a plus de réservation en attente.

**Décisions validées par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| Une réservation DISPONIBLE compte-t-elle encore comme une réservation en cours pour R2/R3 ? | Décision non encore validée par Nadia. Hypothèse temporaire retenue pour les tests : seules les réservations EN_ATTENTE comptent comme « en cours ». |

Question pour le débrief :
- Combien de règles l'IA a-t-elle inventées sans le signaler ?

Réponse débrief :
- Une hypothèse importante a été ajoutée sans venir directement de la spécification : une réservation DISPONIBLE ne compterait pas comme réservation en cours pour R2/R3. Elle a été signalée dans nos notes et n'a pas été présentée comme une règle validée. Cette hypothèse doit être confirmée par Nadia ; les R1 à R9 elles-mêmes n'ont pas été inventées.

## MED-204 - Quality gate de mutation

- Score mesuré : 96 % global (82/85 mutants tués lors du relevé complet).
- Seuil choisi, et pourquoi : 90 %. Il est inférieur à 100 % pour tolérer les mutants équivalents ou impossibles à tuer, mais assez supérieur au niveau faible pour refuser une affaiblissement sensible des tests.
- Score de la Pull Request de preuve : 82 % (70/85 mutants tués) après suppression locale des `assertEquals` de `ServiceReservationTest`; PIT échoue alors sous le seuil 90. Il reste à effectuer cette preuve sur une vraie branche/Pull Request pour obtenir la preuve CI demandée.

Question pour le débrief :
- Pourquoi ne pas exiger 100 % ?

Réponse débrief :
- Exiger 100 % peut faire échouer la CI pour des mutants équivalents : une modification peut être détectée par PIT sans modifier réellement le comportement observable du programme. PIT peut aussi générer des mutations impossibles ou trop faibles par rapport à une spécification valide. Un seuil juste inférieur à 100 %, comme 90 %, conserve une exigence élevée tout en laissant une marge pour expliquer les mutants restant non tuables.

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué :
- Avec instructions, Copilot a trouvé / manqué :
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ?
- Une approbation de Copilot doit-elle compter pour merger ? Ma position :
