package sn.ucad.bibliotheque;

import sn.ucad.bibliotheque.util.DatabaseInitializer;
import sn.ucad.bibliotheque.view.LoginDialog;
import sn.ucad.bibliotheque.view.MainFrame;

import javax.swing.*;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseInitializer.initialize();
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

                LoginDialog login = new LoginDialog();
                login.setVisible(true); // bloque jusqu'à la fermeture

                if (login.getRole() != null) {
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
