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

## MED-202 - Mesurer la force des tests

| | Avant | Après |
|---|---|---|
| Couverture de lignes | | |
| Score de mutation | | |

**Mutants survivants**

| Classe, ligne | Mutant | Tué par quel test, ou pourquoi il ne peut pas l'être |
|---|---|---|
| | | |

**Test proposé par l'IA, modifié ou rejeté :**

## MED-203 - Les réservations

**Cas listés sans IA**

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| | | |

**Comparaison avec les tests générés par l'IA**
- Trouvés par l'IA, pas par moi :
- Trouvés par moi, pas par l'IA :
- Règles supposées par l'IA, absentes de la spécification :

**Décisions validées par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| | |

## MED-204 - Quality gate de mutation

- Score mesuré :
- Seuil choisi, et pourquoi :
- Score de la Pull Request de preuve :

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué :
- Avec instructions, Copilot a trouvé / manqué :
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ?
- Une approbation de Copilot doit-elle compter pour merger ? Ma position :
