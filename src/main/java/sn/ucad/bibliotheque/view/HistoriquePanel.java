package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.service.EmpruntService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

final class HistoriquePanel extends JPanel {
    private final EmpruntService service;
    private final DefaultTableModel current = model(false);
    private final DefaultTableModel history = model(false);
    private final DefaultTableModel late = model(true);
    private final DateTimeFormatter date = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    HistoriquePanel(EmpruntService service) {
        this.service = service;
        setLayout(new BorderLayout(0, 18)); setBackground(Theme.PALE);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 28, 30));
        add(Theme.page("Historique & retards", "Suivre les prêts actifs, les retours et les échéances dépassées").getComponent(0), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("En cours", tablePanel(current));
        tabs.addTab("Retournés · Historique", tablePanel(history));
        tabs.addTab("En retard", tablePanel(late));
        JPanel body = new JPanel(new BorderLayout(0, 12)); body.setOpaque(false);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT)); top.setOpaque(false);
        JButton refresh = Theme.button("Actualiser les listes", false); top.add(refresh);
        body.add(top, BorderLayout.NORTH); body.add(tabs, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        refresh.addActionListener(e -> refresh());
        tabs.addChangeListener(e -> refresh());
        refresh();
    }

    private DefaultTableModel model(boolean withLateDays) {
        Object[] columns = withLateDays
            ? new Object[]{"N° Emprunt", "Étudiant", "Livre", "Emprunté le", "Échéance", "Jours de retard"}
            : new Object[]{"N° Emprunt", "Étudiant", "Matricule", "Livre", "Emprunté le", "Retour prévu", "Retour effectif"};
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private JPanel tablePanel(DefaultTableModel model) {
        JPanel surface = Theme.surface();
        JTable table = new JTable(model); Theme.styleTable(table);
        surface.add(new JScrollPane(table), BorderLayout.CENTER);
        return surface;
    }

    private void refresh() {
        try {
            fill(current, service.listerEmpruntsEnCours(), false);
            fill(history, service.consulterHistorique(), false);
            fill(late, service.listerEmpruntsEnRetard(), true);
        } catch (Exception e) { Theme.showError(this, e); }
    }

    private void fill(DefaultTableModel model, List<Emprunt> loans, boolean withLateDays) {
        model.setRowCount(0);
        for (Emprunt loan : loans) {
            String student = loan.getEtudiant().getPrenom() + " " + loan.getEtudiant().getNom();
            if (withLateDays) {
                model.addRow(new Object[]{loan.getId(), student, loan.getLivre().getTitre(),
                    loan.getDateEmprunt().format(date), loan.getDateRetourPrevue().format(date),
                    service.calculerJoursRetard(loan)});
            } else {
                model.addRow(new Object[]{loan.getId(), student, loan.getEtudiant().getMatricule(),
                    loan.getLivre().getTitre(), loan.getDateEmprunt().format(date),
                    loan.getDateRetourPrevue().format(date), loan.getDateRetourEffective() == null
                        ? "—" : loan.getDateRetourEffective().format(date)});
            }
        }
    }
}
