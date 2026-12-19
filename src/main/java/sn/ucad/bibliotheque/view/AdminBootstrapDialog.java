package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.service.AuthService;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public final class AdminBootstrapDialog extends JDialog {
    private final AuthService authService = new AuthService();
    private final JTextField identifiant = new JTextField(22);
    private final JTextField email = new JTextField(22);
    private final JPasswordField motDePasse = new JPasswordField(22);
    private final JPasswordField confirmation = new JPasswordField(22);
    private boolean administrateurCree;

    public AdminBootstrapDialog() {
        super((Frame) null, "Initialisation de l'administrateur", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        fields.add(new JLabel("Aucun administrateur n'existe. Créez le premier compte administrateur."));
        fields.add(new JLabel("Nom d'utilisateur"));
        fields.add(identifiant);
        fields.add(new JLabel("Adresse e-mail"));
        fields.add(email);
        fields.add(new JLabel("Mot de passe (6 caractères minimum, majuscule, minuscule, chiffre et symbole)"));
        fields.add(motDePasse);
        fields.add(new JLabel("Confirmer le mot de passe"));
        fields.add(confirmation);

        JButton creer = new JButton("Créer l'administrateur");
        creer.addActionListener(event -> creerAdministrateur());
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        content.add(fields, BorderLayout.CENTER);
        content.add(creer, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(creer);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    public boolean administrateurCree() {
        return administrateurCree;
    }

    private void creerAdministrateur() {
        char[] mdp = motDePasse.getPassword();
        char[] confirmationMdp = confirmation.getPassword();
        try {
            if (!Arrays.equals(mdp, confirmationMdp)) {
                afficherErreur("Les deux mots de passe ne correspondent pas.");
                return;
            }
            authService.initialiserPremierAdministrateur(identifiant.getText(), email.getText(), mdp);
            administrateurCree = true;
            dispose();
        } catch (IllegalArgumentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
        } finally {
            Arrays.fill(mdp, '\0');
            Arrays.fill(confirmationMdp, '\0');
            motDePasse.setText("");
            confirmation.setText("");
        }
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
