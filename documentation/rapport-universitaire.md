# Rapport de projet

## Page de garde

**Université Cheikh Anta Diop de Dakar (UCAD)**  
**Licence 2 — TDSI**  
**Projet : Gestion de la bibliothèque universitaire**

Étudiant(e) : *à compléter*  
Encadrant(e) : *à compléter*  
Année universitaire : *à compléter*

---

## Résumé

Ce projet consiste à réaliser une application desktop de gestion d'une bibliothèque universitaire. Elle permet de gérer les étudiants et les livres, d'enregistrer les emprunts et les retours, et de consulter les prêts en cours, l'historique et les retards. L'application est développée en Java 17 avec Swing. Les données sont stockées dans une base SQLite accédée par JDBC. L'architecture sépare les modèles, les DAO, les services, les vues et les utilitaires. Les transactions protègent la cohérence entre l'enregistrement d'un prêt et la disponibilité du livre. L'accès est contrôlé par les rôles `ADMIN` et `BIBLIOTHECAIRE`, et les mots de passe sont hachés. La suite vérifiée comporte 41 tests JUnit 5.

**Mots-clés :** Java, POO, Swing, JDBC, SQLite, DAO, transactions, bibliothèque.

## Introduction générale

Une bibliothèque universitaire met à disposition des ouvrages pour une communauté d'étudiants. Pour assurer le suivi, il faut connaître les documents disponibles, les personnes inscrites, les prêts actifs et les dates de retour. Sans un outil adapté, la recherche d'information et le contrôle des retours peuvent être difficiles.

Le projet **Gestion de la bibliothèque universitaire** répond à ce besoin par une application locale. Le présent rapport expose la problématique, les objectifs, les choix techniques, la conception, la réalisation, les tests et les limites actuelles.

## Chapitre 1 — Contexte et objectifs

### 1.1 Problématique

Comment fournir à un bibliothécaire un outil simple pour gérer un catalogue et des étudiants tout en empêchant qu'un même exemplaire soit attribué à deux prêts simultanés ? Comment garder un historique fiable lors du retour d'un livre ?

### 1.2 Objectif général

Réaliser une application desktop permettant de gérer les opérations courantes d'une bibliothèque universitaire dans une base relationnelle locale.

### 1.3 Objectifs spécifiques

- Enregistrer et mettre à jour les étudiants et les ouvrages.
- Garantir l'unicité des matricules et des ISBN renseignés.
- Enregistrer un prêt à un étudiant existant pour un livre disponible.
- Calculer automatiquement une échéance à 14 jours.
- Enregistrer le retour, remettre le livre à disposition et empêcher les retours répétés.
- Consulter les prêts actifs, les retours historiques et les retards.
- Vérifier les règles importantes par des tests automatisés.

## Chapitre 2 — Analyse et conception

### 2.1 Utilisateurs et besoins

L'administrateur gère l'ensemble de l'application et des comptes. Le bibliothécaire gère les étudiants, les livres, les emprunts, les retours et l'historique, sans accès à la gestion des utilisateurs. Les adhérents/étudiants sont des données métier et ne possèdent pas de compte de connexion. La création du premier administrateur est proposée au démarrage uniquement si aucun administrateur actif n'existe.

### 2.2 Architecture

Le code suit une organisation par responsabilités :

- **Model** : représente les personnes, livres et emprunts.
- **DAO** : traduit les opérations de lecture/écriture en requêtes JDBC préparées.
- **Service** : applique les validations et orchestre les opérations métier, particulièrement les transactions des emprunts et retours.
- **View** : présente les écrans Swing et transmet les actions aux services.
- **Util** : ouvre les connexions SQLite et crée les tables/index.

Cette séparation rend le projet plus facile à comprendre et à maintenir. Les vues ne portent pas de SQL. Les diagrammes UML détaillés figurent dans [diagrammes-uml.md](diagrammes-uml.md).

### 2.3 Modélisation objet

`Personne` est une classe abstraite commune à `Etudiant` et `Bibliothecaire`. `Document` est une classe abstraite dont `Livre` est une spécialisation. `Livre` implémente l'interface `Empruntable`, qui exprime les opérations de disponibilité. `Emprunt` relie un étudiant à un livre et conserve ses dates.

### 2.4 Modèle de données

La base SQLite comprend `etudiants`, `livres` et `emprunts`. Les deux clés étrangères d'`emprunts` référencent respectivement `etudiants.id` et `livres.id`. Les suppressions en cascade ne sont pas activées : une fiche possédant un historique ne peut pas être supprimée. Un index unique partiel empêche plus d'un prêt actif pour un livre. Le schéma est détaillé dans la documentation technique.

## Chapitre 3 — Outils et technologies

- **Java 17** : langage de programmation et programmation orientée objet.
- **Swing** : composants natifs pour les fenêtres, formulaires, tables et navigation.
- **JDBC** : API Java utilisée par les DAO pour échanger avec SQLite.
- **SQLite** : base relationnelle locale stockée dans `database/bibliotheque.db` par défaut.
- **Maven** : gestion du projet, des dépendances et du cycle de compilation/tests.
- **JUnit 5** : automatisation des vérifications.

Le pilote `sqlite-jdbc` est déclaré dans `pom.xml`. Les tests créent des fichiers de base temporaires, ce qui évite d'insérer des données de test dans la base de l'application.

## Chapitre 4 — Réalisation

### 4.1 Gestion des étudiants et des ouvrages

Les services `EtudiantService` et `LivreService` valident les champs requis et délèguent les opérations aux DAO. Les écrans permettent l'ajout, la modification, la recherche et la suppression avec confirmation. La contrainte unique de la base protège les matricules et ISBN. La disponibilité est conservée dans la table `livres`.

### 4.2 Emprunt

Le bibliothécaire sélectionne un étudiant et un livre disponible. `EmpruntService` ouvre une transaction JDBC, vérifie l'existence des deux références et réserve le livre par une mise à jour conditionnelle. Il insère ensuite le prêt avec la date du jour et l'échéance à 14 jours, puis valide la transaction. Toute erreur provoque un rollback.

### 4.3 Retour

Le bibliothécaire recherche le prêt par son identifiant. Si le prêt existe et n'a pas déjà été retourné, le service renseigne la date de retour effective, remet le livre à disponible et valide les deux modifications ensemble. En cas d'erreur, le rollback évite qu'un prêt soit marqué retourné sans libérer le livre, ou inversement.

### 4.4 Consultation et retards

Le DAO fournit les listes de prêts ainsi que les recherches par étudiant et par livre. Le service calcule les retards à partir de `LocalDate`. Le prêt doit être actif et la date du jour strictement postérieure à l'échéance. Le nombre de jours est calculé avec `ChronoUnit.DAYS`.

### 4.5 Interface graphique

`MainFrame` propose une barre de navigation. Le tableau de bord montre quatre indicateurs, un tableau des derniers prêts et des raccourcis. Les panneaux séparés gèrent les étudiants, livres, prêts, retours, historique et retards. Les messages d'erreur sont affichés à l'utilisateur ; les suppressions demandent une confirmation.

## Chapitre 5 — Vérification et tests

La vérification finale a été exécutée avec Maven : **41 tests exécutés, 0 échec, 0 erreur, 0 test ignoré**. Ils couvrent l'authentification et les rôles, la création du premier administrateur, la compatibilité des comptes existants, la migration contrôlée et la préservation des données, le hachage des mots de passe, ainsi que le schéma et l'intégrité SQLite, les opérations DAO, les règles de prêt et de retour, les commits/rollbacks, les recherches et retards, et la construction des panneaux Swing.

Pour exécuter les tests depuis la racine :

```powershell
mvn test
```

Les tests persistants s'appuient sur `DatabaseTestExtension`. Une base temporaire distincte est configurée pour chaque test, puis nettoyée en fin d'exécution.

## Chapitre 6 — Limites et perspectives

Le projet répond aux besoins de gestion décrits, mais plusieurs évolutions sont possibles : pagination pour un grand catalogue, validation plus complète des coordonnées, recherche SQL optimisée, export des états, politique de sauvegarde intégrée et tests d'interaction automatisés de l'interface.

Ces éléments sont des perspectives et ne sont pas présentés comme des fonctions déjà livrées.

## Conclusion générale

Le projet met en pratique les notions de programmation orientée objet, d'héritage, d'interface Java, de séparation en couches, d'accès JDBC et de transactions. L'interface Swing permet d'utiliser les principales fonctions de bibliothèque depuis un poste de travail. SQLite et les contraintes SQL protègent la cohérence des données, tandis que les transactions assurent le traitement atomique des prêts et retours. L'authentification et les contrôles de rôles protègent les opérations de gestion. Enfin, les 41 tests automatisés fournissent une vérification reproductible du comportement principal.

## Références internes au projet

- Code source : `src/main/java/sn/ucad/bibliotheque/`.
- Configuration Maven et dépendances : `pom.xml`.
- Guide d'installation et d'utilisation : [guide-utilisateur.md](guide-utilisateur.md).
- Diagrammes : [diagrammes-uml.md](diagrammes-uml.md).
