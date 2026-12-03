# Documentation — Gestion de la bibliothèque universitaire

Projet de Licence 2 TDSI, UCAD. Cette documentation décrit l'application telle qu'elle est implémentée dans le dépôt.

## Livrables

- [Documentation technique](documentation-technique.md) : architecture, base, règles métier et tests.
- [Diagrammes UML](diagrammes-uml.md) : classes, cas d'utilisation, séquences et déploiement.
- [Guide d'utilisation](guide-utilisateur.md) : environnement, installation, lancement et écrans.
- [Rapport universitaire](rapport-universitaire.md) : document structuré pour le rapport écrit.
- [Préparation de la soutenance](soutenance.md) : plan, notions à expliquer, questions et démonstration.

## Résumé du projet

Application desktop Java 17 en Swing, organisée en Model / DAO / Service / View / Util. SQLite est accédée par JDBC. Les emprunts sont prévus pour 14 jours ; emprunt et retour sont traités dans des transactions. La suite vérifiée pendant la phase 5 contient 25 tests JUnit.
