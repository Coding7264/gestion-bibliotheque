package sn.ucad.bibliotheque.util;

import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;

public class DatabaseInitializer {

    public static void initialize() {

        String sqlEtudiants = """
            CREATE TABLE IF NOT EXISTS etudiants (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nom TEXT NOT NULL,
                prenom TEXT NOT NULL,
                email TEXT,
                matricule TEXT NOT NULL UNIQUE
            );
            """;

        String sqlLivres = """
            CREATE TABLE IF NOT EXISTS livres (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                titre TEXT NOT NULL,
                auteur TEXT NOT NULL,
                annee_publication INTEGER,
                isbn TEXT UNIQUE,
                disponible INTEGER NOT NULL DEFAULT 1
                    CHECK (disponible IN (0, 1))
            );
            """;

        String sqlEmprunts = """
            CREATE TABLE IF NOT EXISTS emprunts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                etudiant_id INTEGER NOT NULL,
                livre_id INTEGER NOT NULL,
                date_emprunt TEXT NOT NULL,
                date_retour_prevue TEXT NOT NULL,
                date_retour_effective TEXT,
                FOREIGN KEY (etudiant_id) REFERENCES etudiants(id),
                FOREIGN KEY (livre_id) REFERENCES livres(id)
            );
            """;

        String sqlUtilisateurs = """
            CREATE TABLE IF NOT EXISTS utilisateurs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                identifiant TEXT NOT NULL UNIQUE COLLATE NOCASE,
                mot_de_passe TEXT NOT NULL,
                sel TEXT NOT NULL,
                role TEXT NOT NULL CHECK (role IN ('ADMIN', 'ADHERENT'))
            );
            """;

        String indexEmpruntActifUnique = """
            CREATE UNIQUE INDEX IF NOT EXISTS idx_un_emprunt_actif_par_livre
            ON emprunts(livre_id)
            WHERE date_retour_effective IS NULL
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(sqlEtudiants);
            statement.execute(sqlLivres);
            statement.execute(sqlEmprunts);
            statement.execute(sqlUtilisateurs);
            statement.execute(indexEmpruntActifUnique);

            System.out.println("Base de données initialisée avec succès.");

        } catch (SQLException e) {
            throw new IllegalStateException(
                "Impossible d'initialiser la base de données.", e
            );
        }
    }
}
