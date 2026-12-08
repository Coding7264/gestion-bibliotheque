
package sn.ucad.bibliotheque;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.junit.jupiter.api.Assertions.*;

import sn.ucad.bibliotheque.dao.LivreDAO;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.util.DatabaseConnection;
import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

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

            while (result.next()) {
                String nom = result.getString("name");

                if (nom.equals("etudiants")) etudiants = true;
                if (nom.equals("livres")) livres = true;
                if (nom.equals("emprunts")) emprunts = true;
            }

            assertTrue(etudiants);
            assertTrue(livres);
            assertTrue(emprunts);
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
}
