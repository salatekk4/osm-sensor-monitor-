package ru.miet.osmsensors.view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.BiPredicate;
import javax.swing.*;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;

@SuppressWarnings("serial")
public class GuiView extends JPanel {
    private static final Color HEADER_COLOR = new Color(31, 41, 55);
    private static final Color PRIMARY_COLOR = new Color(37, 99, 235);
    private static final Color SECONDARY_COLOR = new Color(75, 85, 99);
    private static final Color ALARM_COLOR = new Color(220, 38, 38);
    private static final Color STATUS_COLOR = new Color(243, 244, 246);
    private static final Color STATUS_TEXT = new Color(75, 85, 99);
    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font BUTTON_FONT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font STATUS_FONT = new Font("Segoe UI", Font.PLAIN, 13);

    private JFrame frame;
    private final SensorCanvas canvas = new SensorCanvas();
    private final JLabel status = new JLabel(" ");
    private final JComboBox<Integer> count = new JComboBox<>();
    private final JTextField seed = new JTextField("42", 5);
    private final JButton load = new JButton("Загрузить CSV");
    private final JButton save = new JButton("Сохранить CSV");
    private final JButton generate = new JButton("Сгенерировать");
    private final JToggleButton alarm = new JToggleButton("Фильтр аварийных");

    public GuiView(int capacity) {
        super(new BorderLayout());
        for (int choice : new int[] {50, 100, 200, 300}) {
            int capped = Math.min(choice, capacity);
            if (count.getItemCount() == 0 || count.getItemAt(count.getItemCount() - 1) != capped) {
                count.addItem(capped);
            }
        }
        count.setSelectedItem(Math.min(200, capacity));
        seed.setToolTipText("Одинаковый seed даёт одинаковый набор. Пустое поле даёт случайный набор.");

        add(createHeader(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        status.setFont(STATUS_FONT);
        status.setForeground(STATUS_TEXT);
        status.setOpaque(true);
        status.setBackground(STATUS_COLOR);
        status.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        add(status, BorderLayout.SOUTH);

    }

    public void openWindow() {
        frame = new JFrame("OSM Sensor Monitor");
        frame.setSize(1100, 750);
        frame.setMinimumSize(new Dimension(990, 500));
        frame.setContentPane(this);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { canvas.dispose(); }
        });
        frame.setVisible(true);
    }

    public void dispose() {
        if (frame == null) canvas.dispose();
        else frame.dispose();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_COLOR);
        header.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel title = new JLabel("OSM Sensor Monitor");
        title.setFont(TITLE_FONT);
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        addCaption(actions, "Датчиков:");
        actions.add(count);
        addCaption(actions, "Seed:");
        actions.add(seed);
        styleButton(load, PRIMARY_COLOR);
        styleButton(save, PRIMARY_COLOR);
        styleButton(generate, SECONDARY_COLOR);
        styleButton(alarm, SECONDARY_COLOR);
        actions.add(load);
        actions.add(save);
        actions.add(generate);
        actions.add(alarm);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private static void addCaption(JPanel panel, String text) {
        JLabel label = new JLabel(text);
        label.setFont(STATUS_FONT);
        label.setForeground(Color.WHITE);
        panel.add(label);
    }

    private void styleButton(AbstractButton button, Color color) {
        button.setFont(BUTTON_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(button.getBackground().brighter());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                boolean alarmPressed = button instanceof JToggleButton && button.isSelected();
                button.setBackground(alarmPressed ? ALARM_COLOR : color);
            }
        });
    }

    public SensorCanvas canvas() { return canvas; }
    public int requestedCount() { return (Integer) count.getSelectedItem(); }
    public String seed() { return seed.getText().trim(); }
    public boolean alarmOnly() { return alarm.isSelected(); }
    public void onLoad(Runnable action) { load.addActionListener(e -> action.run()); }
    public void onSave(Runnable action) { save.addActionListener(e -> action.run()); }
    public void onGenerate(Runnable action) { generate.addActionListener(e -> action.run()); }
    public void onAlarmFilter(Runnable action) { alarm.addActionListener(e -> action.run()); }

    public void clearFilters() {
        alarm.setSelected(false);
        canvas.clearFilters();
    }

    public void setBusy(boolean busy) {
        for (JComponent component : new JComponent[] {load, save, generate, alarm, count, seed}) {
            component.setEnabled(!busy);
        }
        canvas.setBusy(busy);
        if (frame != null) frame.setDefaultCloseOperation(
                busy ? WindowConstants.DO_NOTHING_ON_CLOSE : WindowConstants.DISPOSE_ON_CLOSE);
    }

    public void showStatus(String text) {
        alarm.setBackground(alarm.isSelected() ? ALARM_COLOR : SECONDARY_COLOR);
        status.setText(text);
        status.setToolTipText(text);
    }

    public void showError(String action, String message) {
        showStatus(action + ": " + message.replace('\n', ' ').trim());
        JOptionPane.showMessageDialog(this, message, action, JOptionPane.ERROR_MESSAGE);
    }

    public boolean confirmDelete(int id) {
        return JOptionPane.showConfirmDialog(this, "Удалить датчик с ID " + id + "?",
                "Удаление датчика", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    public static boolean askLogin(BiPredicate<String, String> check, int attempts) {
        JTextField loginField = new JTextField(16);
        JPasswordField passwordField = new JPasswordField(16);
        loginField.addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent event) {
                SwingUtilities.invokeLater(loginField::requestFocusInWindow);
            }

            @Override
            public void ancestorRemoved(AncestorEvent event) {
            }

            @Override
            public void ancestorMoved(AncestorEvent event) {
            }
        });
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Логин:"));
        form.add(loginField);
        form.add(new JLabel("Пароль:"));
        form.add(passwordField);

        for (int attempt = 1; attempt <= attempts; attempt++) {
            int choice = JOptionPane.showConfirmDialog(null, form, "Вход — OSM Sensor Monitor",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return false;
            }
            char[] password = passwordField.getPassword();
            boolean matches;
            try {
                matches = check.test(loginField.getText().trim(), new String(password));
            } finally {
                java.util.Arrays.fill(password, '\0');
                passwordField.setText("");
            }
            if (matches) {
                return true;
            }
            JOptionPane.showMessageDialog(null,
                    "Неверный логин или пароль. Осталось попыток: " + (attempts - attempt),
                    "Ошибка входа", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

}
