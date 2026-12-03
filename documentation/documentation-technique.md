# Documentation technique

## 1. Présentation générale

Le projet **Gestion de la bibliothèque universitaire** est une application desktop destinée à la gestion d'un catalogue de livres, des étudiants inscrits et des prêts. L'interface est écrite en Java Swing. Les données sont conservées localement dans SQLite et manipulées par JDBC.

Le projet Maven porte les coordonnées `sn.ucad.bibliotheque:gestion-bibliotheque:1.0-SNAPSHOT` et cible Java 17.

## 2. Problématique et objectifs

Une bibliothèque doit savoir quels livres sont disponibles, à quel étudiant chaque livre a été prêté, quand le retour est attendu et si un prêt est en retard. Une tenue manuelle de ces informations peut entraîner des doublons ou des états incohérents.

L'application vise à centraliser ces opérations, protéger l'intégrité des données et fournir une interface utilisable par un bibliothécaire. Le prêt est enregistré avec une échéance calculée à 14 jours. Le retour clôt le prêt et libère le livre.

## 3. Fonctionnalités réalisées

- Tableau de bord : nombre d'étudiants, de livres, de prêts en cours et de retards ; derniers prêts et raccourcis.
- Étudiants : ajout, modification, suppression, recherche locale dans la liste et affichage tabulaire. La base impose l'unicité du matricule. Un étudiant référencé par des prêts historiques ne peut pas être supprimé grâce à la clé étrangère.
- Livres : ajout, modification, suppression, recherche dans le titre ou l'ISBN, affichage de la disponibilité. L'ISBN est unique lorsqu'il est renseigné. Une référence historique empêche la suppression.
- Emprunts : choix d'un étudiant et d'un livre disponible, création du prêt, date d'emprunt du jour et échéance à 14 jours.
- Retours : recherche d'un prêt par identifiant, affichage de son état et enregistrement du retour.
- Consultation : prêts en cours, prêts retournés (historique), recherche par étudiant ou par livre, retards et nombre de jours de retard.

Le projet ne comporte pas de connexion utilisateur, de gestion de rôles dans l'interface, de réservation, de prolongation, de pénalité financière ou d'export de rapports.

## 4. Architecture

Les responsabilités sont séparées par package :

| Package | Responsabilité | Principales classes |
|---|---|---|
| `model` | Objets métier et liens entre concepts | `Personne`, `Etudiant`, `Bibliothecaire`, `Document`, `Livre`, `Emprunt`, `Empruntable` |
| `dao` | Requêtes préparées, lecture et écriture SQLite | `EtudiantDAO`, `LivreDAO`, `EmpruntDAO` |
| `service` | Validation métier et orchestration des DAO | `EtudiantService`, `LivreService`, `EmpruntService` |
| `view` | Fenêtres, formulaires, tables et navigation Swing | `MainFrame`, `DashboardPanel`, `EtudiantsPanel`, `LivresPanel`, `EmpruntsPanel`, `RetoursPanel`, `HistoriquePanel`, `Theme` |
| `util` | Connexion et création des tables/index | `DatabaseConnection`, `DatabaseInitializer` |

`App` initialise la base, choisit l'apparence Swing système et ouvre `MainFrame`. `MainFrame` construit les panneaux et gère la navigation avec `CardLayout`. Les vues utilisent les services ; elles ne contiennent pas de SQL.

### Modèles et relations objet

- `Etudiant` et `Bibliothecaire` héritent de `Personne` et fournissent leur rôle.
- `Livre` hérite de `Document` et implémente `Empruntable`. Cette interface expose l'état de disponibilité et les opérations objet `emprunter()` / `retourner()`.
- `Emprunt` relie un étudiant à un livre et conserve les dates d'emprunt, de retour prévu et, si elle existe, de retour effectif.

Dans la base, un étudiant et un livre peuvent apparaître dans plusieurs lignes historiques de `emprunts`. L'index partiel `idx_un_emprunt_actif_par_livre` interdit toutefois deux prêts sans date de retour pour le même livre.

## 5. SQLite et JDBC

`DatabaseConnection.getConnection()` ouvre une connexion SQLite. Par défaut, l'URL est `jdbc:sqlite:database/bibliotheque.db`, relative au répertoire de lancement. La propriété système `bibliotheque.db.url` permet de remplacer l'URL, notamment pour les tests. Chaque connexion active `PRAGMA foreign_keys = ON`.

`DatabaseInitializer.initialize()` crée les tables si elles n'existent pas, puis l'index unique partiel des prêts actifs. Les requêtes des DAO utilisent `PreparedStatement`; les résultats sont convertis en objets métier et les ressources JDBC sont ouvertes avec try-with-resources.

### Schéma relationnel

| Table | Champs principaux | Contraintes |
|---|---|---|
| `etudiants` | `id`, `nom`, `prenom`, `email`, `matricule` | clé primaire auto-incrémentée ; nom, prénom et matricule non nuls ; matricule `UNIQUE` |
| `livres` | `id`, `titre`, `auteur`, `annee_publication`, `isbn`, `disponible` | clé primaire ; titre et auteur non nuls ; ISBN unique ; disponibilité limitée à `0` ou `1` |
| `emprunts` | `id`, `etudiant_id`, `livre_id`, `date_emprunt`, `date_retour_prevue`, `date_retour_effective` | clés étrangères vers étudiant et livre ; dates obligatoires sauf retour effectif |

Les clés étrangères ne définissent pas de suppression en cascade. SQLite refuse donc une suppression qui rendrait un emprunt historique orphelin.

## 6. Transactions et règles métier

Les opérations persistantes sont orchestrées par `EmpruntService`.

### Emprunt

1. Ouvrir une connexion et désactiver l'auto-commit.
2. Rechercher étudiant et livre sur cette connexion ; refuser les identifiants inconnus.
3. Vérifier la disponibilité en mémoire puis réserver par `UPDATE ... WHERE disponible = 1`.
4. Insérer la ligne d'emprunt avec les dates du jour et du jour + 14.
5. Valider par `commit()`.

Si une étape échoue, `rollback()` annule à la fois la réservation et l'insertion. La mise à jour conditionnelle et l'index SQLite participent à la protection contre un double prêt.

### Retour

1. Charger l'emprunt et vérifier qu'il existe et qu'il n'est pas déjà retourné.
2. Écrire la date de retour avec une mise à jour conditionnelle `date_retour_effective IS NULL`.
3. Remettre le livre à disponible avec une mise à jour conditionnelle.
4. Valider par `commit()`.

Un échec entraîne un rollback. Un deuxième retour est refusé.

### Retards

Un prêt est en retard si sa date de retour effective est nulle **et** si `LocalDate.now()` est strictement après la date de retour prévue. Le nombre de jours utilise `ChronoUnit.DAYS.between(datePrevue, aujourd'hui)`. Les prêts retournés et ceux dont l'échéance est aujourd'hui ne sont pas en retard ; leur nombre de jours de retard est zéro.

## 7. Tests JUnit 5

Les tests de persistance utilisent `DatabaseTestExtension`, qui crée une base SQLite temporaire par test, initialise son schéma, configure `bibliotheque.db.url`, puis supprime le dossier temporaire.

La suite comprend 25 tests : tests de création de schéma, opérations DAO, intégrité et contraintes, transactions et rollbacks d'emprunt/retour, recherches et historiques, calcul des retards, et construction des panneaux Swing. Les tests métier en mémoire de `EmpruntService` sont aussi conservés.

Commande depuis la racine Maven :

```powershell
mvn test
```

Résultat de la vérification de la phase 5 : compilation réussie, 25 tests réussis, aucun échec et aucune erreur.
