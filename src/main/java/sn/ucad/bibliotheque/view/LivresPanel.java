package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.service.LivreService;
import sn.ucad.bibliotheque.service.SessionContext;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

final class LivresPanel extends JPanel {
    private final LivreService service;
    private final JTextField titre = new JTextField();
    private final JTextField auteur = new JTextField();
    private final JTextField annee = new JTextField();
    private final JTextField isbn = new JTextField();
    private final JComboBox<String> categorie =
        new JComboBox<>(LivreService.CATEGORIES.toArray(String[]::new));
    private final JTextField maisonEdition = new JTextField();
    private final JTextField quantiteTotale = new JTextField();
    private final JTextField quantiteDisponible = new JTextField();
    private final JTextField search = new JTextField(22);
    private final boolean administrateur = "ADMIN".equals(SessionContext.role());
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"ID", "Titre", "Auteur", "Année", "ISBN", "Catégorie",
            "Maison d'édition", "Quantité totale", "Quantité disponible", "Stock", "Disponibilité"}, 0) {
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
        form.setPreferredSize(new Dimension(350, 0));
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        String[] labels = {
            "Titre du livre",
            "Auteur",
            "ISBN",
            "Catégorie",
            "Maison d'édition (facultative)",
            "Année de publication",
            "Quantité totale",
            "Quantité disponible"
        };
        JComponent[] inputs = {
            titre, auteur, isbn, categorie, maisonEdition, annee, quantiteTotale, quantiteDisponible
        };
        for (int i = 0; i < inputs.length; i++) {
            inputs[i].setPreferredSize(new Dimension(260, 38));
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = i;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.insets = new Insets(0, 0, 12, 0);
            fields.add(formField(labels[i], inputs[i]), constraints);
        }
        GridBagConstraints spacer = new GridBagConstraints();
        spacer.gridx = 0;
        spacer.gridy = inputs.length;
        spacer.weighty = 1;
        spacer.fill = GridBagConstraints.BOTH;
        fields.add(Box.createGlue(), spacer);

        JScrollPane fieldsScroll = new JScrollPane(fields,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        fieldsScroll.setBorder(BorderFactory.createEmptyBorder());
        fieldsScroll.setOpaque(false);
        fieldsScroll.getViewport().setOpaque(false);

        JButton save = Theme.button("Enregistrer le livre", true);
        JButton clear = Theme.button("Annuler", false);
        JPanel actions = new JPanel(new GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        actions.add(save);
        actions.add(clear);
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        JLabel title = label("Fiche livre");
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        title.setForeground(Theme.INK);
        center.add(title, BorderLayout.NORTH);
        center.add(fieldsScroll, BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);
        form.add(center, BorderLayout.CENTER);
        save.addActionListener(e -> save());
        clear.addActionListener(e -> clearForm());
        return form;
    }

    private JPanel formField(String caption, JComponent input) {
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
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(36);
        hideColumn(table, "ID");
        hideColumn(table, "Année");
        hideColumn(table, "Maison d'édition");
        hideColumn(table, "Quantité totale");
        hideColumn(table, "Quantité disponible");
        setColumnWidth(table, "Titre", 190);
        setColumnWidth(table, "Auteur", 130);
        setColumnWidth(table, "ISBN", 140);
        setColumnWidth(table, "Catégorie", 165);
        setColumnWidth(table, "Stock", 90);
        setColumnWidth(table, "Disponibilité", 110);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (administrateur && !event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int row = table.convertRowIndexToModel(table.getSelectedRow());
                selectedId = (int) model.getValueAt(row, 0);
                titre.setText(String.valueOf(model.getValueAt(row, 1)));
                auteur.setText(String.valueOf(model.getValueAt(row, 2)));
                annee.setText(String.valueOf(model.getValueAt(row, 3)));
                isbn.setText(String.valueOf(model.getValueAt(row, 4)));
                categorie.setSelectedItem(model.getValueAt(row, 5));
                maisonEdition.setText(String.valueOf(model.getValueAt(row, 6)));
                quantiteTotale.setText(String.valueOf(model.getValueAt(row, 7)));
                quantiteDisponible.setText(String.valueOf(model.getValueAt(row, 8)));
            }
        });
        JPanel searchControls = new JPanel(new BorderLayout(8, 0));
        searchControls.setOpaque(false);
        search.setPreferredSize(new Dimension(220, 36));
        search.putClientProperty("JTextField.placeholderText", "Titre ou ISBN");
        JButton delete = Theme.dangerButton("Supprimer");
        JButton refresh = Theme.button("Actualiser", false);
        searchControls.add(new JLabel("Rechercher"), BorderLayout.WEST);
        searchControls.add(search, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(refresh);
        if (administrateur) actions.add(delete);
        JPanel tools = new JPanel(new BorderLayout(8, 0));
        tools.setOpaque(false);
        tools.add(searchControls, BorderLayout.CENTER);
        if (administrateur) tools.add(actions, BorderLayout.EAST);
        surface.add(tools, BorderLayout.NORTH);
        surface.add(new JScrollPane(table), BorderLayout.CENTER);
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
        int publicationYear;
        int total;
        int available;
        try {
            publicationYear = Integer.parseInt(annee.getText().trim());
        } catch (NumberFormatException e) {
            showValidationError("L'année de publication doit être un nombre entier.");
            annee.requestFocusInWindow();
            return;
        }
        try {
            total = Integer.parseInt(quantiteTotale.getText().trim());
        } catch (NumberFormatException e) {
            showValidationError("La quantité totale doit être un nombre entier positif.");
            quantiteTotale.requestFocusInWindow();
            return;
        }
        try {
            available = Integer.parseInt(quantiteDisponible.getText().trim());
        } catch (NumberFormatException e) {
            showValidationError("La quantité disponible doit être un entier positif ou nul.");
            quantiteDisponible.requestFocusInWindow();
            return;
        }

        Livre book = new Livre(
            selectedId,
            titre.getText().trim(),
            auteur.getText().trim(),
            publicationYear,
            isbn.getText().trim(),
            (String) categorie.getSelectedItem(),
            emptyToNull(maisonEdition.getText()),
            total,
            available
        );
        try {
            if (selectedId < 0) {
                service.ajouter(book);
                JOptionPane.showMessageDialog(this, "Livre ajouté au catalogue.", "Confirmation",
                    JOptionPane.INFORMATION_MESSAGE);
            } else {
                service.modifier(book);
                JOptionPane.showMessageDialog(this, "Livre modifié.", "Confirmation", JOptionPane.INFORMATION_MESSAGE);
            }
            clearForm(); refresh();
        } catch (IllegalArgumentException e) {
            showValidationError(e.getMessage());
        } catch (Exception e) {
            Theme.showError(this, e);
        }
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

    void refresh() {
        if (model == null) return;
        try {
            String query = search.getText().trim().toLowerCase();
            model.setRowCount(0);
            for (Livre book : service.listerTous()) {
                String text = (book.getTitre() + " " + book.getAuteur() + " " + book.getIsbn()
                    + " " + book.getCategorie() + " " + book.getMaisonEdition()).toLowerCase();
                if (query.isEmpty() || text.contains(query)) {
                    model.addRow(new Object[] {
                        book.getId(),
                        book.getTitre(),
                        book.getAuteur(),
                        book.getAnneePublication(),
                        book.getIsbn() == null ? "" : book.getIsbn(),
                        book.getCategorie(),
                        book.getMaisonEdition() == null ? "" : book.getMaisonEdition(),
                        book.getQuantiteTotale(),
                        book.getQuantiteDisponible(),
                        book.getQuantiteDisponible() + " / " + book.getQuantiteTotale(),
                        book.estDisponible() ? "Disponible" : "Emprunté"
                    });
                }
            }
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void clearForm() {
        selectedId = -1;
        titre.setText("");
        auteur.setText("");
        annee.setText("");
        isbn.setText("");
        categorie.setSelectedIndex(0);
        maisonEdition.setText("");
        quantiteTotale.setText("");
        quantiteDisponible.setText("");
    }

    private void showValidationError(String message) {
        JOptionPane.showMessageDialog(this, message, "Saisie invalide", JOptionPane.WARNING_MESSAGE);
    }

    private void hideColumn(JTable table, String columnName) {
        table.removeColumn(table.getColumn(columnName));
    }

    private void setColumnWidth(JTable table, String columnName, int width) {
        table.getColumn(columnName).setPreferredWidth(width);
        table.getColumn(columnName).setWidth(width);
    }

    private JLabel label(String text) { JLabel label = new JLabel(text); label.setForeground(Theme.MUTED); return label; }
    private String emptyToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
