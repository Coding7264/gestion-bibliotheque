package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.service.AuthService;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

/** Fenêtre de changement du mot de passe de la personne connectée. */
public final class MotDePasseDialog {

    private MotDePasseDialog() {}

    /**
     * Retourne true si le mot de passe a été changé, false si la personne a annulé.
     * Quand {@code obligatoire} est vrai, on vient de se connecter avec un mot de passe provisoire.
     */
    public static boolean demander(Component parent, AuthService auth, boolean obligatoire) {
        while (true) {
            JPasswordField ancien = new JPasswordField(20);
            JPasswordField nouveau = new JPasswordField(20);
            JPasswordField confirmation = new JPasswordField(20);
            String intro = obligatoire
                ? "Vous utilisez un mot de passe provisoire. Choisissez votre mot de passe personnel."
                : "Changer mon mot de passe";
            Object[] contenu = {
                intro,
                obligatoire ? "Mot de passe provisoire" : "Mot de passe actuel", ancien,
                "Nouveau mot de passe (6 caractères minimum, majuscule, minuscule, chiffre et symbole)",
                nouveau,
                "Confirmer le nouveau mot de passe", confirmation
            };

            int choix = JOptionPane.showConfirmDialog(parent, contenu, "Changer le mot de passe",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choix != JOptionPane.OK_OPTION) {
                return false;
            }

            char[] a = ancien.getPassword();
            char[] n = nouveau.getPassword();
            char[] c = confirmation.getPassword();
            try {
                if (!Arrays.equals(n, c)) {
                    erreur(parent, "Les deux nouveaux mots de passe ne correspondent pas.");
                    continue;
                }
                auth.changerMotDePasse(a, n);
                JOptionPane.showMessageDialog(parent, "Mot de passe modifié.");
                return true;
            } catch (IllegalArgumentException | IllegalStateException ex) {
                erreur(parent, ex.getMessage());
            } finally {
                Arrays.fill(a, '\0');
                Arrays.fill(n, '\0');
                Arrays.fill(c, '\0');
            }
        }
    }

    private static void erreur(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
