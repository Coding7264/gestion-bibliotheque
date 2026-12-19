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
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

public class AuthService {
    private static final int PASSWORD_ITERATIONS = 600_000;
    private static final int PASSWORD_BITS = 256;
    private static final int SALT_BYTES = 16;
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final SecureRandom ALEA = new SecureRandom();
    // Mot de passe provisoire : sans caractères qui se ressemblent (0/O, 1/l/I)
    private static final String PROV_MAJUSCULES = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String PROV_MINUSCULES = "abcdefghijkmnpqrstuvwxyz";
    private static final String PROV_CHIFFRES = "23456789";
    private static final String PROV_SYMBOLES = "!@#$%&*?+=";

    /** Création avec un mot de passe choisi (utile surtout pour les tests). */
    public void creerUtilisateur(String identifiant, String email, char[] motDePasse, String role) {
        insererUtilisateur(identifiant, email, motDePasse, role, false);
    }

    /**
     * Création normale : l'administrateur ne choisit PAS le mot de passe. Un mot de passe
     * provisoire est généré et retourné une seule fois ; la personne devra le remplacer
     * à sa première connexion.
     */
    public String creerUtilisateurProvisoire(String identifiant, String email, String role) {
        char[] provisoire = genererMotDePasseProvisoire();
        try {
            insererUtilisateur(identifiant, email, provisoire, role, true);
            return new String(provisoire);
        } finally {
            Arrays.fill(provisoire, '\0');
        }
    }

    private void insererUtilisateur(String identifiant, String email, char[] motDePasse,
                                    String role, boolean provisoire) {
        SessionContext.requireAdmin();
        String nom = verifierIdentifiant(identifiant);
        String adresse = verifierEmail(email);
        verifierRole(role);
        verifierMotDePasse(motDePasse);
        byte[][] secrets = genererSecrets(motDePasse);
        String sql = """
            INSERT INTO utilisateurs
                (identifiant, mot_de_passe, sel, role, actif, a_verifier, email, doit_changer_mdp)
            VALUES (?, ?, ?, ?, 1, 0, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nom);
            statement.setString(2, encoder(secrets[0]));
            statement.setString(3, encoder(secrets[1]));
            statement.setString(4, role);
            statement.setString(5, adresse);
            statement.setInt(6, provisoire ? 1 : 0);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw erreurCreation(e);
        }
    }

    /** Nouveau mot de passe provisoire pour un compte (mot de passe oublié). */
    public String reinitialiserMotDePasse(int id) {
        SessionContext.requireAdmin();
        char[] provisoire = genererMotDePasseProvisoire();
        byte[][] secrets = genererSecrets(provisoire);
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 """
                 UPDATE utilisateurs
                 SET mot_de_passe = ?, sel = ?, doit_changer_mdp = 1, reset_demande = 0
                 WHERE id = ?
                 """)) {
            statement.setString(1, encoder(secrets[0]));
            statement.setString(2, encoder(secrets[1]));
            statement.setInt(3, id);
            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("Le compte demandé n'existe pas.");
            }
            return new String(provisoire);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de réinitialiser le mot de passe.", e);
        } finally {
            Arrays.fill(provisoire, '\0');
        }
    }

    /** « Mot de passe oublié » : ne change rien, signale seulement la demande aux administrateurs. */
    public void demanderReinitialisation(String identifiant, String email) {
        if (identifiant == null || identifiant.isBlank() || email == null || email.isBlank()) {
            return; // même réponse pour la personne : on ne révèle rien
        }
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 """
                 UPDATE utilisateurs SET reset_demande = 1
                 WHERE identifiant = ? AND email = ? AND actif = 1
                   AND role IN ('ADMIN', 'BIBLIOTHECAIRE')
                 """)) {
            statement.setString(1, identifiant.trim());
            statement.setString(2, email.trim().toLowerCase(java.util.Locale.ROOT));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'enregistrer la demande.", e);
        }
    }

    // ---------- Compte de la personne connectée ----------

    /** Vrai si la personne connectée utilise encore un mot de passe provisoire. */
    public boolean doitChangerMotDePasse() {
        int id = SessionContext.userId();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT doit_changer_mdp FROM utilisateurs WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 1;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de vérifier le mot de passe.", e);
        }
    }

    /** La personne connectée change SON mot de passe. */
    public void changerMotDePasse(char[] ancien, char[] nouveau) {
        int id = SessionContext.userId();
        verifierMotDePasse(nouveau);
        if (Arrays.equals(ancien, nouveau)) {
            throw new IllegalArgumentException(
                "Le nouveau mot de passe doit être différent de l'ancien.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT mot_de_passe, sel FROM utilisateurs WHERE id = ?")) {
                statement.setInt(1, id);
                try (ResultSet result = statement.executeQuery()) {
                    boolean correct = false;
                    if (result.next() && ancien != null && ancien.length > 0) {
                        byte[] attendu = Base64.getDecoder().decode(result.getString(1));
                        byte[] sel = Base64.getDecoder().decode(result.getString(2));
                        correct = MessageDigest.isEqual(attendu, hacher(ancien, sel));
                    }
                    if (!correct) {
                        throw new IllegalArgumentException("Le mot de passe actuel est incorrect.");
                    }
                }
            }
            byte[][] secrets = genererSecrets(nouveau);
            try (PreparedStatement statement = connection.prepareStatement(
                    """
                    UPDATE utilisateurs
                    SET mot_de_passe = ?, sel = ?, doit_changer_mdp = 0, reset_demande = 0
                    WHERE id = ?
                    """)) {
                statement.setString(1, encoder(secrets[0]));
                statement.setString(2, encoder(secrets[1]));
                statement.setInt(3, id);
                statement.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de changer le mot de passe.", e);
        }
    }

    /** E-mail de la personne connectée, ou null si elle n'en a pas encore (ancien compte). */
    public String emailCourant() {
        int id = SessionContext.userId();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "SELECT email FROM utilisateurs WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lire l'adresse e-mail.", e);
        }
    }

    public void definirEmailCourant(String email) {
        int id = SessionContext.userId();
        String adresse = verifierEmail(email);
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE utilisateurs SET email = ? WHERE id = ?")) {
            statement.setString(1, adresse);
            statement.setInt(2, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("email")) {
                throw new IllegalArgumentException("Cet e-mail est déjà utilisé par un autre compte.");
            }
            throw new IllegalStateException("Impossible d'enregistrer l'adresse e-mail.", e);
        }
    }

    /** E-mail obligatoire : retourne la forme normalisée (minuscules) ou lève une erreur. */
    public static String verifierEmail(String email) {
        String adresse = email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
        if (!adresse.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}")) {
            throw new IllegalArgumentException("Adresse e-mail invalide (exemple : nom@domaine.com).");
        }
        return adresse;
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
                 SELECT id, identifiant, role, actif, a_verifier, email, reset_demande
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
                    result.getInt("a_verifier") == 1,
                    result.getString("email") == null ? "" : result.getString("email"),
                    result.getInt("reset_demande") == 1));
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

    public void initialiserPremierAdministrateur(String identifiant, String email,
                                                 char[] motDePasse) {
        String nom = verifierIdentifiant(identifiant);
        String adresse = verifierEmail(email);
        verifierMotDePasse(motDePasse);
        byte[][] secrets = genererSecrets(motDePasse);
        String sql = """
            INSERT INTO utilisateurs
                (identifiant, mot_de_passe, sel, role, actif, a_verifier, email)
            SELECT ?, ?, ?, 'ADMIN', 1, 0, ?
            WHERE NOT EXISTS (
                SELECT 1 FROM utilisateurs WHERE role = 'ADMIN' AND actif = 1
            )
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nom);
            statement.setString(2, encoder(secrets[0]));
            statement.setString(3, encoder(secrets[1]));
            statement.setString(4, adresse);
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

    /** 12 caractères avec majuscule, minuscule, chiffre et symbole (respecte la règle des mots de passe). */
    private static char[] genererMotDePasseProvisoire() {
        String tous = PROV_MAJUSCULES + PROV_MINUSCULES + PROV_CHIFFRES + PROV_SYMBOLES;
        char[] mdp = new char[12];
        mdp[0] = tirer(PROV_MAJUSCULES);
        mdp[1] = tirer(PROV_MINUSCULES);
        mdp[2] = tirer(PROV_CHIFFRES);
        mdp[3] = tirer(PROV_SYMBOLES);
        for (int i = 4; i < mdp.length; i++) {
            mdp[i] = tirer(tous);
        }
        for (int i = mdp.length - 1; i > 0; i--) { // mélange pour ne pas avoir un ordre fixe
            int j = ALEA.nextInt(i + 1);
            char temporaire = mdp[i];
            mdp[i] = mdp[j];
            mdp[j] = temporaire;
        }
        return mdp;
    }

    private static char tirer(String alphabet) {
        return alphabet.charAt(ALEA.nextInt(alphabet.length()));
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
            if (e.getMessage().contains("email")) {
                return new IllegalStateException("Cet e-mail est déjà utilisé par un autre compte.");
            }
            return new IllegalStateException("Cet identifiant est déjà pris.");
        }
        return new IllegalStateException("Erreur lors de la création du compte.", e);
    }

    private record EtatCompte(String role, boolean actif, boolean aVerifier) {
    }
}
