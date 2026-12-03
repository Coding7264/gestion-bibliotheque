package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.service.EmpruntService;
import sn.ucad.bibliotheque.service.EtudiantService;
import sn.ucad.bibliotheque.service.LivreService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;

final class EmpruntsPanel extends JPanel {
    private final EtudiantService etudiants;
    private final LivreService livres;
    private final EmpruntService emprunts;
    private final JComboBox<Etudiant> studentChoice = new JComboBox<>();
    private final JComboBox<Livre> bookChoice = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"N° Emprunt", "Étudiant", "Livre", "Emprunté le", "Retour prévu"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final DateTimeFormatter date = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    EmpruntsPanel(EtudiantService etudiants, LivreService livres, EmpruntService emprunts) {
        this.etudiants = etudiants; this.livres = livres; this.emprunts = emprunts;
        setLayout(new BorderLayout(0, 18)); setBackground(Theme.PALE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 28, 30));
        add(Theme.page("Nouveau prêt", "Le livre est réservé pour 14 jours à l'enregistrement").getComponent(0), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(0, 18)); body.setOpaque(false);
        body.add(buildForm(), BorderLayout.NORTH); body.add(buildCurrentTable(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        studentChoice.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Etudiant student) setText(student.getPrenom() + " " + student.getNom()
                    + " · " + student.getMatricule());
                return this;
            }
        });
        bookChoice.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof Livre book) setText(book.getTitre() + " · " + book.getIsbn());
                return this;
            }
        });
        refresh();
    }

    private JPanel buildForm() {
        JPanel panel = Theme.surface();
        JPanel row = new JPanel(new GridLayout(1, 5, 12, 0)); row.setOpaque(false);
        row.add(field("Étudiant", studentChoice)); row.add(field("Livre disponible", bookChoice));
        JLabel duration = new JLabel("Durée : 14 jours"); duration.setForeground(Theme.MUTED);
        row.add(field("Échéance", duration));
        JButton save = Theme.button("Enregistrer l'emprunt", true);
        JButton refresh = Theme.button("Actualiser", false);
        row.add(field(" ", save)); row.add(field(" ", refresh));
        panel.add(row, BorderLayout.CENTER);
        save.addActionListener(e -> borrow()); refresh.addActionListener(e -> refresh());
        return panel;
    }

    private JPanel buildCurrentTable() {
        JPanel surface = Theme.surface();
        JLabel title = new JLabel("Emprunts en cours");
        title.setFont(new Font("SansSerif", Font.BOLD, 15)); title.setForeground(Theme.INK);
        surface.add(title, BorderLayout.NORTH);
        JTable table = new JTable(model); Theme.styleTable(table);
        surface.add(new JScrollPane(table), BorderLayout.CENTER);
        return surface;
    }

    private JPanel field(String label, Component component) {
        JPanel panel = new JPanel(new BorderLayout(0, 7)); panel.setOpaque(false);
        JLabel caption = new JLabel(label); caption.setForeground(Theme.MUTED);
        panel.add(caption, BorderLayout.NORTH); panel.add(component, BorderLayout.CENTER);
        return panel;
    }

    private void borrow() {
        Etudiant student = (Etudiant) studentChoice.getSelectedItem();
        Livre book = (Livre) bookChoice.getSelectedItem();
        if (student == null || book == null) {
            JOptionPane.showMessageDialog(this, "Ajoutez d'abord un étudiant et un livre disponible.",
                "Informations manquantes", JOptionPane.WARNING_MESSAGE); return;
        }
        try {
            Emprunt loan = emprunts.enregistrerEmprunt(student.getId(), book.getId());
            JOptionPane.showMessageDialog(this, "Emprunt enregistré jusqu'au "
                + loan.getDateRetourPrevue().format(date) + ".", "Confirmation", JOptionPane.INFORMATION_MESSAGE);
            refresh();
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void refresh() {
        try {
            studentChoice.removeAllItems();
            for (Etudiant student : etudiants.listerTous()) studentChoice.addItem(student);
            bookChoice.removeAllItems();
            for (Livre book : livres.listerTous()) if (book.estDisponible()) bookChoice.addItem(book);
            model.setRowCount(0);
            for (Emprunt loan : emprunts.listerEmpruntsEnCours()) {
                model.addRow(new Object[]{loan.getId(), loan.getEtudiant().getPrenom() + " " + loan.getEtudiant().getNom(),
                    loan.getLivre().getTitre(), loan.getDateEmprunt().format(date), loan.getDateRetourPrevue().format(date)});
            }
        } catch (Exception e) { Theme.showError(this, e); }
    }
}
