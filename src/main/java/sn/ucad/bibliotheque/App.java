package sn.ucad.bibliotheque;

import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.service.AuthService;
import sn.ucad.bibliotheque.view.AdminBootstrapDialog;
import sn.ucad.bibliotheque.view.LoginDialog;
import sn.ucad.bibliotheque.view.MainFrame;

import javax.swing.*;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseInitializer.initialize();
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

                AuthService authService = new AuthService();
                if (!authService.administrateurExiste()) {
                    AdminBootstrapDialog bootstrap = new AdminBootstrapDialog();
                    bootstrap.setVisible(true);
                    if (!bootstrap.administrateurCree()) {
                        return;
                    }
                }

                LoginDialog login = new LoginDialog();
                login.setVisible(true); // bloque jusqu'à la fermeture

                if (login.getRole() != null) {
                    if (sn.ucad.bibliotheque.service.SessionContext.ADMIN.equals(login.getRole())) {
                        int aValider = authService.nombreComptesAValider();
                        if (aValider > 0) {
                            JOptionPane.showMessageDialog(null,
                                aValider + " ancien(s) compte(s) sont désactivés et nécessitent "
                                    + "une vérification dans Gestion des utilisateurs.",
                                "Comptes à vérifier", JOptionPane.WARNING_MESSAGE);
                        }
                    }
                    new MainFrame().setVisible(true);
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                    "Impossible de démarrer l'application : " + e.getMessage(),
                    "Erreur de démarrage", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
