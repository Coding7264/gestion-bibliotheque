package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Utilisateur;
import sn.ucad.bibliotheque.service.AuthService;
import sn.ucad.bibliotheque.service.SessionContext;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Arrays;

final class GestionUtilisateursPanel extends JPanel {
    private final AuthService service = new AuthService();
    private final JTextField identifiant = new JTextField();
    private final JPasswordField motDePasse = new JPasswordField();
    private final JComboBox<String> role = new JComboBox<>(
        new String[]{SessionContext.BIBLIOTHECAIRE, SessionContext.ADMIN});
    private final JCheckBox actif = new JCheckBox("Compte actif", true);
    private final JCheckBox confirmerIdentite =
        new JCheckBox("Identité et fonction vérifiées");
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"ID", "Identifiant", "Rôle", "État", "Validation"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JButton enregistrer = Theme.button("Créer le compte", true);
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
        fields.add(new JLabel("Mot de passe (vide = inchangé)"));
        fields.add(motDePasse);
        fields.add(new JLabel("Rôle"));
        fields.add(role);
        fields.add(actif);
        fields.add(confirmerIdentite);
        fields.add(enregistrer);
        JButton nouveau = Theme.button("Nouveau compte", false);
        fields.add(nouveau);
        formulaire.add(fields, BorderLayout.NORTH);

        JPanel liste = Theme.surface();
        JTable table = new JTable(model);
        Theme.styleTable(table);
        table.removeColumn(table.getColumnModel().getColumn(0));
        JButton actualiser = Theme.button("Actualiser", false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(actualiser);
        liste.add(actions, BorderLayout.NORTH);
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
        actualiser.addActionListener(event -> actualiser());
        confirmerIdentite.setVisible(false);
        actualiser();
    }

    private void afficherSelection(int row) {
        selectedId = (int) model.getValueAt(row, 0);
        identifiant.setText(String.valueOf(model.getValueAt(row, 1)));
        role.setSelectedItem(model.getValueAt(row, 2));
        actif.setSelected("Actif".equals(model.getValueAt(row, 3)));
        boolean aVerifier = "À vérifier".equals(model.getValueAt(row, 4));
        confirmerIdentite.setVisible(aVerifier);
        confirmerIdentite.setSelected(false);
        motDePasse.setText("");
        enregistrer.setText("Enregistrer les modifications");
    }

    private void enregistrer() {
        char[] mdp = motDePasse.getPassword();
        try {
            if (selectedId < 0) {
                service.creerUtilisateur(identifiant.getText(), mdp,
                    (String) role.getSelectedItem());
            } else {
                service.modifierUtilisateur(selectedId, identifiant.getText(),
                    (String) role.getSelectedItem(), mdp, actif.isSelected(),
                    confirmerIdentite.isSelected());
            }
            nouveauCompte();
            actualiser();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            Theme.showError(this, e);
        } finally {
            Arrays.fill(mdp, '\0');
            motDePasse.setText("");
        }
    }

    private void nouveauCompte() {
        selectedId = -1;
        identifiant.setText("");
        motDePasse.setText("");
        role.setSelectedItem(SessionContext.BIBLIOTHECAIRE);
        actif.setSelected(true);
        confirmerIdentite.setSelected(false);
        confirmerIdentite.setVisible(false);
        enregistrer.setText("Créer le compte");
    }

    private void actualiser() {
        try {
            model.setRowCount(0);
            for (Utilisateur utilisateur : service.listerUtilisateurs()) {
                model.addRow(new Object[]{
                    utilisateur.id(),
                    utilisateur.identifiant(),
                    utilisateur.role() == null ? "À définir" : utilisateur.role(),
                    utilisateur.actif() ? "Actif" : "Désactivé",
                    utilisateur.aVerifier() ? "À vérifier" : "Validé"
                });
            }
        } catch (Exception e) {
            Theme.showError(this, e);
        }
    }
}
