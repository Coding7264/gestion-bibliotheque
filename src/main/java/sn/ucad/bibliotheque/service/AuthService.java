package sn.ucad.bibliotheque.service;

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
import java.util.Base64;

public class AuthService {

    /** Crée un compte adhérent. Le rôle ADMIN ne s'obtient jamais par ce formulaire. */
    public void inscrire(String identifiant, char[] motDePasse) {
        String nom = identifiant.trim();
        if (nom.length() < 3) {
            throw new IllegalArgumentException("Identifiant : 3 caractères minimum.");
        }
        if (motDePasse.length < 8) {
            throw new IllegalArgumentException("Mot de passe : 8 caractères minimum.");
        }

        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);

        String sql = "INSERT INTO utilisateurs (identifiant, mot_de_passe, sel, role) "
                   + "VALUES (?, ?, ?, 'ADHERENT')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, nom);
            ps.setString(2, encoder(hacher(motDePasse, sel)));
            ps.setString(3, encoder(sel));
            ps.executeUpdate();
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                throw new IllegalArgumentException("Cet identifiant est déjà pris.");
            }
            throw new IllegalStateException("Erreur lors de la création du compte.", e);
        }
    }

    /** Retourne le rôle si les identifiants sont bons, sinon null. */
    public String connecter(String identifiant, char[] motDePasse) {
        if (identifiant.isBlank() || motDePasse.length == 0) {
            return null;
        }

        String sql = "SELECT mot_de_passe, sel, role FROM utilisateurs WHERE identifiant = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, identifiant.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                byte[] attendu = Base64.getDecoder().decode(rs.getString("mot_de_passe"));
                byte[] sel = Base64.getDecoder().decode(rs.getString("sel"));
                return MessageDigest.isEqual(attendu, hacher(motDePasse, sel))
                        ? rs.getString("role")
                        : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lors de la connexion.", e);
        }
    }

    private static byte[] hacher(char[] motDePasse, byte[] sel) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse, sel, 600_000, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Hachage impossible.", e);
        }
    }

    private static String encoder(byte[] octets) {
        return Base64.getEncoder().encodeToString(octets);
    }
}
