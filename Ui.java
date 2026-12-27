import java.awt.*;
import javax.swing.*;
import javax.swing.table.*;

class Ui {
    static final Color INK = new Color(24, 43, 66);
    static final Color PAPER = new Color(243, 246, 250);
    static final Color GREEN = new Color(0, 111, 94);
    static final Font FONT = new Font("Segoe UI", Font.PLAIN, 15);

    static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(FONT.deriveFont(Font.BOLD, (float) size));
        label.setForeground(color);
        return label;
    }

    static JPanel row(Component... items) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 6));
        panel.setOpaque(false);
        for (Component item : items) panel.add(item);
        return panel;
    }

    static JPanel stack(Component... items) {
        JPanel panel = new JPanel(new GridLayout(items.length, 1, 0, 2));
        panel.setOpaque(false);
        for (Component item : items) panel.add(item);
        return panel;
    }

    static JButton button(String title, Runnable action) {
        JButton button = new JButton(title);
        button.setBackground(GREEN);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(7, 15, 7, 15));
        button.addActionListener(event -> {
            try {
                action.run();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                JOptionPane.showMessageDialog(button, ex.getMessage(), title, JOptionPane.WARNING_MESSAGE);
            }
        });
        return button;
    }

    static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(220, 228, 236));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(201, 237, 229));
        table.setSelectionForeground(INK);
        table.setForeground(INK);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getTableHeader().setFont(FONT.deriveFont(Font.BOLD));
        return table;
    }

    static DefaultTableModel readOnly(String... columns) {
        return new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    static void launch(String title, java.util.function.Supplier<JPanel> create) {
        SwingUtilities.invokeLater(() -> {
            for (String key : new String[]{"Button", "Label", "Table", "TextField", "ComboBox", "Spinner"})
                UIManager.put(key + ".font", FONT);
            UIManager.put("Button.gradient", null);
            try {
                JFrame frame = new JFrame(title);
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                JPanel content = create.get();
                content.setBackground(PAPER);
                content.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
                frame.setContentPane(content);
                frame.setMinimumSize(new Dimension(990, 650));
                frame.setSize(1090, 725);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage(), title, JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
