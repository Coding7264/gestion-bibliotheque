package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.service.LivreService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

final class LivresPanel extends JPanel {
    private final LivreService service;
    private final JTextField titre = new JTextField();
    private final JTextField auteur = new JTextField();
    private final JTextField annee = new JTextField();
    private final JTextField isbn = new JTextField();
    private final JTextField search = new JTextField(22);
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"ID", "Titre", "Auteur", "Année", "ISBN", "Disponibilité"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private int selectedId = -1;

    LivresPanel(LivreService service) {
        this.service = service;
        setLayout(new BorderLayout(0, 18));
        setBackground(Theme.PALE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 28, 30));
        add(Theme.page("Catalogue des livres", "Gérer le fonds documentaire et les disponibilités").getComponent(0), BorderLayout.NORTH);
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
        fields.add(label("Titre")); fields.add(titre);
        fields.add(label("Auteur")); fields.add(auteur);
        fields.add(label("Année de publication")); fields.add(annee);
        fields.add(label("ISBN")); fields.add(isbn);
        JButton save = Theme.button("Enregistrer", true);
        JButton clear = Theme.button("Nouveau / Effacer", false);
        JPanel actions = new JPanel(new GridLayout(1, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(save); actions.add(clear);
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(label("Fiche livre"), BorderLayout.NORTH);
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
                titre.setText(String.valueOf(model.getValueAt(row, 1)));
                auteur.setText(String.valueOf(model.getValueAt(row, 2)));
                annee.setText(String.valueOf(model.getValueAt(row, 3)));
                isbn.setText(String.valueOf(model.getValueAt(row, 4)));
            }
        });
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tools.setOpaque(false);
        search.putClientProperty("JTextField.placeholderText", "Titre ou ISBN");
        JButton delete = Theme.dangerButton("Supprimer");
        JButton refresh = Theme.button("Actualiser", false);
        tools.add(new JLabel("Rechercher")); tools.add(search); tools.add(refresh); tools.add(delete);
        surface.add(tools, BorderLayout.NORTH);
        surface.add(new JScrollPane(table), BorderLayout.CENTER);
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
            int publication = Integer.parseInt(annee.getText().trim());
            Livre book = new Livre(selectedId, titre.getText().trim(), auteur.getText().trim(),
                publication, emptyToNull(isbn.getText()));
            if (selectedId < 0) {
                service.ajouter(book);
                JOptionPane.showMessageDialog(this, "Livre ajouté.", "Confirmation", JOptionPane.INFORMATION_MESSAGE);
            } else {
                service.modifier(book);
                JOptionPane.showMessageDialog(this, "Livre modifié.", "Confirmation", JOptionPane.INFORMATION_MESSAGE);
            }
            clearForm(); refresh();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Saisissez une année valide.", "Saisie invalide", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void deleteSelected() {
        if (selectedId < 0) { JOptionPane.showMessageDialog(this, "Sélectionnez un livre."); return; }
        int answer = JOptionPane.showConfirmDialog(this,
            "Supprimer ce livre ? Un livre lié à un historique d'emprunt ne peut pas être supprimé.",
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
            for (Livre book : service.listerTous()) {
                String text = (book.getTitre() + " " + book.getIsbn()).toLowerCase();
                if (query.isEmpty() || text.contains(query)) {
                    model.addRow(new Object[]{book.getId(), book.getTitre(), book.getAuteur(),
                        book.getAnneePublication(), book.getIsbn() == null ? "" : book.getIsbn(),
                        book.estDisponible() ? "Disponible" : "Emprunté"});
                }
            }
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void clearForm() { selectedId = -1; titre.setText(""); auteur.setText(""); annee.setText(""); isbn.setText(""); }
    private JLabel label(String text) { JLabel label = new JLabel(text); label.setForeground(Theme.MUTED); return label; }
    private String emptyToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
