# Diagrammes UML

Les diagrammes ci-dessous décrivent les classes et les appels présents dans le code. Les méthodes SQL internes non pertinentes pour la lecture du domaine sont résumées dans les DAO. Ils peuvent être visualisés dans VS Code avec l'aperçu Markdown Mermaid ou dans un outil compatible Mermaid.

## 1. Diagramme de classes — domaine, persistance et services

```mermaid
classDiagram
direction LR

class Personne {
  <<abstract>>
  #int id
  #String nom
  #String prenom
  #String email
  +getId() int
  +getNom() String
  +getPrenom() String
  +getEmail() String
  +getRole()* String
}
class Etudiant {
  -String matricule
  +Etudiant(id, nom, prenom, email, matricule)
  +getMatricule() String
  +getRole() String
}
class Bibliothecaire {
  -String matriculeProfessionnel
  +Bibliothecaire(id, nom, prenom, email, matriculeProfessionnel)
  +getMatriculeProfessionnel() String
  +getRole() String
}
class Document {
  <<abstract>>
  #int id
  #String titre
  #String auteur
  #int anneePublication
  +getId() int
  +getTitre() String
  +getAuteur() String
  +getAnneePublication() int
  +getType()* String
}
class Empruntable {
  <<interface>>
  +estDisponible() boolean
  +emprunter() void
  +retourner() void
}
class Livre {
  -String isbn
  -boolean disponible
  +getIsbn() String
  +getType() String
  +estDisponible() boolean
  +emprunter() void
  +retourner() void
}
class Emprunt {
  -int id
  -Etudiant etudiant
  -Livre livre
  -LocalDate dateEmprunt
  -LocalDate dateRetourPrevue
  -LocalDate dateRetourEffective
  +getId() int
  +getEtudiant() Etudiant
  +getLivre() Livre
  +getDateEmprunt() LocalDate
  +getDateRetourPrevue() LocalDate
  +getDateRetourEffective() LocalDate
  +enregistrerRetour(dateRetour) void
}

Personne <|-- Etudiant
Personne <|-- Bibliothecaire
Document <|-- Livre
Empruntable <|.. Livre
Etudiant "1" <-- "0..*" Emprunt : emprunteur
Livre "1" <-- "0..*" Emprunt : document prêté

class EtudiantDAO {
  +ajouter(etudiant) void
  +modifier(etudiant) void
  +supprimer(id) void
  +rechercherParId(id) Etudiant
  +rechercherParMatricule(matricule) Etudiant
  +listerTous() List~Etudiant~
}
class LivreDAO {
  +ajouter(livre) void
  +modifier(livre) void
  +supprimer(id) void
  +rechercherParId(id) Livre
  +rechercherParIsbn(isbn) Livre
  +listerTous() List~Livre~
  +marquerIndisponible(connection, id) boolean
  +marquerDisponible(connection, id) boolean
}
class EmpruntDAO {
  +ajouter(emprunt) int
  +rechercherParId(id) Emprunt
  +enregistrerRetour(id, date) void
  +listerTous() List~Emprunt~
  +listerEnCours() List~Emprunt~
  +listerRetournes() List~Emprunt~
  +rechercherParEtudiant(id) List~Emprunt~
  +rechercherParLivre(id) List~Emprunt~
}
class EtudiantService {
  +listerTous() List~Etudiant~
  +rechercherParId(id) Etudiant
  +ajouter(etudiant) void
  +modifier(etudiant) void
  +supprimer(id) void
}
class LivreService {
  +listerTous() List~Livre~
  +rechercherParId(id) Livre
  +rechercherParIsbn(isbn) Livre
  +ajouter(livre) void
  +modifier(livre) void
  +supprimer(id) void
}
class EmpruntService {
  +effectuerEmprunt(id, etudiant, livre) Emprunt
  +effectuerRetour(emprunt) void
  +getEmprunts() List~Emprunt~
  +enregistrerEmprunt(etudiantId, livreId) Emprunt
  +enregistrerRetour(empruntId) void
  +rechercherEmprunt(id) Emprunt
  +listerTousLesEmprunts() List~Emprunt~
  +listerEmpruntsEnCours() List~Emprunt~
  +consulterHistorique() List~Emprunt~
  +estEnRetard(emprunt) boolean
  +calculerJoursRetard(emprunt) long
  +listerEmpruntsEnRetard() List~Emprunt~
}

EtudiantService --> EtudiantDAO
LivreService --> LivreDAO
EmpruntService --> EtudiantDAO
EmpruntService --> LivreDAO
EmpruntService --> EmpruntDAO
EmpruntDAO --> EtudiantDAO : hydrate l'emprunteur
EmpruntDAO --> LivreDAO : hydrate le livre
Emprunt ..> LocalDate
```

**Cardinalités :** un emprunt référence exactement un étudiant et un livre. Un étudiant et un livre peuvent apparaître dans plusieurs emprunts au fil du temps. L'index partiel SQL limite à un seul emprunt actif par livre.

## 2. Diagramme de classes — interface et utilitaires

```mermaid
classDiagram
direction TB

class App {
  +main(args) void
}
class MainFrame {
  +MainFrame()
}
class DashboardPanel
class EtudiantsPanel
class LivresPanel
class EmpruntsPanel
class RetoursPanel
class HistoriquePanel
class Theme
class DatabaseConnection {
  +getConnection() Connection
}
class DatabaseInitializer {
  +initialize() void
}

App ..> DatabaseInitializer : initialise
App ..> MainFrame : ouvre sur EDT
MainFrame *-- DashboardPanel
MainFrame *-- EtudiantsPanel
MainFrame *-- LivresPanel
MainFrame *-- EmpruntsPanel
MainFrame *-- RetoursPanel
MainFrame *-- HistoriquePanel
DashboardPanel ..> EtudiantService
DashboardPanel ..> LivreService
DashboardPanel ..> EmpruntService
EtudiantsPanel ..> EtudiantService
LivresPanel ..> LivreService
EmpruntsPanel ..> EtudiantService
EmpruntsPanel ..> LivreService
EmpruntsPanel ..> EmpruntService
RetoursPanel ..> EmpruntService
HistoriquePanel ..> EmpruntService
DashboardPanel ..> Theme
EtudiantsPanel ..> Theme
LivresPanel ..> Theme
EmpruntsPanel ..> Theme
RetoursPanel ..> Theme
HistoriquePanel ..> Theme
EtudiantDAO ..> DatabaseConnection
LivreDAO ..> DatabaseConnection
EmpruntDAO ..> DatabaseConnection
DatabaseInitializer ..> DatabaseConnection
```

Les panneaux sont des classes package-private du package `view`; `MainFrame` est la fenêtre publique. La navigation est affichée dans un `CardLayout`.

## 3. Diagramme de cas d'utilisation

```mermaid
flowchart LR
  B[/"Bibliothécaire"/]
  subgraph APP[Application de gestion de bibliothèque]
    UC1([Consulter le tableau de bord])
    UC2([Gérer les étudiants])
    UC3([Rechercher un étudiant])
    UC4([Gérer les livres])
    UC5([Rechercher titre ou ISBN])
    UC6([Enregistrer un emprunt])
    UC7([Consulter les prêts en cours])
    UC8([Rechercher un emprunt])
    UC9([Enregistrer un retour])
    UC10([Consulter l'historique])
    UC11([Consulter les retards et jours dus])
  end
  B --> UC1
  B --> UC2
  B --> UC3
  B --> UC4
  B --> UC5
  B --> UC6
  B --> UC7
  B --> UC8
  B --> UC9
  B --> UC10
  B --> UC11
```

Les acteurs utilisent des comptes authentifiés. L'administrateur supervise l'application et gère les comptes ; le bibliothécaire gère les opérations quotidiennes, sans accès à la gestion des utilisateurs. Les étudiants/adhérents sont des données métier sans compte de connexion.

## 4. Séquence — enregistrement d'un emprunt

```mermaid
sequenceDiagram
  actor Bibliothécaire
  participant UI as EmpruntsPanel
  participant S as EmpruntService
  participant DB as DatabaseConnection / SQLite
  participant E as EtudiantDAO
  participant L as LivreDAO
  participant P as EmpruntDAO
  Bibliothécaire->>UI: choisir étudiant et livre disponible
  UI->>S: enregistrerEmprunt(etudiantId, livreId)
  S->>DB: ouvrir connexion, autoCommit=false
  S->>E: rechercherParId(connection, etudiantId)
  E-->>S: étudiant ou null
  S->>L: rechercherParId(connection, livreId)
  L-->>S: livre avec disponibilité ou null
  alt étudiant ou livre absent / livre indisponible
    S->>DB: rollback()
    S-->>UI: exception métier
  else prêt possible
    S->>L: UPDATE disponible=0 WHERE id=? AND disponible=1
    L-->>S: une ligne modifiée
    S->>P: INSERT emprunt et échéance à J+14
    P-->>S: identifiant généré
    Note over DB,P: Les clés étrangères et l'index unique partiel protègent l'intégrité
    S->>DB: commit()
    S-->>UI: emprunt créé
    UI-->>Bibliothécaire: confirmation et date prévue
  end
```

## 5. Séquence — enregistrement d'un retour

```mermaid
sequenceDiagram
  actor Bibliothécaire
  participant UI as RetoursPanel
  participant S as EmpruntService
  participant DB as DatabaseConnection / SQLite
  participant P as EmpruntDAO
  participant L as LivreDAO
  Bibliothécaire->>UI: saisir l'identifiant du prêt
  UI->>S: rechercherEmprunt(id)
  S->>P: rechercherParId(id)
  P-->>S: emprunt avec état et dates
  S-->>UI: emprunt avec état et dates
  Bibliothécaire->>UI: confirmer le retour
  UI->>S: enregistrerRetour(id)
  S->>DB: ouvrir connexion, autoCommit=false
  S->>P: vérifier l'emprunt non retourné
  P-->>S: emprunt actif
  S->>P: UPDATE date_retour_effective WHERE retour IS NULL
  P-->>S: une ligne modifiée
  S->>L: UPDATE disponible=1 WHERE disponible=0
  L-->>S: une ligne modifiée
  alt les deux mises à jour réussissent
    S->>DB: commit()
    S-->>UI: retour enregistré
  else erreur ou emprunt déjà retourné
    S->>DB: rollback()
    S-->>UI: exception métier ou SQL
  end
  UI-->>Bibliothécaire: confirmation / message d'erreur
```

## 6. Diagramme de déploiement

```mermaid
flowchart TB
  subgraph PC[Ordinateur de l'utilisateur]
    JVM[JVM Java 17]
    Swing[Application Swing\nModel / DAO / Service / View / Util]
    Driver[sqlite-jdbc 3.46.1.0]
    File[(database/bibliotheque.db\nFichier SQLite local)]
    JVM --> Swing
    Swing --> Driver
    Driver --> File
  end
```

Le déploiement est local : le code ne prévoit ni serveur d'application ni serveur de base de données réseau. Le fichier SQLite est ouvert selon un chemin relatif au répertoire courant, sauf remplacement par la propriété `bibliotheque.db.url`.

