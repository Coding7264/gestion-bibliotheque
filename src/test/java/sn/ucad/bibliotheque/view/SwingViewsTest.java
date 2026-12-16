package sn.ucad.bibliotheque.view;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import sn.ucad.bibliotheque.service.EmpruntService;
import sn.ucad.bibliotheque.service.EtudiantService;
import sn.ucad.bibliotheque.service.LivreService;
import sn.ucad.bibliotheque.dao.EmpruntDAO;
import sn.ucad.bibliotheque.model.Emprunt;
import sn.ucad.bibliotheque.model.Etudiant;
import sn.ucad.bibliotheque.model.Livre;
import sn.ucad.bibliotheque.service.SessionContext;
import sn.ucad.bibliotheque.service.TestSessions;
import sn.ucad.bibliotheque.util.DatabaseTestExtension;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(DatabaseTestExtension.class)
class SwingViewsTest {
    @Test
    void construitLaFenetrePrincipalePourUnBibliothecaire() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        TestSessions.connecterBibliothecaire();

        MainFrame frame = new MainFrame();
        try {
            assertNotNull(field(frame, "dashboard", DashboardPanel.class));
            assertNotNull(field(frame, "empruntsPanel", EmpruntsPanel.class));
            assertEquals(SessionContext.BIBLIOTHECAIRE, SessionContext.role());
            assertEquals(6, field(frame, "content", JPanel.class).getComponentCount());
        } finally {
            frame.dispose();
        }
    }

    @Test
    void construitLesPanneauxEtLeTableauDeBord() throws Exception {
        EtudiantService students = new EtudiantService();
        LivreService books = new LivreService();
        EmpruntService loans = new EmpruntService();

        DashboardPanel dashboard = new DashboardPanel(students, books, loans, page -> { });
        JPanel studentPanel = new EtudiantsPanel(students);
        JPanel bookPanel = new LivresPanel(books);
        JPanel loanPanel = new EmpruntsPanel(students, books, loans);
        JPanel returnPanel = new RetoursPanel(loans);
        JPanel historyPanel = new HistoriquePanel(loans);

        assertTrue(dashboard.getComponentCount() > 0);
        assertTrue(studentPanel.getComponentCount() > 0);
        assertTrue(bookPanel.getComponentCount() > 0);
        assertTrue(loanPanel.getComponentCount() > 0);
        assertTrue(returnPanel.getComponentCount() > 0);
        assertTrue(historyPanel.getComponentCount() > 0);
    }

    @Test
    void boutonsGardentUnContrasteLisibleDansTousLesEtats() {
        JButton primary = Theme.button("Enregistrer", true);
        assertEquals(Theme.PRIMARY_BLUE, primary.getBackground());
        assertEquals(Color.WHITE, primary.getForeground());
        primary.getModel().setRollover(true);
        assertEquals(new Color(0x1D, 0x4E, 0xD8), primary.getBackground());
        primary.getModel().setArmed(true);
        primary.getModel().setPressed(true);
        assertEquals(new Color(0x1E, 0x3A, 0x8A), primary.getBackground());
        assertFill(primary, new Color(0x1E, 0x3A, 0x8A));

        JButton secondary = Theme.button("Actualiser", false);
        assertEquals(Color.WHITE, secondary.getBackground());
        assertEquals(Theme.PRIMARY_BLUE, secondary.getForeground());
        assertFill(secondary, Color.WHITE);

        JButton danger = Theme.dangerButton("Supprimer");
        assertEquals(new Color(0xB9, 0x1C, 0x1C), danger.getBackground());
        assertEquals(Color.WHITE, danger.getForeground());
        assertFill(danger, new Color(0xB9, 0x1C, 0x1C));

        primary.setEnabled(false);
        assertEquals(new Color(0xE5, 0xE7, 0xEB), primary.getBackground());
        assertEquals(new Color(0x4B, 0x55, 0x63), primary.getForeground());
        assertFill(primary, new Color(0xE5, 0xE7, 0xEB));

        JButton navigation = Theme.navigationButton("");
        Theme.setNavigationSelected(navigation, true);
        assertFill(navigation, new Color(39, 59, 94));
    }

    @Test
    void catalogueLivresAfficheCategorieStockEtDisponibilite() throws Exception {
        LivreService books = new LivreService();
        books.ajouter(new Livre(0, "Bases de données", "Auteur test", 2024,
            "ISBN-" + UUID.randomUUID(), "Informatique", "Presses UCAD", 4, 2));

        LivresPanel panel = new LivresPanel(books);
        JTable table = findTables(panel).get(0);

        assertEquals("Catégorie", table.getColumnName(3));
        assertEquals("Stock", table.getColumnName(4));
        assertEquals("Disponibilité", table.getColumnName(5));
        assertEquals("Informatique", table.getValueAt(0, 3));
        assertEquals("2 / 4", table.getValueAt(0, 4));
    }

    @Test
    void numeroReelEstVisibleEtRechercheDeRetourControleLesEtats() throws Exception {
        EtudiantService students = new EtudiantService();
        LivreService books = new LivreService();
        EmpruntService loans = new EmpruntService();
        String unique = UUID.randomUUID().toString();
        students.ajouter(new Etudiant(0, "Diallo", "Awa", null, "ETU-" + unique));
        books.ajouter(new Livre(0, "Java Swing", "Auteur test", 2024, "ISBN-" + unique));
        Etudiant student = students.listerTous().get(0);
        Livre book = books.listerTous().get(0);
        Emprunt loan = loans.enregistrerEmprunt(student.getId(), book.getId());
        assertEquals(loan.getId(), new EmpruntDAO().rechercherParId(loan.getId()).getId());

        EmpruntsPanel loansPanel = new EmpruntsPanel(students, books, loans);
        JTable loansTable = findTables(loansPanel).get(0);
        assertEquals("N° Emprunt", loansTable.getColumnName(0));
        assertEquals(loan.getId(), loansTable.getValueAt(0, 0));

        DashboardPanel dashboard = new DashboardPanel(students, books, loans, page -> { });
        JTable recentTable = findTables(dashboard).get(0);
        assertEquals("N° Emprunt", recentTable.getColumnName(0));
        assertEquals(loan.getId(), recentTable.getValueAt(0, 0));

        HistoriquePanel history = new HistoriquePanel(loans);
        for (JTable table : findTables(history)) {
            assertEquals("N° Emprunt", table.getColumnName(0));
        }
        assertEquals(loan.getId(), findTables(history).get(0).getValueAt(0, 0));

        RetoursPanel returns = new RetoursPanel(loans);
        JTextField idField = field(returns, "idField", JTextField.class);
        JButton returnButton = field(returns, "returnButton", JButton.class);
        JLabel details = field(returns, "details", JLabel.class);
        idField.setText(String.valueOf(loan.getId()));
        idField.postActionEvent();
        assertTrue(returnButton.isEnabled());
        assertTrue(details.getText().contains("N° Emprunt :</b> " + loan.getId()));
        assertTrue(details.getText().contains("Awa Diallo"));
        assertTrue(details.getText().contains("Java Swing"));
        DateTimeFormatter date = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        assertTrue(details.getText().contains(loan.getDateEmprunt().format(date)));
        assertTrue(details.getText().contains(loan.getDateRetourPrevue().format(date)));

        loans.enregistrerRetour(loan.getId());
        idField.postActionEvent();
        assertFalse(returnButton.isEnabled());
        assertTrue(details.getText().contains("Cet emprunt a déjà été retourné"));

        idField.setText(String.valueOf(Integer.MAX_VALUE));
        idField.postActionEvent();
        assertFalse(returnButton.isEnabled());
        assertTrue(details.getText().contains("Aucun emprunt trouvé"));
    }

    private List<JTable> findTables(Component component) {
        List<JTable> tables = new ArrayList<>();
        collectTables(component, tables);
        return tables;
    }

    private void collectTables(Component component, List<JTable> tables) {
        if (component instanceof JTable table) tables.add(table);
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) collectTables(child, tables);
        }
    }

    private <T> T field(Object instance, String name, Class<T> type) throws Exception {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(instance));
    }

    private void assertFill(JButton button, Color expected) {
        button.setSize(180, 44);
        BufferedImage image = new BufferedImage(180, 44, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.MAGENTA);
        graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
        button.paint(graphics);
        graphics.dispose();
        assertEquals(expected.getRGB(), image.getRGB(18, 22));
    }
}
