package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.service.EtudiantService;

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
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 7));
        fields.setOpaque(false);
        fields.add(label("Nom")); fields.add(nom);
        fields.add(label("Prénom")); fields.add(prenom);
        fields.add(label("Adresse e-mail")); fields.add(email);
        fields.add(label("Matricule")); fields.add(matricule);
        JButton save = Theme.button("Enregistrer", true);
        JButton clear = Theme.button("Nouveau / Effacer", false);
        JPanel actions = new JPanel(new GridLayout(1, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(save); actions.add(clear);
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(label("Fiche étudiant"), BorderLayout.NORTH);
        center.add(fields, BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);
        form.add(center, BorderLayout.CENTER);
        save.addActionListener(e -> save());
        clear.addActionListener(e -> clearForm());
        return form;
    }

    private JPanel buildTable() {
        JPanel surface = Theme.surface();
        JTable table = new JTable(model);
        Theme.styleTable(table);
        table.removeColumn(table.getColumnModel().getColumn(0));
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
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
        search.putClientProperty("JTextField.placeholderText", "Nom, prénom ou matricule");
        JButton delete = Theme.dangerButton("Supprimer");
        JButton refresh = Theme.button("Actualiser", false);
        tools.add(new JLabel("Rechercher")); tools.add(search); tools.add(refresh); tools.add(delete);
        surface.add(tools, BorderLayout.NORTH);
        surface.add(new JScrollPane(table), BorderLayout.CENTER);
        search.addActionListener(e -> refresh());
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
        });
        refresh.addActionListener(e -> refresh());
        delete.addActionListener(e -> deleteSelected());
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
