package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Arrays;

public class LoginDialog extends JDialog {

    private static final Color BLEU_FONCE = new Color(15, 42, 74);
    private static final Color BLEU = new Color(37, 99, 235);
    private static final Color GRIS = new Color(100, 116, 139);
    private static final Color BORDURE = new Color(203, 213, 225);

    private final AuthService authService = new AuthService();
    private final JTextField champIdentifiant = new JTextField();
    private final JPasswordField champMotDePasse = new JPasswordField();
    private final JButton boutonConnexion = boutonPrincipal("Se connecter");
    private String role;

    public LoginDialog() {
        super((Frame) null, "Connexion - Bibliothèque", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        add(banniere(), BorderLayout.WEST);
        add(pageConnexion(), BorderLayout.CENTER);
        getRootPane().setDefaultButton(boutonConnexion);

        setSize(760, 500);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private JPanel banniere() {
        JPanel panneau = new JPanel(new GridBagLayout());
        panneau.setBackground(BLEU_FONCE);
        panneau.setPreferredSize(new Dimension(340, 0));

        JPanel texte = new JPanel(new GridLayout(0, 1, 0, 10));
        texte.setOpaque(false);
        texte.add(centre("Bibliothèque", 36, Font.BOLD, Color.WHITE));
        texte.add(centre("Gérez les livres et les emprunts", 15, Font.PLAIN, new Color(191, 219, 254)));
        panneau.add(texte);
        return panneau;
    }

    private JPanel pageConnexion() {
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        c.insets = new Insets(0, 0, 24, 0);
        formulaire.add(texte("Connexion", 28, Font.BOLD, BLEU_FONCE), c);
        ajouterChamp(formulaire, c, "Identifiant", champIdentifiant);
        ajouterChamp(formulaire, c, "Mot de passe", champMotDePasse);
        boutonConnexion.addActionListener(e -> seConnecter());
        c.insets = new Insets(8, 0, 0, 0);
        formulaire.add(boutonConnexion, c);
        c.insets = new Insets(0, 0, 0, 0);
        formulaire.add(lienMotDePasseOublie(), c);

        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(Color.WHITE);
        formulaire.setPreferredSize(new Dimension(310, formulaire.getPreferredSize().height));
        page.add(formulaire);
        return page;
    }

    private JButton lienMotDePasseOublie() {
        JButton lien = new JButton("Mot de passe oublié ?");
        lien.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        lien.setContentAreaFilled(false);
        lien.setBorder(new EmptyBorder(14, 0, 0, 0));
        lien.setForeground(BLEU);
        lien.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lien.setFocusPainted(false);
        lien.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lien.addActionListener(e -> motDePasseOublie());
        return lien;
    }

    private void ajouterChamp(JPanel formulaire, GridBagConstraints c, String titre, JTextField champ) {
        c.insets = new Insets(0, 0, 6, 0);
        formulaire.add(texte(titre, 13, Font.PLAIN, GRIS), c);
        champ.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        champ.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDURE), new EmptyBorder(9, 10, 9, 10)));
        c.insets = new Insets(0, 0, 16, 0);
        formulaire.add(champ, c);
    }

    private static JButton boutonPrincipal(String texte) {
        JButton bouton = new JButton(texte);
        bouton.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        bouton.setBackground(BLEU);
        bouton.setForeground(Color.WHITE);
        bouton.setFont(new Font("Segoe UI", Font.BOLD, 15));
        bouton.setBorder(new EmptyBorder(12, 10, 12, 10));
        bouton.setFocusPainted(false);
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return bouton;
    }

    private static JLabel texte(String contenu, int taille, int style, Color couleur) {
        JLabel label = new JLabel(contenu);
        label.setFont(new Font("Segoe UI", style, taille));
        label.setForeground(couleur);
        return label;
    }

    private static JLabel centre(String contenu, int taille, int style, Color couleur) {
        JLabel label = texte(contenu, taille, style, couleur);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private void seConnecter() {
        char[] motDePasse = champMotDePasse.getPassword();
        try {
            role = authService.connecter(champIdentifiant.getText(), motDePasse);
            if (role != null) {
                if (completerCompte()) {
                    dispose();
                } else {
                    // Mot de passe provisoire non remplacé ou e-mail non renseigné : on n'entre pas
                    authService.deconnecter();
                    role = null;
                    champMotDePasse.setText("");
                }
            } else {
                erreur("Identifiant ou mot de passe incorrect.");
                champMotDePasse.setText("");
            }
        } catch (IllegalStateException ex) {
            erreur(ex.getMessage());
        } finally {
            Arrays.fill(motDePasse, '\0');
        }
    }

    /** Mot de passe provisoire à remplacer, puis e-mail obligatoire (anciens comptes). */
    private boolean completerCompte() {
        if (authService.doitChangerMotDePasse()
                && !MotDePasseDialog.demander(this, authService, true)) {
            return false;
        }
        if (authService.emailCourant() != null) {
            return true;
        }
        while (true) {
            JTextField adresse = new JTextField(22);
            Object[] contenu = {
                "<html><body style='width:300px'>Une adresse e-mail est maintenant obligatoire "
              + "pour chaque compte. Renseignez la vôtre pour continuer.</body></html>",
                "Adresse e-mail", adresse
            };
            if (JOptionPane.showConfirmDialog(this, contenu, "Adresse e-mail obligatoire",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
                return false;
            }
            try {
                authService.definirEmailCourant(adresse.getText());
                return true;
            } catch (IllegalArgumentException | IllegalStateException ex) {
                erreur(ex.getMessage());
            }
        }
    }

    private void motDePasseOublie() {
        JTextField identifiant = new JTextField(champIdentifiant.getText(), 20);
        JTextField adresse = new JTextField(20);
        Object[] contenu = {
            "<html><body style='width:300px'>Entrez votre identifiant et l'e-mail de votre compte. "
          + "Pour votre sécurité, personne ne peut changer un mot de passe depuis cette page : "
          + "votre demande sera transmise à un administrateur, qui vérifiera votre identité "
          + "puis vous donnera un mot de passe provisoire.</body></html>",
            "Identifiant", identifiant,
            "Adresse e-mail du compte", adresse
        };
        if (JOptionPane.showConfirmDialog(this, contenu, "Mot de passe oublié",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            authService.demanderReinitialisation(identifiant.getText(), adresse.getText());
            // Même message que le compte existe ou non : on ne révèle rien
            JOptionPane.showMessageDialog(this,
                "<html><body style='width:300px'>Demande enregistrée. Contactez un administrateur "
              + "de la bibliothèque : il vous remettra un mot de passe provisoire, que vous "
              + "devrez changer à votre prochaine connexion.</body></html>",
                "Demande envoyée", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException ex) {
            erreur(ex.getMessage());
        }
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    /** Rôle de l'utilisateur connecté, ou null si la fenêtre a été fermée. */
    public String getRole() {
        return role;
    }
}
