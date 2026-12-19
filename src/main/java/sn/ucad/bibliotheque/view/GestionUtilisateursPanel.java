package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Utilisateur;
import sn.ucad.bibliotheque.service.AuthService;
import sn.ucad.bibliotheque.service.SessionContext;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;

final class GestionUtilisateursPanel extends JPanel {
    private final AuthService service = new AuthService();
    private final JTextField identifiant = new JTextField();
    private final JTextField email = new JTextField();
    private final JComboBox<String> role = new JComboBox<>(
        new String[]{SessionContext.BIBLIOTHECAIRE, SessionContext.ADMIN});
    private final JCheckBox actif = new JCheckBox("Compte actif", true);
    private final JCheckBox confirmerIdentite =
        new JCheckBox("Identité et fonction vérifiées");
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"ID", "Identifiant", "E-mail", "Rôle", "État", "Validation", "Demande"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JButton enregistrer = Theme.button("Créer le compte", true);
    private final JButton provisoire = Theme.button("Nouveau mot de passe provisoire", false);
    private final JLabel resume = new JLabel(" ");
    private int selectedId = -1;

    GestionUtilisateursPanel() {
        SessionContext.requireAdmin();
        setLayout(new BorderLayout(18, 0));
        setBackground(Theme.PALE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 28, 30));
        add(Theme.page("Gestion des utilisateurs",
            "Créer, valider et gérer les comptes de connexion").getComponent(0), BorderLayout.NORTH);

        JPanel formulaire = Theme.surface();
        formulaire.setPreferredSize(new Dimension(340, 0));
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(new JLabel("Nom d'utilisateur"));
        fields.add(identifiant);
        fields.add(new JLabel("Adresse e-mail (obligatoire)"));
        fields.add(email);
        fields.add(new JLabel("Rôle"));
        fields.add(role);
        fields.add(actif);
        fields.add(confirmerIdentite);
        fields.add(enregistrer);
        JButton nouveau = Theme.button("Nouveau compte", false);
        fields.add(nouveau);
        fields.add(provisoire);
        JLabel note = new JLabel("<html><body style='width:260px'>Le mot de passe est généré "
            + "automatiquement et affiché une seule fois : vous ne le choisissez pas, "
            + "la personne devra le changer à sa première connexion.</body></html>");
        note.setForeground(Theme.MUTED);
        note.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JPanel haut = new JPanel(new BorderLayout(0, 10));
        haut.setOpaque(false);
        haut.add(fields, BorderLayout.NORTH);
        haut.add(note, BorderLayout.CENTER);
        formulaire.add(haut, BorderLayout.NORTH);

        JPanel liste = Theme.surface();
        JTable table = new JTable(model);
        Theme.styleTable(table);
        table.removeColumn(table.getColumnModel().getColumn(0));
        int[] largeurs = {110, 230, 130, 80, 90, 170}; // identifiant, e-mail, rôle, état, validation, demande
        for (int i = 0; i < largeurs.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
        JButton actualiser = Theme.button("Actualiser", false);
        resume.setForeground(Theme.INK);
        resume.setFont(new Font("SansSerif", Font.BOLD, 13));
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(resume, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(actualiser);
        entete.add(actions, BorderLayout.EAST);
        liste.add(entete, BorderLayout.NORTH);
        liste.add(new JScrollPane(table), BorderLayout.CENTER);
        add(formulaire, BorderLayout.WEST);
        add(liste, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                afficherSelection(table.convertRowIndexToModel(table.getSelectedRow()));
            }
        });
        enregistrer.addActionListener(event -> enregistrer());
        nouveau.addActionListener(event -> nouveauCompte());
        provisoire.addActionListener(event -> nouveauMotDePasseProvisoire());
        actualiser.addActionListener(event -> actualiser());
        confirmerIdentite.setVisible(false);
        nouveauCompte();
        actualiser();
    }

    private void afficherSelection(int row) {
        selectedId = (int) model.getValueAt(row, 0);
        identifiant.setText(String.valueOf(model.getValueAt(row, 1)));
        email.setText(String.valueOf(model.getValueAt(row, 2)));
        email.setEnabled(false); // l'e-mail appartient à la personne : on le choisit à la création
        role.setSelectedItem(model.getValueAt(row, 3));
        actif.setSelected("Actif".equals(model.getValueAt(row, 4)));
        boolean aVerifier = "À vérifier".equals(model.getValueAt(row, 5));
        confirmerIdentite.setVisible(aVerifier);
        confirmerIdentite.setSelected(false);
        provisoire.setEnabled(true);
        enregistrer.setText("Enregistrer les modifications");
    }

    private void enregistrer() {
        try {
            if (selectedId < 0) {
                String nom = identifiant.getText().trim();
                String motDePasse = service.creerUtilisateurProvisoire(nom, email.getText(),
                    (String) role.getSelectedItem());
                nouveauCompte();
                actualiser();
                afficherProvisoire(nom, motDePasse);
            } else {
                service.modifierUtilisateur(selectedId, identifiant.getText(),
                    (String) role.getSelectedItem(), null, actif.isSelected(),
                    confirmerIdentite.isSelected());
                nouveauCompte();
                actualiser();
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            Theme.showError(this, e);
        }
    }

    private void nouveauMotDePasseProvisoire() {
        if (selectedId < 0) {
            return;
        }
        String nom = identifiant.getText().trim();
        if (JOptionPane.showConfirmDialog(this,
                "Générer un nouveau mot de passe provisoire pour « " + nom + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            String motDePasse = service.reinitialiserMotDePasse(selectedId);
            nouveauCompte();
            actualiser();
            afficherProvisoire(nom, motDePasse);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            Theme.showError(this, e);
        }
    }

    /** Affiche le mot de passe provisoire une seule fois : il n'est pas conservé en clair. */
    private void afficherProvisoire(String compte, String motDePasse) {
        JTextField champ = new JTextField(motDePasse);
        champ.setEditable(false);
        champ.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        champ.setHorizontalAlignment(SwingConstants.CENTER);
        Object[] contenu = {
            "Compte : " + compte,
            "Mot de passe provisoire (affiché une seule fois) :",
            champ,
            "Donnez-le à la personne. Elle devra en choisir un autre à sa première connexion."
        };
        Object[] options = {"Copier et fermer", "Fermer"};
        int choix = JOptionPane.showOptionDialog(this, contenu, "Mot de passe provisoire",
            JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);
        if (choix == 0) {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(motDePasse), null);
        }
    }

    private void nouveauCompte() {
        selectedId = -1;
        identifiant.setText("");
        email.setText("");
        email.setEnabled(true);
        role.setSelectedItem(SessionContext.BIBLIOTHECAIRE);
        actif.setSelected(true);
        confirmerIdentite.setSelected(false);
        confirmerIdentite.setVisible(false);
        provisoire.setEnabled(false);
        enregistrer.setText("Créer le compte");
    }

    private void actualiser() {
        try {
            model.setRowCount(0);
            int demandes = 0;
            for (Utilisateur utilisateur : service.listerUtilisateurs()) {
                if (utilisateur.demandeReinitialisation()) {
                    demandes++;
                }
                model.addRow(new Object[]{
                    utilisateur.id(),
                    utilisateur.identifiant(),
                    utilisateur.email(),
                    utilisateur.role() == null ? "À définir" : utilisateur.role(),
                    utilisateur.actif() ? "Actif" : "Désactivé",
                    utilisateur.aVerifier() ? "À vérifier" : "Validé",
                    utilisateur.demandeReinitialisation() ? "⚠ Mot de passe oublié" : ""
                });
            }
            resume.setText(model.getRowCount() + " compte(s)"
                + (demandes > 0 ? "  —  " + demandes + " demande(s) de nouveau mot de passe" : ""));
        } catch (Exception e) {
            Theme.showError(this, e);
        }
    }
}
