package sn.ucad.bibliotheque.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.model.Utilisateur;
import sn.ucad.bibliotheque.util.DatabaseConnection;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseTestExtension.class)
class AuthServiceTest {
    private static final String ADMIN_PASSWORD = "Admin-Password-2026!";
    private static final String STAFF_PASSWORD = "Staff-Password-2026!";
    private final AuthService authService = new AuthService();

    @Test
    void administrateurPeutCreerBibliothecaireEtAdministrateur() throws Exception {
        authService.creerUtilisateur("nouveau-bibliothecaire", "nouveau-bibliothecaire@test.sn",
            STAFF_PASSWORD.toCharArray(), SessionContext.BIBLIOTHECAIRE);
        authService.creerUtilisateur("nouvel-admin", "nouvel-admin@test.sn",
            ADMIN_PASSWORD.toCharArray(), SessionContext.ADMIN);

        assertTrue(authService.listerUtilisateurs().stream()
            .anyMatch(user -> user.identifiant().equals("nouveau-bibliothecaire")
                && user.role().equals(SessionContext.BIBLIOTHECAIRE)));
        assertTrue(authService.listerUtilisateurs().stream()
            .anyMatch(user -> user.identifiant().equals("nouvel-admin")
                && user.role().equals(SessionContext.ADMIN)));
        String hash;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT mot_de_passe FROM utilisateurs WHERE identifiant = ?")) {
            statement.setString(1, "nouveau-bibliothecaire");
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                hash = result.getString(1);
            }
        }
        assertNotEquals(STAFF_PASSWORD, hash);
        assertFalse(new String(Base64.getDecoder().decode(hash)).contains(STAFF_PASSWORD));
        assertThrows(IllegalArgumentException.class,
            () -> authService.creerUtilisateur("ancien-role", "ancien-role@test.sn", STAFF_PASSWORD.toCharArray(), "ADHERENT"));
    }

    @Test
    void bibliothecaireNePeutPasCreerDeCompteNiModifierLesRoles() {
        authService.creerUtilisateur("bibliothecaire", "bibliothecaire@test.sn",
            STAFF_PASSWORD.toCharArray(), SessionContext.BIBLIOTHECAIRE);
        Utilisateur utilisateur = authService.listerUtilisateurs().stream()
            .filter(user -> user.identifiant().equals("bibliothecaire"))
            .findFirst().orElseThrow();
        assertEquals(SessionContext.BIBLIOTHECAIRE,
            authService.connecter("bibliothecaire", STAFF_PASSWORD.toCharArray()));

        assertThrows(SecurityException.class,
            () -> authService.creerUtilisateur("intrus", "intrus@test.sn", STAFF_PASSWORD.toCharArray(),
                SessionContext.BIBLIOTHECAIRE));
        assertThrows(SecurityException.class,
            () -> authService.modifierUtilisateur(utilisateur.id(), "bibliothecaire",
                SessionContext.ADMIN, null, true, true));
        assertThrows(SecurityException.class, authService::listerUtilisateurs);
    }

    @Test
    void bibliothecairePeutGererLesOperationsQuotidiennes() throws Exception {
        EtudiantService etudiants = new EtudiantService();
        LivreService livres = new LivreService();
        EmpruntService emprunts = new EmpruntService();
        Etudiant etudiant = new Etudiant(0, "Diallo", "Awa", null, "ETU-BIBLIO");
        Livre livre = new Livre(0, "Java", "Auteur", 2024, "ISBN-BIBLIO");
        etudiants.ajouter(etudiant);
        livres.ajouter(livre);
        Etudiant savedStudent = etudiants.listerTous().get(0);
        Livre savedBook = livres.listerTous().get(0);

        authService.creerUtilisateur("bibliothecaire", "bibliothecaire@test.sn",
            STAFF_PASSWORD.toCharArray(), SessionContext.BIBLIOTHECAIRE);
        authService.connecter("bibliothecaire", STAFF_PASSWORD.toCharArray());

        var emprunt = emprunts.enregistrerEmprunt(savedStudent.getId(), savedBook.getId());
        emprunts.enregistrerRetour(emprunt.getId());
        assertEquals(1, emprunts.consulterHistorique().size());
        assertThrows(SecurityException.class, () -> etudiants.modifier(savedStudent));
        assertThrows(SecurityException.class, () -> livres.supprimer(savedBook.getId()));
    }

    @Test
    void operationsProtegeesRefusentUneSessionNonAuthentifiee() throws Exception {
        authService.deconnecter();

        assertThrows(SecurityException.class, () -> new LivreService().listerTous());
        assertThrows(SecurityException.class, () -> new EtudiantService().listerTous());
        assertThrows(SecurityException.class, () -> new EmpruntService().listerTousLesEmprunts());
        assertThrows(SecurityException.class, authService::listerUtilisateurs);
    }

    @Test
    void compteDesactiveNePeutPasSeConnecter() {
        authService.creerUtilisateur("compte-desactive", "compte-desactive@test.sn",
            STAFF_PASSWORD.toCharArray(), SessionContext.BIBLIOTHECAIRE);
        Utilisateur utilisateur = authService.listerUtilisateurs().stream()
            .filter(user -> user.identifiant().equals("compte-desactive"))
            .findFirst().orElseThrow();

        authService.modifierUtilisateur(utilisateur.id(), utilisateur.identifiant(),
            utilisateur.role(), null, false, false);

        assertNull(authService.connecter("compte-desactive", STAFF_PASSWORD.toCharArray()));
        assertNull(SessionContext.role());
    }

    @Test
    void ancienAdministrateurConserveLaConnexionAvecLeHachageHistorique() throws Exception {
        String password = "Legacy-Admin-2026!";
        insererCompte("admin-existant", password, SessionContext.ADMIN, true);

        assertEquals(SessionContext.ADMIN,
            authService.connecter("admin-existant", password.toCharArray()));
    }

    @Test
    void initialiseLePremierAdministrateurFortSansEffacerLesComptesExistants() throws Exception {
        authService.creerUtilisateur("bibliothecaire-existant", "bibliothecaire-existant@test.sn",
            STAFF_PASSWORD.toCharArray(), SessionContext.BIBLIOTHECAIRE);
        authService.deconnecter();

        assertThrows(IllegalArgumentException.class,
            () -> authService.initialiserPremierAdministrateur("admin", "admin@test.sn", "password".toCharArray()));
        authService.initialiserPremierAdministrateur("admin", "admin@test.sn", ADMIN_PASSWORD.toCharArray());
        authService.connecter("admin", ADMIN_PASSWORD.toCharArray());
        assertTrue(authService.administrateurExiste());
        assertTrue(authService.listerUtilisateurs().stream()
            .anyMatch(user -> user.identifiant().equals("bibliothecaire-existant")));
        assertThrows(IllegalStateException.class,
            () -> authService.initialiserPremierAdministrateur("second", "second@test.sn", ADMIN_PASSWORD.toCharArray()));
    }

    @Test
    void creationProvisoireGenereUnMotDePasseQueLAdminNeChoisitPas() {
        String provisoire = authService.creerUtilisateurProvisoire(
            "nouvelle-personne", "Nouvelle.Personne@Test.sn", SessionContext.BIBLIOTHECAIRE);

        assertTrue(provisoire.length() >= 10);
        assertTrue(provisoire.chars().anyMatch(Character::isUpperCase));
        assertTrue(provisoire.chars().anyMatch(Character::isLowerCase));
        assertTrue(provisoire.chars().anyMatch(Character::isDigit));
        assertTrue(provisoire.chars().anyMatch(c -> !Character.isLetterOrDigit(c)));
        assertEquals("nouvelle.personne@test.sn", authService.listerUtilisateurs().stream()
            .filter(user -> user.identifiant().equals("nouvelle-personne"))
            .findFirst().orElseThrow().email());

        // Première connexion : mot de passe provisoire à remplacer
        assertEquals(SessionContext.BIBLIOTHECAIRE,
            authService.connecter("nouvelle-personne", provisoire.toCharArray()));
        assertTrue(authService.doitChangerMotDePasse());
        assertThrows(IllegalArgumentException.class,
            () -> authService.changerMotDePasse(provisoire.toCharArray(), provisoire.toCharArray()));
        assertThrows(IllegalArgumentException.class,
            () -> authService.changerMotDePasse("Mauvais-Ancien-1!".toCharArray(),
                STAFF_PASSWORD.toCharArray()));
        authService.changerMotDePasse(provisoire.toCharArray(), STAFF_PASSWORD.toCharArray());
        assertFalse(authService.doitChangerMotDePasse());

        authService.deconnecter();
        assertNull(authService.connecter("nouvelle-personne", provisoire.toCharArray()));
        assertEquals(SessionContext.BIBLIOTHECAIRE,
            authService.connecter("nouvelle-personne", STAFF_PASSWORD.toCharArray()));
    }

    @Test
    void emailObligatoireValideEtUnique() {
        assertThrows(IllegalArgumentException.class,
            () -> authService.creerUtilisateurProvisoire("sans-email", "", SessionContext.ADMIN));
        assertThrows(IllegalArgumentException.class,
            () -> authService.creerUtilisateurProvisoire("email-faux", "pas-un-email",
                SessionContext.ADMIN));

        authService.creerUtilisateurProvisoire("premier", "meme@test.sn", SessionContext.ADMIN);
        assertThrows(IllegalStateException.class,
            () -> authService.creerUtilisateurProvisoire("second", "MEME@test.sn",
                SessionContext.ADMIN));
    }

    @Test
    void motDePasseOublieSignaleLaDemandeEtLAdminReinitialise() {
        authService.creerUtilisateur("oublieux", "oublieux@test.sn",
            STAFF_PASSWORD.toCharArray(), SessionContext.BIBLIOTHECAIRE);
        Utilisateur compte = authService.listerUtilisateurs().stream()
            .filter(user -> user.identifiant().equals("oublieux")).findFirst().orElseThrow();
        assertFalse(compte.demandeReinitialisation());

        // Mauvais e-mail, compte inconnu : aucune demande, aucune erreur (rien n'est révélé)
        authService.demanderReinitialisation("oublieux", "autre@test.sn");
        authService.demanderReinitialisation("inconnu", "oublieux@test.sn");
        authService.demanderReinitialisation("", "");
        assertFalse(authService.listerUtilisateurs().stream()
            .anyMatch(Utilisateur::demandeReinitialisation));

        authService.demanderReinitialisation("OUBLIEUX", "Oublieux@Test.sn");
        assertTrue(authService.listerUtilisateurs().stream()
            .filter(user -> user.identifiant().equals("oublieux"))
            .findFirst().orElseThrow().demandeReinitialisation());
        // Le mot de passe actuel reste valable tant que l'administrateur n'a rien fait
        assertEquals(SessionContext.BIBLIOTHECAIRE,
            authService.connecter("oublieux", STAFF_PASSWORD.toCharArray()));
        authService.deconnecter();
        TestSessions.connecterAdministrateur();

        String provisoire = authService.reinitialiserMotDePasse(compte.id());
        assertFalse(authService.listerUtilisateurs().stream()
            .anyMatch(Utilisateur::demandeReinitialisation));
        assertNull(authService.connecter("oublieux", STAFF_PASSWORD.toCharArray()));
        assertEquals(SessionContext.BIBLIOTHECAIRE,
            authService.connecter("oublieux", provisoire.toCharArray()));
        assertTrue(authService.doitChangerMotDePasse());
    }

    @Test
    void ancienCompteSansEmailDoitEnRenseignerUn() throws Exception {
        insererCompte("sans-email", STAFF_PASSWORD, SessionContext.BIBLIOTHECAIRE, true);
        assertEquals(SessionContext.BIBLIOTHECAIRE,
            authService.connecter("sans-email", STAFF_PASSWORD.toCharArray()));
        assertNull(authService.emailCourant());
        assertThrows(IllegalArgumentException.class, () -> authService.definirEmailCourant("faux"));
        authService.definirEmailCourant("Sans.Email@test.sn");
        assertEquals("sans.email@test.sn", authService.emailCourant());
    }

    private void insererCompte(String identifiant, String password, String role, boolean actif)
            throws Exception {
        byte[] salt = new byte[16];
        java.util.Arrays.fill(salt, (byte) 7);
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        byte[] hash;
        try {
            hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 """
                 INSERT INTO utilisateurs (identifiant, mot_de_passe, sel, role, actif, a_verifier)
                 VALUES (?, ?, ?, ?, ?, 0)
                 """)) {
            statement.setString(1, identifiant);
            statement.setString(2, Base64.getEncoder().encodeToString(hash));
            statement.setString(3, Base64.getEncoder().encodeToString(salt));
            statement.setString(4, role);
            statement.setInt(5, actif ? 1 : 0);
            statement.executeUpdate();
        }
    }
}
