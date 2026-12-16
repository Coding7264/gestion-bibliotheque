package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.service.EmpruntService;
import sn.ucad.bibliotheque.service.EtudiantService;
import sn.ucad.bibliotheque.service.LivreService;
import sn.ucad.bibliotheque.service.SessionContext;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

final class DashboardPanel extends JPanel {
    private final EtudiantService etudiants;
    private final LivreService livres;
    private final EmpruntService emprunts;
    private final DefaultTableModel recentModel = new DefaultTableModel(
        new Object[]{"N° Emprunt", "Étudiant", "Livre", "Date d'emprunt", "Retour prévu", "Statut"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel studentsCount = new JLabel("—");
    private final JLabel booksCount = new JLabel("—");
    private final JLabel loansCount = new JLabel("—");
    private final JLabel lateCount = new JLabel("—");

    DashboardPanel(EtudiantService etudiants, LivreService livres,
                   EmpruntService emprunts, Consumer<String> navigate) {
        SessionContext.requireAuthenticated();
        this.etudiants = etudiants;
        this.livres = livres;
        this.emprunts = emprunts;
        setLayout(new BorderLayout(0, 20));
        setBackground(Theme.PALE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 28, 30));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        JLabel welcome = new JLabel("Tableau de bord");
        welcome.setFont(new Font("SansSerif", Font.BOLD, 25));
        welcome.setForeground(Theme.INK);
        JLabel subtitle = new JLabel("Vue d'ensemble de la bibliothèque universitaire");
        subtitle.setForeground(Theme.MUTED);
        title.add(welcome);
        title.add(Box.createVerticalStrut(5));
        title.add(subtitle);
        JButton refresh = Theme.button("Actualiser", false);
        refresh.addActionListener(e -> refreshData());
        top.add(title, BorderLayout.WEST);
        top.add(refresh, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setOpaque(false);
        JPanel stats = new JPanel(new GridLayout(1, 4, 14, 0));
        stats.setOpaque(false);
        stats.add(stat("Étudiants inscrits", studentsCount, new Color(67, 120, 198)));
        stats.add(stat("Livres au catalogue", booksCount, new Color(38, 155, 135)));
        stats.add(stat("Emprunts en cours", loansCount, new Color(226, 157, 56)));
        stats.add(stat("Retards", lateCount, new Color(205, 77, 77)));
        content.add(stats, BorderLayout.NORTH);

        JPanel lower = new JPanel(new BorderLayout(0, 13));
        lower.setOpaque(false);
        JPanel recent = Theme.surface();
        recent.add(sectionTitle("Derniers emprunts"), BorderLayout.NORTH);
        JTable table = new JTable(recentModel);
        Theme.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        recent.add(scroll, BorderLayout.CENTER);
        lower.add(recent, BorderLayout.CENTER);

        JPanel shortcuts = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        shortcuts.setOpaque(false);
        shortcuts.add(sectionTitle("Accès rapide"));
        for (String[] item : new String[][]{{"Nouvel emprunt", "emprunts"},
                {"Ajouter un étudiant", "etudiants"}, {"Ajouter un livre", "livres"},
                {"Enregistrer un retour", "retours"}}) {
            JButton button = Theme.button(item[0], true);
            button.addActionListener(e -> navigate.accept(item[1]));
            shortcuts.add(button);
        }
        lower.add(shortcuts, BorderLayout.SOUTH);
        content.add(lower, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        refreshData();
    }

    void refreshData() {
        try {
            studentsCount.setText(String.valueOf(etudiants.listerTous().size()));
            booksCount.setText(String.valueOf(livres.listerTous().size()));
            loansCount.setText(String.valueOf(emprunts.listerEmpruntsEnCours().size()));
            lateCount.setText(String.valueOf(emprunts.listerEmpruntsEnRetard().size()));
            recentModel.setRowCount(0);
            var all = emprunts.listerTousLesEmprunts();
            DateTimeFormatter date = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            for (int i = 0; i < Math.min(8, all.size()); i++) {
                Emprunt loan = all.get(i);
                recentModel.addRow(new Object[]{
                    loan.getId(),
                    loan.getEtudiant().getPrenom() + " " + loan.getEtudiant().getNom(),
                    loan.getLivre().getTitre(), loan.getDateEmprunt().format(date),
                    loan.getDateRetourPrevue().format(date),
                    loan.getDateRetourEffective() == null ? "En cours" : "Retourné"});
            }
        } catch (Exception e) {
            Theme.showError(this, e);
        }
    }

    private JPanel stat(String caption, JLabel value, Color accent) {
        JPanel card = Theme.surface();
        card.setLayout(new BorderLayout(0, 12));
        JLabel label = new JLabel(caption);
        label.setFont(new Font("SansSerif", Font.PLAIN, 13));
        label.setForeground(Theme.MUTED);
        value.setFont(new Font("SansSerif", Font.BOLD, 30));
        value.setForeground(accent);
        card.add(label, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 15));
        label.setForeground(Theme.INK);
        return label;
    }
}
