# Guide d'installation et d'utilisation

## 1. Environnement requis

- Java Development Kit (JDK) 17.
- Maven 3.x (ou extension Maven de Visual Studio Code).
- Visual Studio Code et l'extension **Extension Pack for Java** pour exécuter `App.java` depuis l'IDE.
- Aucun serveur SQLite à installer : SQLite est embarqué par le pilote JDBC Maven `org.xerial:sqlite-jdbc:3.46.1.0`.

## 2. Récupérer et compiler le projet

Ouvrir le dossier racine du projet, celui qui contient `pom.xml`, dans VS Code ou un terminal. Vérifier les outils :

```powershell
java -version
mvn -version
```

La version Java doit être 17 ou supérieure. Depuis la racine du projet, compiler et vérifier la suite :

```powershell
mvn test
```

La suite comprend 41 tests. Une connexion réseau peut être nécessaire lors du premier lancement de Maven pour télécharger les dépendances.

## 3. Initialisation et emplacement de la base

Au démarrage, `App` appelle `DatabaseInitializer.initialize()`. Cette méthode crée les tables manquantes et l'index des emprunts actifs sans effacer les lignes déjà enregistrées.

Par défaut, SQLite utilise le chemin relatif `database/bibliotheque.db`. Il faut donc lancer l'application depuis la racine du projet. La propriété JVM `bibliotheque.db.url` permet d'utiliser un autre fichier ; elle sert notamment aux bases temporaires des tests.

La base contient les tables `etudiants`, `livres`, `emprunts` et `utilisateurs`. Elle active les clés étrangères pour chaque connexion. Conserver une copie de sauvegarde du fichier avant toute manipulation manuelle.

## 4. Lancer l'application

### Depuis Visual Studio Code

1. Ouvrir `src/main/java/sn/ucad/bibliotheque/App.java`.
2. Utiliser **Run Java** au-dessus de `main`.
3. Si l'application ne trouve pas le fichier de base, vérifier que le répertoire de travail de l'exécution est bien la racine du projet.

Au premier lancement, si aucun administrateur actif n'existe, l'application demande de créer le premier compte `ADMIN`. Choisir un identifiant et un mot de passe d'au moins 6 caractères avec une majuscule, une minuscule, un chiffre et un caractère spécial. Cette initialisation ne crée qu'un administrateur et ne permet pas l'inscription publique. Les comptes déjà présents sont conservés.

Lors de la migration, les anciens comptes qui avaient le rôle `ADHERENT` sont désactivés et marqués « À vérifier » ; leur rôle de connexion reste vide jusqu'à validation. Après connexion en administrateur, sauvegarder les données, ouvrir **Utilisateurs**, vérifier l'identité et la fonction de chaque personne, choisir son nouveau rôle, cocher la confirmation et décider si le compte doit être actif. Ne réactivez que les comptes dont la fonction a été confirmée.

### Depuis PowerShell

Après avoir exécuté `mvn test`, lancer depuis la racine :

```powershell
.\mvnw.cmd -q dependency:build-classpath "-Dmdep.outputFile=target\classpath.txt"
$dependencies = Get-Content target\classpath.txt -Raw
java -cp "target\classes;$dependencies" sn.ucad.bibliotheque.App
```

## 5. Utiliser les écrans

Après connexion, un `ADMIN` accède à toutes les fonctions, y compris la gestion des utilisateurs. Un `BIBLIOTHECAIRE` accède au tableau de bord, aux étudiants, aux livres, aux emprunts, aux retours et à l'historique/retards. Les adhérents/étudiants n'ont pas de compte de connexion.

### Gestion des utilisateurs (administrateur)

Ouvrir **Utilisateurs** pour consulter, créer, modifier, activer et désactiver les comptes. Seul un `ADMIN` peut y accéder. Choisir l'identifiant, un mot de passe initial d'au moins 6 caractères comprenant une majuscule, une minuscule, un chiffre et un caractère spécial, puis le rôle `ADMIN` ou `BIBLIOTHECAIRE`. Les mots de passe sont stockés sous forme de hachage PBKDF2 avec un sel aléatoire ; ils ne sont pas affichés dans la liste. Une fiche « À vérifier » doit faire l'objet d'une vérification d'identité/fonction avant d'être affectée à un rôle et activée.

### Tableau de bord

Les cartes affichent le nombre d'étudiants, de livres, de prêts en cours et de retards. Le tableau présente les derniers prêts. **Actualiser** recharge les données ; les raccourcis ouvrent les écrans courants.

### Étudiants

Renseigner le nom, le prénom et le matricule ; l'e-mail est facultatif. **Enregistrer** ajoute la fiche. Pour modifier, sélectionner une ligne, corriger les champs et enregistrer. Le champ de recherche filtre sur le nom, le prénom et le matricule. Pour supprimer, sélectionner la ligne et confirmer. SQLite refusera une suppression si des prêts historiques référencent l'étudiant.

### Livres

Renseigner le titre, l'auteur, l'année de publication et éventuellement l'ISBN. Sélectionner une ligne pour la modifier ; le tableau affiche si le livre est disponible ou emprunté. La recherche filtre le titre et l'ISBN. Une suppression est bloquée si le livre est référencé dans des emprunts.

### Emprunts

Sélectionner un étudiant et un livre dans les listes. Seuls les livres disponibles apparaissent. Cliquer sur **Enregistrer l'emprunt** : la date du jour et une échéance à 14 jours sont créées automatiquement. Le prêt apparaît dans le tableau des prêts en cours. Un livre déjà emprunté est refusé.

### Retours

Saisir l'identifiant numérique de l'emprunt et cliquer sur **Rechercher**. L'écran affiche l'étudiant, le livre, les dates et l'état. Pour un prêt encore actif, cliquer sur **Enregistrer le retour**. Le livre redevient disponible. Le bouton est désactivé pour un prêt déjà retourné.

### Historique et retards

Les onglets séparent les prêts en cours, les prêts retournés et les prêts en retard. L'onglet des retards affiche le nombre de jours écoulés depuis l'échéance. Un prêt n'est en retard qu'à partir du lendemain de sa date prévue et seulement s'il n'a pas de date de retour effective. Utiliser **Actualiser les listes** après des changements.

## 6. Erreurs courantes

| Message ou situation | Cause probable | Action |
|---|---|---|
| Erreur de démarrage / base inaccessible | Répertoire courant incorrect ou fichier inaccessible | Lancer depuis la racine contenant `database/` et vérifier les droits sur ce dossier |
| Valeur déjà existante | Matricule ou ISBN déjà utilisé | Choisir une valeur unique |
| Livre indisponible | Un prêt actif existe déjà pour ce livre | Sélectionner un autre livre ou enregistrer le retour existant |
| Identifiant d'emprunt invalide | Champ vide ou valeur non numérique | Saisir l'ID affiché dans les tableaux |
| Suppression refusée | La ligne est référencée par l'historique des prêts | Conserver la fiche afin de préserver l'historique |
| Aucun livre dans le choix de prêt | Tous les livres sont empruntés, ou le catalogue est vide | Enregistrer un nouveau livre ou un retour |

Les opérations de prêt et de retour qui échouent sont annulées transactionnellement : l'état du prêt et la disponibilité du livre restent cohérents.
