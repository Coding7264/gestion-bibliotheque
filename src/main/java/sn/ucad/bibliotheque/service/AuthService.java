package sn.ucad.bibliotheque.service;

import sn.ucad.bibliotheque.model.Utilisateur;
import sn.ucad.bibliotheque.util.DatabaseConnection;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class AuthService {
    private static final int PASSWORD_ITERATIONS = 600_000;
    private static final int PASSWORD_BITS = 256;
    private static final int SALT_BYTES = 16;
    private static final int MIN_PASSWORD_LENGTH = 6;

    public void creerUtilisateur(String identifiant, char[] motDePasse, String role) {
        SessionContext.requireAdmin();
        String nom = verifierIdentifiant(identifiant);
        verifierRole(role);
        verifierMotDePasse(motDePasse);
        byte[][] secrets = genererSecrets(motDePasse);
        String sql = """
            INSERT INTO utilisateurs (identifiant, mot_de_passe, sel, role, actif, a_verifier)
            VALUES (?, ?, ?, ?, 1, 0)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nom);
            statement.setString(2, encoder(secrets[0]));
            statement.setString(3, encoder(secrets[1]));
            statement.setString(4, role);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw erreurCreation(e);
        }
    }

    public void modifierUtilisateur(int id, String identifiant, String role,
                                    char[] nouveauMotDePasse, boolean actif,
                                    boolean identiteVerifiee) {
        SessionContext.requireAdmin();
        if (id <= 0) {
            throw new IllegalArgumentException("Compte utilisateur invalide.");
        }
        String nom = verifierIdentifiant(identifiant);
        verifierRole(role);
        boolean changerMotDePasse = nouveauMotDePasse != null && nouveauMotDePasse.length > 0;
        if (changerMotDePasse) {
            verifierMotDePasse(nouveauMotDePasse);
        }
        byte[][] secrets = changerMotDePasse ? genererSecrets(nouveauMotDePasse) : null;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                EtatCompte precedent = lireEtatCompte(connection, id);
                if (precedent == null) {
                    throw new IllegalArgumentException("Le compte demandé n'existe pas.");
                }
                boolean compteCourant = id == SessionContext.userId();
                if (compteCourant
                        && (!SessionContext.ADMIN.equals(role) || !actif)) {
                    throw new SecurityException(
                        "Vous ne pouvez pas désactiver ou rétrograder votre propre compte.");
                }
                if (precedent.aVerifier() && !identiteVerifiee) {
                    throw new IllegalArgumentException(
                        "Confirmez l'identité et la fonction avant de valider ce compte.");
                }
                if (precedent.actif() && SessionContext.ADMIN.equals(precedent.role())
                        && (!actif || !SessionContext.ADMIN.equals(role))
                        && compterAdministrateursActifs(connection) <= 1) {
                    throw new IllegalArgumentException(
                        "Au moins un compte administrateur actif doit être conservé.");
                }

                String sql = changerMotDePasse
                    ? """
                        UPDATE utilisateurs
                        SET identifiant = ?, role = ?, mot_de_passe = ?, sel = ?,
                            actif = ?, a_verifier = 0
                        WHERE id = ?
                        """
                    : """
                        UPDATE utilisateurs
                        SET identifiant = ?, role = ?, actif = ?, a_verifier = 0
                        WHERE id = ?
                        """;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, nom);
                    statement.setString(2, role);
                    int index = 3;
                    if (changerMotDePasse) {
                        statement.setString(index++, encoder(secrets[0]));
                        statement.setString(index++, encoder(secrets[1]));
                    }
                    statement.setInt(index++, actif ? 1 : 0);
                    statement.setInt(index, id);
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalArgumentException("Le compte demandé n'existe pas.");
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw erreurCreation(e);
        }
    }

    public boolean administrateurExiste() {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT 1 FROM utilisateurs WHERE role = 'ADMIN' AND actif = 1 LIMIT 1");
             ResultSet result = statement.executeQuery()) {
            return result.next();
        } catch (SQLException e) {
            throw new IllegalStateException(
                "Impossible de vérifier l'initialisation du compte administrateur.", e);
        }
    }

    public int nombreComptesAValider() {
        SessionContext.requireAdmin();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT COUNT(*) FROM utilisateurs WHERE a_verifier = 1");
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de vérifier les comptes à valider.", e);
        }
    }

    public List<Utilisateur> listerUtilisateurs() {
        SessionContext.requireAdmin();
        List<Utilisateur> utilisateurs = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 """
                 SELECT id, identifiant, role, actif, a_verifier
                 FROM utilisateurs
                 ORDER BY identifiant COLLATE NOCASE
                 """);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                utilisateurs.add(new Utilisateur(
                    result.getInt("id"),
                    result.getString("identifiant"),
                    result.getString("role"),
                    result.getInt("actif") == 1,
                    result.getInt("a_verifier") == 1));
            }
            return utilisateurs;
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de consulter les utilisateurs.", e);
        }
    }

    /** Retourne le rôle si le compte actif est authentifié, sinon null. */
    public String connecter(String identifiant, char[] motDePasse) {
        SessionContext.clear();
        if (identifiant == null || identifiant.isBlank()
                || motDePasse == null || motDePasse.length == 0) {
            return null;
        }

        String sql = """
            SELECT id, mot_de_passe, sel, role, actif
            FROM utilisateurs
            WHERE identifiant = ?
              AND role IN ('ADMIN', 'BIBLIOTHECAIRE')
            """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, identifiant.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || result.getInt("actif") != 1) {
                    return null;
                }
                byte[] attendu = Base64.getDecoder().decode(result.getString("mot_de_passe"));
                byte[] sel = Base64.getDecoder().decode(result.getString("sel"));
                String role = result.getString("role");
                if (!MessageDigest.isEqual(attendu, hacher(motDePasse, sel))) {
                    return null;
                }
                SessionContext.authenticate(result.getInt("id"), role);
                return role;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lors de la connexion.", e);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Les données d'authentification sont invalides.", e);
        }
    }

    public void deconnecter() {
        SessionContext.clear();
    }

    public void initialiserPremierAdministrateur(String identifiant, char[] motDePasse) {
        String nom = verifierIdentifiant(identifiant);
        verifierMotDePasse(motDePasse);
        byte[][] secrets = genererSecrets(motDePasse);
        String sql = """
            INSERT INTO utilisateurs
                (identifiant, mot_de_passe, sel, role, actif, a_verifier)
            SELECT ?, ?, ?, 'ADMIN', 1, 0
            WHERE NOT EXISTS (
                SELECT 1 FROM utilisateurs WHERE role = 'ADMIN' AND actif = 1
            )
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nom);
            statement.setString(2, encoder(secrets[0]));
            statement.setString(3, encoder(secrets[1]));
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("Un administrateur actif existe déjà.");
            }
        } catch (SQLException e) {
            throw erreurCreation(e);
        }
    }

    private static EtatCompte lireEtatCompte(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT role, actif, a_verifier FROM utilisateurs WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new EtatCompte(result.getString("role"),
                    result.getInt("actif") == 1, result.getInt("a_verifier") == 1);
            }
        }
    }

    private static int compterAdministrateursActifs(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM utilisateurs WHERE role = 'ADMIN' AND actif = 1");
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    private static void rollback(Connection connection, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }

    private static String verifierIdentifiant(String identifiant) {
        if (identifiant == null) {
            throw new IllegalArgumentException("Identifiant obligatoire.");
        }
        String nom = identifiant.trim();
        if (nom.length() < 3 || nom.length() > 64) {
            throw new IllegalArgumentException("L'identifiant doit contenir de 3 à 64 caractères.");
        }
        return nom;
    }

    private static void verifierRole(String role) {
        if (!SessionContext.ADMIN.equals(role) && !SessionContext.BIBLIOTHECAIRE.equals(role)) {
            throw new IllegalArgumentException("Le rôle doit être ADMIN ou BIBLIOTHECAIRE.");
        }
    }

    private static void verifierMotDePasse(char[] motDePasse) {
        if (motDePasse == null || motDePasse.length < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                "Le mot de passe doit contenir au moins 6 caractères.");
        }
        boolean majuscule = false;
        boolean minuscule = false;
        boolean chiffre = false;
        boolean special = false;
        for (char caractere : motDePasse) {
            majuscule |= Character.isUpperCase(caractere);
            minuscule |= Character.isLowerCase(caractere);
            chiffre |= Character.isDigit(caractere);
            special |= !Character.isLetterOrDigit(caractere);
        }
        if (!majuscule || !minuscule || !chiffre || !special) {
            throw new IllegalArgumentException(
                "Le mot de passe doit inclure une majuscule, une minuscule, un chiffre et un caractère spécial.");
        }
    }

    private static byte[][] genererSecrets(char[] motDePasse) {
        byte[] sel = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(sel);
        return new byte[][]{hacher(motDePasse, sel), sel};
    }

    private static byte[] hacher(char[] motDePasse, byte[] sel) {
        PBEKeySpec spec = new PBEKeySpec(motDePasse, sel, PASSWORD_ITERATIONS, PASSWORD_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Hachage impossible.", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String encoder(byte[] octets) {
        return Base64.getEncoder().encodeToString(octets);
    }

    private static IllegalStateException erreurCreation(SQLException e) {
        if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
            return new IllegalStateException("Cet identifiant est déjà pris.");
        }
        return new IllegalStateException("Erreur lors de la création du compte.", e);
    }

    private record EtatCompte(String role, boolean actif, boolean aVerifier) {
    }
}
