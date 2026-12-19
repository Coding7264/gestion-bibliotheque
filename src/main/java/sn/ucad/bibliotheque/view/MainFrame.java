package sn.ucad.bibliotheque.view;

import sn.ucad.bibliotheque.service.EmpruntService;
import sn.ucad.bibliotheque.service.EtudiantService;
import sn.ucad.bibliotheque.service.LivreService;
import sn.ucad.bibliotheque.service.AuthService;
import sn.ucad.bibliotheque.service.SessionContext;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Fenêtre principale et navigation de l'application. */
public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JButton> navigation = new LinkedHashMap<>();
    private final DashboardPanel dashboard;
    private final LivresPanel livresPanel;
    private final EmpruntsPanel empruntsPanel;
    private final boolean administrateur;

    public MainFrame() {
        super("Bibliothèque UCAD | Gestion");
        SessionContext.requireAuthenticated();
        administrateur = "ADMIN".equals(SessionContext.role());
        EtudiantService etudiantService = new EtudiantService();
        LivreService livreService = new LivreService();
        EmpruntService empruntService = new EmpruntService();
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        // S'adapte à l'écran : le bas du menu (Mot de passe, Déconnexion) doit rester visible
        Rectangle ecran = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(1100, ecran.width), Math.min(720, ecran.height)));
        setSize(Math.min(1320, ecran.width), Math.min(850, ecran.height));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        dashboard = new DashboardPanel(etudiantService, livreService, empruntService, this::showPage);
        livresPanel = new LivresPanel(livreService);
        empruntsPanel = new EmpruntsPanel(
            etudiantService, livreService, empruntService, livresPanel::refresh);
        content.setBackground(Theme.PALE);
        content.add(dashboard, "dashboard");
        content.add(new EtudiantsPanel(etudiantService), "etudiants");
        content.add(livresPanel, "livres");
        content.add(empruntsPanel, "emprunts");
        content.add(new RetoursPanel(empruntService, livresPanel::refresh), "retours");
        content.add(new HistoriquePanel(empruntService), "historique");
        if (administrateur) {
            content.add(new GestionUtilisateursPanel(), "utilisateurs");
        }
        add(buildSidebar(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        showPage("dashboard");
    }

    private JComponent buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.NAVY);
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 14, 18, 14));
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        JLabel mark = new JLabel("B", SwingConstants.CENTER);
        mark.setOpaque(true);
        mark.setBackground(Theme.BLUE);
        mark.setForeground(Color.WHITE);
        mark.setFont(new Font("SansSerif", Font.BOLD, 22));
        mark.setPreferredSize(new Dimension(42, 42));
        JLabel name = new JLabel("BIBLIOTHÈQUE");
        name.setForeground(Color.WHITE);
        name.setFont(new Font("SansSerif", Font.BOLD, 14));
        JLabel sub = new JLabel("UNIVERSITAIRE UCAD");
        sub.setForeground(new Color(175, 191, 214));
        sub.setFont(new Font("SansSerif", Font.PLAIN, 10));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(name);
        text.add(Box.createVerticalStrut(4));
        text.add(sub);
        brand.add(mark, BorderLayout.WEST);
        brand.add(text, BorderLayout.CENTER);

        JPanel links = new JPanel();
        links.setOpaque(false);
        links.setLayout(new BoxLayout(links, BoxLayout.Y_AXIS));
        links.setBorder(BorderFactory.createEmptyBorder(38, 0, 0, 0));
        addNav(links, "dashboard", "⌂   Tableau de bord");
        addNav(links, "etudiants", "♙   Étudiants");
        addNav(links, "livres", "▤   Livres");
        addNav(links, "emprunts", "⇄   Emprunts");
        addNav(links, "retours", "↩   Retours");
        addNav(links, "historique", "◷   Historique & retards");
        if (administrateur) {
            addNav(links, "utilisateurs", "♙   Utilisateurs");
        }
        JLabel footer = new JLabel("Gestion de bibliothèque · UCAD", SwingConstants.CENTER);
        footer.setForeground(new Color(175, 191, 214));
        footer.setFont(new Font("SansSerif", Font.PLAIN, 10));
        JPanel sidebarBottom = new JPanel();
        sidebarBottom.setOpaque(false);
        sidebarBottom.setLayout(new BoxLayout(sidebarBottom, BoxLayout.Y_AXIS));
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        JButton motDePasse = Theme.navigationButton("✎   Mot de passe");
        motDePasse.setHorizontalAlignment(SwingConstants.LEFT);
        motDePasse.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        motDePasse.setAlignmentX(Component.CENTER_ALIGNMENT);
        motDePasse.addActionListener(e -> MotDePasseDialog.demander(this, new AuthService(), false));
        JButton logout = Theme.dangerButton("↪   Déconnexion");
        logout.setAlignmentX(Component.CENTER_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        logout.addActionListener(e -> logout());
        sidebarBottom.add(footer);
        sidebarBottom.add(Box.createVerticalStrut(12));
        sidebarBottom.add(motDePasse);
        sidebarBottom.add(Box.createVerticalStrut(7));
        sidebarBottom.add(logout);
        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(links, BorderLayout.CENTER);
        sidebar.add(sidebarBottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNav(JPanel parent, String page, String label) {
        JButton button = Theme.navigationButton(label);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        button.setPreferredSize(new Dimension(198, 44));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> showPage(page));
        navigation.put(page, button);
        parent.add(button);
        parent.add(Box.createVerticalStrut(7));
    }

    private void showPage(String page) {
        if (!navigation.containsKey(page) || (!administrateur && "utilisateurs".equals(page))) {
            throw new SecurityException("Cette fonctionnalité n'est pas autorisée.");
        }
        cards.show(content, page);
        navigation.forEach((key, button) -> {
            boolean selected = key.equals(page);
            Theme.setNavigationSelected(button, selected);
        });
        if ("dashboard".equals(page)) dashboard.refreshData();
        if ("livres".equals(page)) livresPanel.refresh();
        if ("emprunts".equals(page)) empruntsPanel.refresh();
    }

    private void logout() {
        dispose();
        new AuthService().deconnecter();
        LoginDialog login = new LoginDialog();
        login.setVisible(true);
        if (login.getRole() != null) new MainFrame().setVisible(true);
    }
}
