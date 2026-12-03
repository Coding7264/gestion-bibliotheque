package sn.ucad.bibliotheque.view;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import java.awt.*;

final class Theme {
    static final Color NAVY = new Color(20, 35, 65);
    static final Color BLUE = new Color(43, 105, 190);
    static final Color PALE = new Color(242, 246, 252);
    static final Color INK = new Color(35, 48, 68);
    static final Color MUTED = new Color(105, 119, 140);
    static final Color WHITE = Color.WHITE;
    static final Color PRIMARY_BLUE = new Color(0x1E, 0x40, 0xAF);
    private static final Color PRIMARY_HOVER = new Color(0x1D, 0x4E, 0xD8);
    private static final Color PRIMARY_PRESSED = new Color(0x1E, 0x3A, 0x8A);
    private static final Color SECONDARY_HOVER = new Color(0xEF, 0xF4, 0xFF);
    private static final Color SECONDARY_PRESSED = new Color(0xDB, 0xE7, 0xFF);
    private static final Color DANGER = new Color(0xB9, 0x1C, 0x1C);
    private static final Color DANGER_HOVER = new Color(0xDC, 0x26, 0x26);
    private static final Color DANGER_PRESSED = new Color(0x99, 0x1B, 0x1B);
    private static final Color DISABLED_BACKGROUND = new Color(0xE5, 0xE7, 0xEB);
    private static final Color DISABLED_TEXT = new Color(0x4B, 0x55, 0x63);

    private Theme() { }

    static JPanel page(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setBackground(PALE);
        page.setBorder(new EmptyBorder(26, 30, 28, 30));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 25));
        titleLabel.setForeground(INK);
        JLabel subLabel = new JLabel(subtitle);
        subLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subLabel.setForeground(MUTED);
        heading.add(titleLabel);
        heading.add(Box.createVerticalStrut(5));
        heading.add(subLabel);
        page.add(heading, BorderLayout.NORTH);
        return page;
    }

    static JButton button(String label, boolean primary) {
        return new StyledButton(label, primary ? ButtonKind.PRIMARY : ButtonKind.SECONDARY);
    }

    static JButton dangerButton(String label) {
        return new StyledButton(label, ButtonKind.DANGER);
    }

    static JButton navigationButton(String label) {
        return new StyledButton(label, ButtonKind.NAVIGATION);
    }

    static void setNavigationSelected(JButton button, boolean selected) {
        button.putClientProperty("ucad.navigation.selected", selected);
        button.repaint();
    }

    private enum ButtonKind { PRIMARY, SECONDARY, DANGER, NAVIGATION }

    /** Button paints its state colors itself so the platform Look and Feel cannot wash them out. */
    private static final class StyledButton extends JButton {
        private final ButtonKind kind;

        private StyledButton(String label, ButtonKind kind) {
            super(label);
            this.kind = kind;
            setUI(new BasicButtonUI());
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setHorizontalAlignment(SwingConstants.CENTER);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(9, kind == ButtonKind.NAVIGATION ? 13 : 15, 9, 15));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            UIManager.put("Button.disabledText", DISABLED_TEXT);
            getModel().addChangeListener(event -> updateVisualState());
            addPropertyChangeListener("enabled", event -> updateVisualState());
            updateVisualState();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = fillColor();
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            if (kind == ButtonKind.SECONDARY || !isEnabled()) {
                g.setStroke(new BasicStroke(1.3f));
                g.setColor(isEnabled() ? PRIMARY_BLUE : new Color(0xD1, 0xD5, 0xDB));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            }
            g.dispose();
            updateVisualState();
            super.paintComponent(graphics);
        }

        private Color fillColor() {
            if (!isEnabled()) return DISABLED_BACKGROUND;
            ButtonModel model = getModel();
            boolean pressed = model.isPressed() && model.isArmed();
            boolean hovered = model.isRollover();
            return switch (kind) {
                case PRIMARY -> pressed ? PRIMARY_PRESSED : hovered ? PRIMARY_HOVER : PRIMARY_BLUE;
                case SECONDARY -> pressed ? SECONDARY_PRESSED : hovered ? SECONDARY_HOVER : WHITE;
                case DANGER -> pressed ? DANGER_PRESSED : hovered ? DANGER_HOVER : DANGER;
                case NAVIGATION -> pressed ? new Color(21, 39, 68)
                    : hovered ? new Color(51, 75, 116)
                    : Boolean.TRUE.equals(getClientProperty("ucad.navigation.selected"))
                        ? new Color(39, 59, 94) : NAVY;
            };
        }

        private void updateVisualState() {
            Color background = fillColor();
            if (!background.equals(getBackground())) setBackground(background);
            Color color = !isEnabled() ? DISABLED_TEXT
                : kind == ButtonKind.SECONDARY ? PRIMARY_BLUE : WHITE;
            if (!color.equals(getForeground())) setForeground(color);
        }
    }

    static void styleTable(JTable table) {
        table.setRowHeight(32);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.setForeground(INK);
        table.setSelectionBackground(new Color(224, 237, 255));
        table.setSelectionForeground(NAVY);
        table.setGridColor(new Color(232, 237, 244));
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setForeground(MUTED);
        header.setBackground(new Color(248, 250, 253));
        header.setPreferredSize(new Dimension(header.getWidth(), 36));
    }

    static JPanel surface() {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(WHITE);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g.setColor(new Color(229, 235, 243));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 18, 16, 18));
        return panel;
    }

    static void showError(Component parent, Exception error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) message = "Une erreur inattendue est survenue.";
        if (error instanceof java.sql.SQLException
                && message.toLowerCase().contains("unique")) {
            message = "Cette valeur existe déjà. Vérifiez le matricule ou l'ISBN.";
        } else if (error instanceof java.sql.SQLException
                && message.toLowerCase().contains("foreign key")) {
            message = "Cette fiche est liée à des emprunts et ne peut pas être supprimée.";
        }
        JOptionPane.showMessageDialog(parent, message, "Opération impossible",
            JOptionPane.ERROR_MESSAGE);
    }
}
