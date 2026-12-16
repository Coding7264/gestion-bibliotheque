package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.service.EtudiantService;
import sn.ucad.bibliotheque.service.SessionContext;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

final class EtudiantsPanel extends JPanel {
    private final EtudiantService service;
    private final JTextField nom = new JTextField();
    private final JTextField prenom = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField matricule = new JTextField();
    private final JTextField search = new JTextField(22);
    private final boolean administrateur = SessionContext.ADMIN.equals(SessionContext.role());
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"ID", "Nom", "Prénom", "E-mail", "Matricule"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private int selectedId = -1;

    EtudiantsPanel(EtudiantService service) {
        this.service = service;
        setLayout(new BorderLayout(0, 18));
        setBackground(Theme.PALE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 28, 30));
        add(Theme.page("Gestion des étudiants", "Inscrire, rechercher et mettre à jour les étudiants").getComponent(0), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);
        body.add(buildForm(), BorderLayout.WEST);
        body.add(buildTable(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildForm() {
        JPanel form = Theme.surface();
        form.setPreferredSize(new Dimension(290, 0));
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        String[] labels = { "Nom", "Prénom", "Adresse e-mail", "Matricule" };
        JTextField[] inputs = { nom, prenom, email, matricule };
        for (int i = 0; i < inputs.length; i++) {
            inputs[i].setPreferredSize(new Dimension(200, 38));
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = i;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.insets = new Insets(0, 0, 14, 0);
            fields.add(formField(labels[i], inputs[i]), constraints);
        }
        GridBagConstraints spacer = new GridBagConstraints();
        spacer.gridx = 0;
        spacer.gridy = inputs.length;
        spacer.weighty = 1;
        spacer.fill = GridBagConstraints.BOTH;
        fields.add(Box.createGlue(), spacer);

        JButton save = Theme.button("Enregistrer", true);
        JButton clear = Theme.button("Vider le formulaire", false);
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(save);
        actions.add(clear);
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        JLabel title = label("Fiche étudiant");
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        title.setForeground(Theme.INK);
        center.add(title, BorderLayout.NORTH);
        center.add(fields, BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);
        form.add(center, BorderLayout.CENTER);
        save.addActionListener(e -> save());
        clear.addActionListener(e -> clearForm());
        return form;
    }

    private JPanel formField(String caption, JTextField input) {
        JPanel field = new JPanel(new BorderLayout(0, 7));
        field.setOpaque(false);
        field.add(label(caption), BorderLayout.NORTH);
        field.add(input, BorderLayout.CENTER);
        return field;
    }

    private JPanel buildTable() {
        JPanel surface = Theme.surface();
        JTable table = new JTable(model);
        Theme.styleTable(table);
        table.removeColumn(table.getColumnModel().getColumn(0));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        table.setRowHeight(36);
        table.getColumnModel().getColumn(0).setPreferredWidth(120);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(2).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setPreferredWidth(280);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (administrateur && !event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int row = table.convertRowIndexToModel(table.getSelectedRow());
                selectedId = (int) model.getValueAt(row, 0);
                nom.setText(String.valueOf(model.getValueAt(row, 1)));
                prenom.setText(String.valueOf(model.getValueAt(row, 2)));
                email.setText(String.valueOf(model.getValueAt(row, 3)));
                matricule.setText(String.valueOf(model.getValueAt(row, 4)));
            }
        });
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tools.setOpaque(false);
        search.setPreferredSize(new Dimension(240, 36));
        search.putClientProperty("JTextField.placeholderText", "Nom, prénom ou matricule");
        JButton delete = Theme.dangerButton("Supprimer");
        JButton refresh = Theme.button("Actualiser", false);
        tools.add(new JLabel("Rechercher")); tools.add(search); tools.add(refresh);
        if (administrateur) tools.add(delete);
        surface.add(tools, BorderLayout.NORTH);
        surface.add(new JScrollPane(table), BorderLayout.CENTER);
        search.addActionListener(e -> refresh());
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
        });
        refresh.addActionListener(e -> refresh());
        if (administrateur) delete.addActionListener(e -> deleteSelected());
        return surface;
    }

    private void save() {
        try {
            Etudiant student = new Etudiant(selectedId, nom.getText().trim(), prenom.getText().trim(),
                emptyToNull(email.getText()), matricule.getText().trim());
            if (selectedId < 0) {
                service.ajouter(student);
                JOptionPane.showMessageDialog(this, "Étudiant ajouté.", "Confirmation", JOptionPane.INFORMATION_MESSAGE);
            } else {
                service.modifier(student);
                JOptionPane.showMessageDialog(this, "Étudiant modifié.", "Confirmation", JOptionPane.INFORMATION_MESSAGE);
            }
            clearForm(); refresh();
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void deleteSelected() {
        if (selectedId < 0) { JOptionPane.showMessageDialog(this, "Sélectionnez un étudiant."); return; }
        int answer = JOptionPane.showConfirmDialog(this,
            "Supprimer cet étudiant ? Les étudiants liés à un historique d'emprunt ne peuvent pas être supprimés.",
            "Confirmation", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            try { service.supprimer(selectedId); clearForm(); refresh(); }
            catch (Exception e) { Theme.showError(this, e); }
        }
    }

    private void refresh() {
        if (model == null) return;
        try {
            String query = search.getText().trim().toLowerCase();
            model.setRowCount(0);
            for (Etudiant student : service.listerTous()) {
                String text = (student.getNom() + " " + student.getPrenom() + " " + student.getMatricule()).toLowerCase();
                if (query.isEmpty() || text.contains(query)) {
                    model.addRow(new Object[]{student.getId(), student.getNom(), student.getPrenom(),
                        student.getEmail() == null ? "" : student.getEmail(), student.getMatricule()});
                }
            }
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void clearForm() { selectedId = -1; nom.setText(""); prenom.setText(""); email.setText(""); matricule.setText(""); }
    private JLabel label(String text) { JLabel label = new JLabel(text); label.setForeground(Theme.MUTED); return label; }
    private String emptyToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
