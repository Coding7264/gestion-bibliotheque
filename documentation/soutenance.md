# Préparation de la soutenance

## 1. Proposition de plan (8 à 10 minutes)

1. **Contexte et besoin** — présenter le suivi des livres, étudiants et retours (1 min).
2. **Objectifs et périmètre** — expliquer ce que l'application permet et les limites connues (1 min).
3. **Architecture** — présenter Model / DAO / Service / View / Util et le schéma SQLite (2 min).
4. **Conception objet** — illustrer l'héritage, l'interface `Empruntable` et les associations (1 min).
5. **Règles métier importantes** — emprunt, retour, disponibilité, transactions et retards (2 min).
6. **Démonstration** — dérouler un scénario complet (2 min).
7. **Tests et conclusion** — annoncer la suite de 41 tests et les perspectives (1 min).

## 2. Expliquer l'architecture

Une réponse claire peut suivre le trajet d'une action : la vue collecte l'entrée, le service valide et applique la règle métier, le DAO exécute les requêtes préparées, puis SQLite conserve l'état. Le modèle porte les données et les relations. `DatabaseConnection` ouvre une connexion avec les clés étrangères actives ; `DatabaseInitializer` prépare le schéma.

Pour un prêt, `EmpruntsPanel` appelle `EmpruntService`. Le service vérifie les références, passe la connexion en transaction, réserve le livre et demande au DAO d'insérer l'emprunt. Le commit rend les deux changements durables ensemble. Une erreur déclenche un rollback.

## 3. Expliquer héritage et interface

- `Personne` regroupe l'identifiant et les informations communes ; `Etudiant` et `Bibliothecaire` en héritent et définissent `getRole()`.
- `Document` fournit les propriétés communes des documents ; `Livre` hérite de cette classe.
- `Empruntable` est une interface qui déclare `estDisponible()`, `emprunter()` et `retourner()`. `Livre` l'implémente. La classe exprime ainsi un contrat de disponibilité sans que l'interface impose une représentation interne.
- `Emprunt` associe un étudiant et un livre à trois dates : emprunt, retour prévu, retour effectif.

Dans le code, l'état persistant est piloté par le service et les DAO ; les méthodes de `Empruntable` décrivent les opérations d'objet du modèle.

## 4. Questions possibles et réponses

### Pourquoi avoir séparé le projet en plusieurs couches ?

Pour éviter de mélanger l'affichage, les règles métier et les accès aux données. Les vues ne contiennent pas de SQL et les DAO n'affichent pas de fenêtres.

### À quoi sert un DAO ?

Un DAO centralise les requêtes et transforme les lignes SQLite en objets Java. Par exemple, `EmpruntDAO` charge l'emprunt et ses références étudiant/livre.

### Pourquoi utiliser `PreparedStatement` ?

Les paramètres sont séparés du texte SQL. Cela limite les erreurs de construction des requêtes et évite de concaténer directement les valeurs utilisateur.

### Pourquoi une transaction pour un emprunt ?

Un emprunt modifie deux faits liés : la ligne de prêt et la disponibilité du livre. Le commit les valide ensemble ; si une étape échoue, le rollback annule les changements partiels.

### Comment empêchez-vous le prêt simultané du même livre ?

Le service ne réserve le livre qu'avec `UPDATE ... WHERE disponible = 1`. La base possède aussi un index unique partiel sur `livre_id` pour les emprunts dont la date de retour est nulle.

### Un étudiant peut-il avoir plusieurs livres en prêt ?

Oui. La contrainte porte sur le livre actif, pas sur l'étudiant. Elle interdit deux prêts simultanés du même livre.

### Comment définissez-vous un retard ?

Le prêt doit être non retourné et `LocalDate.now()` doit être strictement après la date prévue. La différence est calculée en jours avec `ChronoUnit.DAYS`.

### Pourquoi SQLite ?

Le projet est une application locale de portée universitaire. SQLite conserve les données dans un fichier, sans serveur séparé. Le pilote SQLite JDBC permet de l'utiliser depuis Java.

### Comment éviter que les tests modifient la vraie base ?

L'extension JUnit crée une base temporaire par test et remplace l'URL via `bibliotheque.db.url`. Elle nettoie ensuite le répertoire temporaire.

### Comment l'application gère-t-elle l'authentification ?

Les comptes sont conservés dans SQLite. Le mot de passe est vérifié avec PBKDF2 et un sel aléatoire. Au premier lancement sans administrateur actif, un écran d'initialisation demande de créer le premier compte avec un mot de passe fort. Les rôles de connexion sont `ADMIN` et `BIBLIOTHECAIRE` ; seuls les administrateurs gèrent les comptes. Les étudiants/adhérents ne disposent pas de comptes.

### Quelles améliorations envisageriez-vous ?

Ajouter la sauvegarde guidée, des validations de données plus complètes, des tests automatisés des interactions Swing et éventuellement une architecture adaptée à plusieurs postes.

## 5. Scénario de démonstration

Préparer une base de démonstration distincte et des données que l'on peut supprimer sans risque. Ne pas utiliser la base personnelle comme base d'essai.

1. Ouvrir l'application et présenter les quatre indicateurs du tableau de bord.
2. Ajouter un étudiant avec un matricule de démonstration.
3. Ajouter un livre avec un ISBN unique ; le livre apparaît comme disponible.
4. Enregistrer un emprunt pour cet étudiant et ce livre. Montrer la date du jour, l'échéance à 14 jours et le changement d'état.
5. Tenter de sélectionner à nouveau ce livre : il ne figure plus dans la liste des livres disponibles.
6. Rechercher l'identifiant du prêt dans l'écran des retours. Enregistrer le retour et montrer que le livre redevient disponible.
7. Montrer l'emprunt dans l'historique des retours et consulter la liste des prêts en cours.
8. Présenter l'écran des retards. Si la base de démonstration possède un prêt actif échu, montrer son nombre de jours ; sinon, préciser que la règle de calcul et l'exclusion des prêts retournés sont couvertes par les tests automatisés.

### Préparer facultativement une ligne en retard

Pour une démonstration visuelle garantie des retards, utiliser uniquement une base de démonstration dédiée. Créer d'abord un prêt actif depuis l'application, puis avec un outil SQLite modifier son échéance à une date antérieure :

```sql
UPDATE emprunts
SET date_retour_prevue = date('now', '-3 days')
WHERE id = <ID_DU_PRET_DEMO>
  AND date_retour_effective IS NULL;
```

Relancer ou actualiser l'application sur cette base. Le prêt reste actif et apparaît alors dans la liste des retards. Cette préparation manuelle sert seulement au scénario ; l'interface utilisateur ne propose pas de modifier une échéance.

## 6. Conseils de présentation

- Commencer par le besoin avant les détails de code.
- Montrer une règle importante avec son effet à l'écran et son contrôle dans SQLite.
- Distinguer les fonctionnalités réalisées des perspectives.
- Présenter le rollback comme une protection de cohérence, pas seulement comme un mot-clé JDBC.
- Terminer par les tests : 41 tests, sans échec lors de la vérification finale.
