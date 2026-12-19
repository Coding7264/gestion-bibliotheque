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
                    CHECK (disponible IN (0, 1)),
                categorie TEXT NOT NULL DEFAULT 'Autres',
                maison_edition TEXT,
                quantite_totale INTEGER NOT NULL DEFAULT 1
                    CHECK (quantite_totale > 0),
                quantite_disponible INTEGER NOT NULL DEFAULT 1
                    CHECK (quantite_disponible >= 0 AND quantite_disponible <= quantite_totale)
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
                role TEXT CHECK (role IN ('ADMIN', 'BIBLIOTHECAIRE')),
                actif INTEGER NOT NULL DEFAULT 1 CHECK (actif IN (0, 1)),
                a_verifier INTEGER NOT NULL DEFAULT 0 CHECK (a_verifier IN (0, 1))
            );
            """;

        String indexEmpruntsActifsParLivre = """
            CREATE INDEX IF NOT EXISTS idx_emprunts_actifs_par_livre
            ON emprunts(livre_id)
            WHERE date_retour_effective IS NULL
            """;

        String indexEmpruntsActifsParEtudiantEtLivre = """
            CREATE UNIQUE INDEX IF NOT EXISTS idx_un_emprunt_actif_par_etudiant_livre
            ON emprunts(etudiant_id, livre_id)
            WHERE date_retour_effective IS NULL
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(sqlEtudiants);
            statement.execute(sqlLivres);
            ajouterColonneSiAbsente(connection, statement, "categorie",
                "TEXT NOT NULL DEFAULT 'Autres'");
            ajouterColonneSiAbsente(connection, statement, "maison_edition", "TEXT");
            ajouterColonneSiAbsente(connection, statement, "quantite_totale",
                "INTEGER NOT NULL DEFAULT 1 CHECK (quantite_totale > 0)");
            ajouterColonneSiAbsente(connection, statement, "quantite_disponible",
                "INTEGER NOT NULL DEFAULT 1 "
                    + "CHECK (quantite_disponible >= 0 AND quantite_disponible <= quantite_totale)");
            statement.execute(sqlEmprunts);
            statement.execute(sqlUtilisateurs);
            statement.execute("DROP INDEX IF EXISTS idx_un_emprunt_actif_par_livre");
            statement.execute(indexEmpruntsActifsParLivre);
            statement.execute(indexEmpruntsActifsParEtudiantEtLivre);
            if (lireVersionSchema(connection) < 1) {
                migrerStock(connection, statement);
                statement.execute("PRAGMA user_version = 1");
            }
            migrerUtilisateurs(connection);
            ajouterColonnesComptes(connection);
            statement.execute("PRAGMA user_version = 2");

            System.out.println("Base de données initialisée avec succès.");

        } catch (SQLException e) {
            throw new IllegalStateException(
                "Impossible d'initialiser la base de données.", e
            );
        }
    }

    private static void ajouterColonneSiAbsente(Connection connection, Statement statement,
                                                 String colonne, String definition)
            throws SQLException {
        boolean existe = false;
        try (Statement inspection = connection.createStatement();
             var result = inspection.executeQuery("PRAGMA table_info(livres)")) {
            while (result.next()) {
                if (colonne.equals(result.getString("name"))) {
                    existe = true;
                    break;
                }
            }
        }
        if (!existe) {
            statement.execute("ALTER TABLE livres ADD COLUMN " + colonne + " " + definition);
        }
    }

    private static int lireVersionSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             var result = statement.executeQuery("PRAGMA user_version")) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    private static void migrerUtilisateurs(Connection connection) throws SQLException {
        String schemaSql;
        boolean hasActive = false;
        boolean hasVerification = false;
        try (Statement inspection = connection.createStatement();
             var schema = inspection.executeQuery(
                 "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'utilisateurs'")) {
            if (!schema.next()) {
                throw new SQLException("La table des utilisateurs est introuvable.");
            }
            schemaSql = schema.getString(1);
        }
        try (Statement inspection = connection.createStatement();
             var columns = inspection.executeQuery("PRAGMA table_info(utilisateurs)")) {
            while (columns.next()) {
                String name = columns.getString("name");
                hasActive |= "actif".equals(name);
                hasVerification |= "a_verifier".equals(name);
            }
        }
        boolean hasLegacyRole = schemaSql != null
            && schemaSql.toUpperCase(java.util.Locale.ROOT).contains("ADHERENT");
        if (hasActive && hasVerification && !hasLegacyRole) {
            return;
        }

        int legacyAccounts = compterRole(connection, "ADHERENT");
        String activeExpression = hasActive
            ? "CASE WHEN role = 'ADHERENT' THEN 0 ELSE actif END"
            : "CASE WHEN role = 'ADHERENT' THEN 0 ELSE 1 END";
        String verificationExpression = hasVerification
            ? "CASE WHEN role = 'ADHERENT' THEN 1 ELSE a_verifier END"
            : "CASE WHEN role = 'ADHERENT' THEN 1 ELSE 0 END";

        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (Statement migration = connection.createStatement()) {
            migration.execute("DROP TABLE IF EXISTS utilisateurs_role_migration");
            migration.execute("""
                CREATE TABLE utilisateurs_role_migration (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    identifiant TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    mot_de_passe TEXT NOT NULL,
                    sel TEXT NOT NULL,
                    role TEXT CHECK (role IN ('ADMIN', 'BIBLIOTHECAIRE')),
                    actif INTEGER NOT NULL DEFAULT 1 CHECK (actif IN (0, 1)),
                    a_verifier INTEGER NOT NULL DEFAULT 0 CHECK (a_verifier IN (0, 1))
                )
                """);
            migration.execute("""
                INSERT INTO utilisateurs_role_migration
                    (id, identifiant, mot_de_passe, sel, role, actif, a_verifier)
                SELECT id, identifiant, mot_de_passe, sel,
                    CASE WHEN role = 'ADMIN' THEN 'ADMIN' ELSE NULL END,
                    %s,
                    %s
                FROM utilisateurs
                """.formatted(activeExpression, verificationExpression));
            migration.execute("DROP TABLE utilisateurs");
            migration.execute("ALTER TABLE utilisateurs_role_migration RENAME TO utilisateurs");
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(autoCommit);
        }

        if (legacyAccounts > 0) {
            System.out.println("ATTENTION : " + legacyAccounts
                + " ancien(s) compte(s) ADHERENT désactivé(s) et à valider dans la gestion des utilisateurs.");
        }
    }

    /**
     * E-mail obligatoire, mot de passe provisoire et demande « mot de passe oublié ».
     * Ajoute les colonnes si elles manquent (base neuve ou ancienne base).
     */
    private static void ajouterColonnesComptes(Connection connection) throws SQLException {
        java.util.Set<String> colonnes = new java.util.HashSet<>();
        try (Statement inspection = connection.createStatement();
             var result = inspection.executeQuery("PRAGMA table_info(utilisateurs)")) {
            while (result.next()) {
                colonnes.add(result.getString("name"));
            }
        }
        try (Statement statement = connection.createStatement()) {
            if (!colonnes.contains("email")) {
                statement.execute("ALTER TABLE utilisateurs ADD COLUMN email TEXT");
            }
            if (!colonnes.contains("doit_changer_mdp")) {
                statement.execute("ALTER TABLE utilisateurs "
                    + "ADD COLUMN doit_changer_mdp INTEGER NOT NULL DEFAULT 0");
            }
            if (!colonnes.contains("reset_demande")) {
                statement.execute("ALTER TABLE utilisateurs "
                    + "ADD COLUMN reset_demande INTEGER NOT NULL DEFAULT 0");
            }
            // Une adresse e-mail ne peut servir qu'à un seul compte
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_un_compte_par_email "
                + "ON utilisateurs(email) WHERE email IS NOT NULL");
        }
    }

    private static int compterRole(Connection connection, String role) throws SQLException {
        try (var statement = connection.prepareStatement(
                 "SELECT COUNT(*) FROM utilisateurs WHERE role = ?")) {
            statement.setString(1, role);
            try (var result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        }
    }
    private static void migrerStock(Connection connection, Statement statement) throws SQLException {
        autoriserStockNul(connection, statement);
        try (var result = statement.executeQuery("""
                SELECT l.id
                FROM livres l
                WHERE l.quantite_totale < (
                    SELECT COUNT(*)
                    FROM emprunts e
                    WHERE e.livre_id = l.id AND e.date_retour_effective IS NULL
                )
                """)) {
            if (result.next()) {
                throw new SQLException(
                    "Le nombre d'emprunts actifs dépasse le stock total d'un livre.");
            }
        }
        statement.executeUpdate("""
            UPDATE livres
            SET quantite_disponible = MIN(
                quantite_disponible,
                quantite_totale - (
                    SELECT COUNT(*)
                    FROM emprunts e
                    WHERE e.livre_id = livres.id AND e.date_retour_effective IS NULL
                ),
                CASE WHEN disponible = 0 THEN 0 ELSE quantite_totale END
            )
            """);
        statement.executeUpdate("""
            UPDATE livres
            SET disponible = CASE WHEN quantite_disponible > 0 THEN 1 ELSE 0 END
            """);
    }

    private static void autoriserStockNul(Connection connection, Statement statement)
            throws SQLException {
        String schemaSql;
        try (Statement inspection = connection.createStatement();
             var result = inspection.executeQuery(
                 "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'livres'")) {
            if (!result.next()) {
                throw new SQLException("La table des livres est introuvable.");
            }
            schemaSql = result.getString(1);
        }
        if (schemaSql == null
                || !schemaSql.toLowerCase(java.util.Locale.ROOT)
                    .replaceAll("\\s+", "").contains("quantite_disponible>0")) {
            return;
        }

        statement.execute("PRAGMA foreign_keys = OFF");
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (Statement migration = connection.createStatement()) {
            migration.execute("""
                CREATE TABLE livres_stock_migration (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    titre TEXT NOT NULL,
                    auteur TEXT NOT NULL,
                    annee_publication INTEGER,
                    isbn TEXT UNIQUE,
                    disponible INTEGER NOT NULL DEFAULT 1 CHECK (disponible IN (0, 1)),
                    categorie TEXT NOT NULL DEFAULT 'Autres',
                    maison_edition TEXT,
                    quantite_totale INTEGER NOT NULL DEFAULT 1 CHECK (quantite_totale > 0),
                    quantite_disponible INTEGER NOT NULL DEFAULT 1
                        CHECK (quantite_disponible >= 0 AND quantite_disponible <= quantite_totale)
                )
                """);
            migration.execute("""
                INSERT INTO livres_stock_migration (
                    id, titre, auteur, annee_publication, isbn, disponible, categorie,
                    maison_edition, quantite_totale, quantite_disponible
                )
                SELECT id, titre, auteur, annee_publication, isbn, disponible, categorie,
                    maison_edition, quantite_totale, quantite_disponible
                FROM livres
                """);
            migration.execute("DROP TABLE livres");
            migration.execute("ALTER TABLE livres_stock_migration RENAME TO livres");
            try (var violations = migration.executeQuery("PRAGMA foreign_key_check")) {
                if (violations.next()) {
                    throw new SQLException("La migration du stock a détecté une clé étrangère invalide.");
                }
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(autoCommit);
            statement.execute("PRAGMA foreign_keys = ON");
        }
    }
}
