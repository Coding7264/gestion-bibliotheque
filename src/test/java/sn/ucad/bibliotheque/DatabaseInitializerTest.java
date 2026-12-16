
package sn.ucad.bibliotheque;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

import sn.ucad.bibliotheque.dao.LivreDAO;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.service.AuthService;
import sn.ucad.bibliotheque.service.SessionContext;
import sn.ucad.bibliotheque.util.DatabaseConnection;
import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Base64;

@ExtendWith(DatabaseTestExtension.class)
public class DatabaseInitializerTest {

    @Test
    public void testCreationDesTables() throws Exception {

        DatabaseInitializer.initialize();

        try (Connection connection =
                     DatabaseConnection.getConnection();
             Statement statement =
                     connection.createStatement()) {

            ResultSet result = statement.executeQuery(
                "SELECT name FROM sqlite_master WHERE type='table'"
            );

            boolean etudiants = false;
            boolean livres = false;
            boolean emprunts = false;
            boolean utilisateurs = false;

            while (result.next()) {
                String nom = result.getString("name");

                if (nom.equals("etudiants")) etudiants = true;
                if (nom.equals("livres")) livres = true;
                if (nom.equals("emprunts")) emprunts = true;
                if (nom.equals("utilisateurs")) utilisateurs = true;
            }

            assertTrue(etudiants);
            assertTrue(livres);
            assertTrue(emprunts);
            assertTrue(utilisateurs);
        }
    }

    @Test
    public void migrationLivreAjouteLesNouvellesColonnesSansPerdreLesDonnees() throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE livres");
            statement.execute("""
                CREATE TABLE livres (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    titre TEXT NOT NULL,
                    auteur TEXT NOT NULL,
                    annee_publication INTEGER,
                    isbn TEXT UNIQUE,
                    disponible INTEGER NOT NULL DEFAULT 1
                )
                """);
            statement.execute("""
                INSERT INTO livres (id, titre, auteur, annee_publication, isbn, disponible)
                VALUES (1, 'Livre existant', 'Auteur', 2020, 'ISBN-EXISTANT', 0)
                """);
            statement.execute("""
                INSERT INTO etudiants (id, nom, prenom, matricule)
                VALUES (1, 'Ndiaye', 'Fatou', 'ETU-MIGRATION')
                """);
            statement.execute("""
                INSERT INTO emprunts (
                    id, etudiant_id, livre_id, date_emprunt, date_retour_prevue
                ) VALUES (1, 1, 1, '2025-01-01', '2025-01-15')
                """);
            statement.execute("PRAGMA user_version = 0");
        }

        DatabaseInitializer.initialize();

        Livre migrated = new LivreDAO().rechercherParId(1);
        assertNotNull(migrated);
        assertEquals("Livre existant", migrated.getTitre());
        assertEquals("Autres", migrated.getCategorie());
        assertEquals(1, migrated.getQuantiteTotale());
        assertEquals(0, migrated.getQuantiteDisponible());
        assertFalse(migrated.estDisponible());
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM emprunts")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }

    @Test
    public void migrationRolesDesactiveLesAnciensAdherentsEtPreserveToutesLesDonnees()
            throws Exception {
            String adminPassword = "Legacy-Admin-2026!";
            String legacyPassword = "Legacy-Staff-2026!";
            String adminHash = hash(adminPassword, (byte) 3);
            String legacyHash = hash(legacyPassword, (byte) 8);
            try (Connection connection = DatabaseConnection.getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute("DROP TABLE utilisateurs");
                statement.execute("""
                    CREATE TABLE utilisateurs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        identifiant TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        mot_de_passe TEXT NOT NULL,
                        sel TEXT NOT NULL,
                        role TEXT NOT NULL CHECK (role IN ('ADMIN', 'ADHERENT'))
                    )
                    """);
                statement.execute("""
                    INSERT INTO etudiants (id, nom, prenom, matricule)
                    VALUES (42, 'Ndiaye', 'Fatou', 'ETU-ROLE-MIGRATION')
                    """);
                statement.execute("""
                    INSERT INTO livres (id, titre, auteur, annee_publication, isbn)
                    VALUES (42, 'Livre conservé', 'Auteur', 2024, 'ISBN-ROLE-MIGRATION')
                    """);
                statement.execute("""
                    INSERT INTO emprunts (
                        id, etudiant_id, livre_id, date_emprunt, date_retour_prevue
                    ) VALUES (42, 42, 42, '2026-01-01', '2026-01-15')
                    """);
                insererUtilisateur(connection, 10, "admin-existant", adminHash, "ADMIN");
                insererUtilisateur(connection, 20, "compte-a-verifier", legacyHash, "ADHERENT");
                statement.execute("PRAGMA user_version = 1");
            }

            DatabaseInitializer.initialize();

            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                     SELECT role, actif, a_verifier, mot_de_passe
                     FROM utilisateurs WHERE id = 20
                     """);
                 ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertNull(result.getString("role"));
                assertEquals(0, result.getInt("actif"));
                assertEquals(1, result.getInt("a_verifier"));
                assertEquals(legacyHash.split(":")[0], result.getString("mot_de_passe"));
            }
            try (Connection connection = DatabaseConnection.getConnection();
                 Statement statement = connection.createStatement()) {
                assertEquals(1, compter(statement, "etudiants"));
                assertEquals(1, compter(statement, "livres"));
                assertEquals(1, compter(statement, "emprunts"));
                try (ResultSet schema = statement.executeQuery(
                        "SELECT sql FROM sqlite_master WHERE type='table' AND name='utilisateurs'")) {
                    assertTrue(schema.next());
                    assertFalse(schema.getString(1).contains("ADHERENT"));
                }
            }

            AuthService authService = new AuthService();
            assertNull(authService.connecter("compte-a-verifier", legacyPassword.toCharArray()));
            assertEquals(SessionContext.ADMIN,
                authService.connecter("admin-existant", adminPassword.toCharArray()));
            assertEquals(1, authService.nombreComptesAValider());
            authService.modifierUtilisateur(20, "compte-a-verifier",
                SessionContext.BIBLIOTHECAIRE, null, true, true);
            assertEquals(SessionContext.BIBLIOTHECAIRE,
                authService.listerUtilisateurs().stream()
                    .filter(user -> user.identifiant().equals("compte-a-verifier"))
                    .findFirst().orElseThrow().role());
            assertEquals(SessionContext.BIBLIOTHECAIRE,
                authService.connecter("compte-a-verifier", legacyPassword.toCharArray()));
    }

    private static String hash(String password, byte saltByte) throws Exception {
            byte[] salt = new byte[16];
            java.util.Arrays.fill(salt, saltByte);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
            byte[] hash;
            try {
                hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }
            return Base64.getEncoder().encodeToString(hash) + ":"
                + Base64.getEncoder().encodeToString(salt);
    }

    private static void insererUtilisateur(Connection connection, int id, String username,
                                           String hashAndSalt, String role) throws Exception {
            String[] parts = hashAndSalt.split(":");
            try (PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO utilisateurs (id, identifiant, mot_de_passe, sel, role) "
                         + "VALUES (?, ?, ?, ?, ?)")) {
                statement.setInt(1, id);
                statement.setString(2, username);
                statement.setString(3, parts[0]);
                statement.setString(4, parts[1]);
                statement.setString(5, role);
                statement.executeUpdate();
            }
    }

    private static int compter(Statement statement, String table) throws Exception {
            try (ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
                assertTrue(result.next());
                return result.getInt(1);
        }
    }
}
