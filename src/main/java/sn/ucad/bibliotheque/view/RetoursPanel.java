package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.service.EmpruntService;

import javax.swing.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;

final class RetoursPanel extends JPanel {
    private final EmpruntService service;
    private final Runnable onStockChanged;
    private final JTextField idField = new JTextField(12);
    private final JLabel details = new JLabel("Recherchez un emprunt pour afficher ses informations.");
    private final JButton returnButton = Theme.button("Enregistrer le retour", true);
    private Emprunt selected;
    private final DateTimeFormatter date = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    RetoursPanel(EmpruntService service) {
        this(service, () -> { });
    }

    RetoursPanel(EmpruntService service, Runnable onStockChanged) {
        this.service = service;
        this.onStockChanged = onStockChanged;
        setLayout(new BorderLayout(0, 18)); setBackground(Theme.PALE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 28, 30));
        add(Theme.page("Enregistrer un retour", "Retrouver un prêt et clôturer son emprunt").getComponent(0), BorderLayout.NORTH);
        JPanel body = new JPanel(new GridBagLayout()); body.setOpaque(false);
        JPanel card = Theme.surface(); card.setPreferredSize(new Dimension(680, 300));
        JPanel inside = new JPanel(new BorderLayout(0, 22)); inside.setOpaque(false);
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0)); search.setOpaque(false);
        search.add(new JLabel("N° d'emprunt")); search.add(idField);
        JButton find = Theme.button("Rechercher", false); search.add(find);
        details.setFont(new Font("SansSerif", Font.PLAIN, 15)); details.setForeground(Theme.INK);
        returnButton.setEnabled(false);
        inside.add(search, BorderLayout.NORTH); inside.add(details, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT)); bottom.setOpaque(false); bottom.add(returnButton);
        inside.add(bottom, BorderLayout.SOUTH); card.add(inside, BorderLayout.CENTER);
        body.add(card); add(body, BorderLayout.CENTER);
        find.addActionListener(e -> findLoan());
        idField.addActionListener(e -> findLoan());
        returnButton.addActionListener(e -> returnLoan());
    }

    private void findLoan() {
        selected = null;
        returnButton.setEnabled(false);
        String searchedNumber = idField.getText().trim();
        if (searchedNumber.isEmpty()) {
            details.setText("Saisissez un numéro d'emprunt.");
            return;
        }
        try {
            int id = Integer.parseInt(searchedNumber);
            if (id <= 0) {
                details.setText("Le numéro d'emprunt doit être un entier positif.");
                return;
            }
            selected = service.rechercherEmprunt(id);
            if (selected == null) {
                details.setText("Aucun emprunt trouvé pour le numéro " + id + ".");
                return;
            }
            boolean active = selected.getDateRetourEffective() == null;
            details.setText("<html><b>N° Emprunt :</b> " + selected.getId()
                + "<br><br><b>Étudiant :</b> " + selected.getEtudiant().getPrenom() + " "
                + selected.getEtudiant().getNom() + "<br><br><b>Livre :</b> " + selected.getLivre().getTitre()
                + "<br><br><b>Date d'emprunt :</b> " + selected.getDateEmprunt().format(date)
                + "<br><br><b>Retour prévu :</b> " + selected.getDateRetourPrevue().format(date)
                + "<br><br><b>Statut :</b> "
                + (active ? "En cours" : "Cet emprunt a déjà été retourné ("
                    + selected.getDateRetourEffective().format(date) + ")") + "</html>");
            returnButton.setEnabled(active);
        } catch (NumberFormatException e) {
            details.setText("Le numéro d'emprunt doit être numérique.");
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void returnLoan() {
        if (selected == null || selected.getDateRetourEffective() != null) return;
        try {
            service.enregistrerRetour(selected.getId());
            onStockChanged.run();
            JOptionPane.showMessageDialog(this, "Retour enregistré. Le livre est de nouveau disponible.",
                "Confirmation", JOptionPane.INFORMATION_MESSAGE);
            findLoan();
        } catch (Exception e) { Theme.showError(this, e); }
    }
}
