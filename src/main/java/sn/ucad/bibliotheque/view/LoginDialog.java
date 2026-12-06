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
    private final CardLayout cartes = new CardLayout();
    private final JPanel pages = new JPanel(cartes);

    private final JTextField champIdentifiant = new JTextField();
    private final JPasswordField champMotDePasse = new JPasswordField();
    private final JTextField nouvelIdentifiant = new JTextField();
    private final JPasswordField nouveauMotDePasse = new JPasswordField();
    private final JPasswordField confirmation = new JPasswordField();

    private final JButton boutonConnexion = boutonPrincipal("Se connecter");
    private final JButton boutonInscription = boutonPrincipal("Créer mon compte");
    private String role;

    public LoginDialog() {
        super((Frame) null, "Connexion - Bibliothèque", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        pages.add(pageConnexion(), "connexion");
        pages.add(pageInscription(), "inscription");

        add(banniere(), BorderLayout.WEST);
        add(pages, BorderLayout.CENTER);
        getRootPane().setDefaultButton(boutonConnexion);

        setSize(900, 600);
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private JPanel banniere() {
        JPanel panneau = new JPanel(new GridBagLayout());
        panneau.setBackground(BLEU_FONCE);
        panneau.setPreferredSize(new Dimension(380, 0));

        JPanel texte = new JPanel(new GridLayout(0, 1, 0, 10));
        texte.setOpaque(false);
        texte.add(centre("Bibliothèque", 36, Font.BOLD, Color.WHITE));
        texte.add(centre("Gérez les livres et les emprunts", 15, Font.PLAIN, new Color(191, 219, 254)));
        panneau.add(texte);
        return panneau;
    }

    private JPanel pageConnexion() {
        boutonConnexion.addActionListener(e -> seConnecter());
        return page("Connexion", boutonConnexion,
                lien("Pas encore de compte ? Créer un compte", "inscription", boutonInscription),
                "Identifiant", champIdentifiant,
                "Mot de passe", champMotDePasse);
    }

    private JPanel pageInscription() {
        boutonInscription.addActionListener(e -> creerCompte());
        return page("Créer un compte", boutonInscription,
                lien("Déjà inscrit ? Se connecter", "connexion", boutonConnexion),
                "Identifiant", nouvelIdentifiant,
                "Mot de passe (8 caractères minimum)", nouveauMotDePasse,
                "Confirmer le mot de passe", confirmation);
    }

    private JPanel page(String titre, JButton bouton, JButton lien, Object... champs) {
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JLabel entete = texte(titre, 28, Font.BOLD, BLEU_FONCE);
        c.insets = new Insets(0, 0, 24, 0);
        formulaire.add(entete, c);

        for (int i = 0; i < champs.length; i += 2) {
            c.insets = new Insets(0, 0, 6, 0);
            formulaire.add(texte((String) champs[i], 13, Font.PLAIN, GRIS), c);

            JTextField champ = (JTextField) champs[i + 1];
            champ.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            champ.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDURE), new EmptyBorder(9, 10, 9, 10)));
            c.insets = new Insets(0, 0, 16, 0);
            formulaire.add(champ, c);
        }

        c.insets = new Insets(8, 0, 12, 0);
        formulaire.add(bouton, c);
        c.insets = new Insets(0, 0, 0, 0);
        formulaire.add(lien, c);

        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(Color.WHITE);
        formulaire.setPreferredSize(new Dimension(340, formulaire.getPreferredSize().height));
        page.add(formulaire);
        return page;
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

    private JButton lien(String texte, String destination, JButton boutonParDefaut) {
        JButton lien = new JButton(texte);
        lien.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lien.setForeground(BLEU);
        lien.setBorderPainted(false);
        lien.setContentAreaFilled(false);
        lien.setFocusPainted(false);
        lien.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lien.addActionListener(e -> {
            cartes.show(pages, destination);
            getRootPane().setDefaultButton(boutonParDefaut);
        });
        return lien;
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
                dispose();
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

    private void creerCompte() {
        char[] mdp = nouveauMotDePasse.getPassword();
        char[] mdp2 = confirmation.getPassword();
        try {
            if (!Arrays.equals(mdp, mdp2)) {
                erreur("Les deux mots de passe ne correspondent pas.");
                return;
            }
            authService.inscrire(nouvelIdentifiant.getText(), mdp);
            champIdentifiant.setText(nouvelIdentifiant.getText().trim());
            champMotDePasse.setText("");
            nouvelIdentifiant.setText("");
            nouveauMotDePasse.setText("");
            confirmation.setText("");
            JOptionPane.showMessageDialog(this, "Compte créé. Vous pouvez vous connecter.");
            cartes.show(pages, "connexion");
            getRootPane().setDefaultButton(boutonConnexion);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            erreur(ex.getMessage());
        } finally {
            Arrays.fill(mdp, '\0');
            Arrays.fill(mdp2, '\0');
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
