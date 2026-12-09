package ru.miet.osmsensors.controller;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.GridLayout;
import java.awt.KeyboardFocusManager;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Arrays;
import java.util.Random;
import java.util.function.BiPredicate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JCheckBox;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import ru.miet.osmsensors.model.*;
import ru.miet.osmsensors.view.SensorCanvas;

public class GuiController {
    private static final int WINDOW_WIDTH = 1380;
    private static final int WINDOW_HEIGHT = 800;
    private static final Integer[] COUNT_CHOICES = {50, 100, 200, 300};
    private static final int DEFAULT_COUNT = 200;
    private static final String DEFAULT_SEED = "42";
    private static final String[] SENSOR_TYPES = {"T", "N2", "CO2"};


    // Цвета и шрифты оформления
    private static final Color HEADER_COLOR = new Color(31, 41, 55);
    private static final Color PRIMARY_COLOR = new Color(37, 99, 235);
    private static final Color SECONDARY_COLOR = new Color(75, 85, 99);
    private static final Color ALARM_COLOR = new Color(220, 38, 38);
    private static final Color STATUS_COLOR = new Color(243, 244, 246);
    private static final Color STATUS_TEXT = new Color(75, 85, 99);
    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font BUTTON_FONT = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font STATUS_FONT = new Font("Segoe UI", Font.PLAIN, 13);

    private final SensorRepository storage;
    private final SensorFileRepository fileRepository;
    private final AppLogger logger;

    private SensorCanvas canvas;
    private JLabel statusLabel;
    private JComboBox<Integer> countBox;
    private JTextField seedField;
    private final Map<String, JCheckBox> typeLayers = new LinkedHashMap<>();
    private boolean alarmOnly = false;
    private StreamController streamController;
    private Sensor selectedSensor;
    private boolean editingSensorForm;

    public GuiController(SensorRepository storage, SensorFileRepository fileRepository, AppLogger logger) {
        this.storage = storage;
        this.fileRepository = fileRepository;
        this.logger = logger;
        if (storage instanceof SensorStorage) {
            this.streamController = new StreamController((SensorStorage) storage);
            this.streamController.setOnDataUpdated(this::refreshCanvas);
            this.streamController.setOnStatusChanged(msg -> statusLabel.setText(msg));
        }
    }

    public void start() {
        SwingUtilities.invokeLater(this::createWindow);
    }

    private void createWindow() {
        JFrame frame = new JFrame("OSM Sensor Monitor");
        frame.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        canvas = new SensorCanvas();
        canvas.addPropertyChangeListener(this::handleCanvasEvent);
        trackFormFocus(frame);

        frame.add(createHeader(), BorderLayout.NORTH);
        frame.add(canvas, BorderLayout.CENTER);
        frame.add(createStatusBar(), BorderLayout.SOUTH);

        refreshCanvas();
        frame.setVisible(true);

        SwingUtilities.invokeLater(this::generateSensors);
    }

    public static boolean askLogin(BiPredicate<String, String> check, int attempts) {
        boolean[] success = {false};
        try {
            SwingUtilities.invokeAndWait(() -> success[0] = showLoginDialog(check, attempts));
        } catch (InvocationTargetException e) {
            Throwable cause = (e.getCause() != null) ? e.getCause() : e;
            System.err.println("Ошибка при входе: " + cause);
            cause.printStackTrace();
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        return success[0];
    }

    private static boolean showLoginDialog(BiPredicate<String, String> check, int attempts) {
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
            if (check.test(loginField.getText().trim(), new String(passwordField.getPassword()))) {
                return true;
            }
            passwordField.setText("");
            JOptionPane.showMessageDialog(null,
                    "Неверный логин или пароль. Осталось попыток: " + (attempts - attempt),
                    "Ошибка входа", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_COLOR);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel title = new JLabel("OSM Sensor Monitor");
        title.setFont(TITLE_FONT);
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        header.add(createButtonPanel(), BorderLayout.EAST);
        return header;
    }

    private JPanel createButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panel.setOpaque(false);

        JButton loadButton = new JButton("Загрузить датчики");
        styleButton(loadButton, PRIMARY_COLOR);
        loadButton.addActionListener(e -> loadFromFile());

        JButton generateButton = new JButton("Сгенерировать новые");
        styleButton(generateButton, SECONDARY_COLOR);
        generateButton.addActionListener(e -> generateSensors());

        JToggleButton alarmButton = new JToggleButton("Фильтр аварийных");
        styleButton(alarmButton, SECONDARY_COLOR);
        alarmButton.addActionListener(e -> {
            alarmOnly = alarmButton.isSelected();
            alarmButton.setBackground(alarmOnly ? ALARM_COLOR : SECONDARY_COLOR);
            refreshCanvas();
        });

        JButton saveButton = new JButton("Сохранить");
        styleButton(saveButton, SECONDARY_COLOR);
        saveButton.addActionListener(e -> saveToFileQuietly());

        JButton startThreadsButton = new JButton("Старт потоков");
        styleButton(startThreadsButton, PRIMARY_COLOR);
        startThreadsButton.addActionListener(e -> {
            if (streamController != null) {
                streamController.startStreams(10, 1000);
            }
        });

        JButton stopThreadsButton = new JButton("Стоп");
        styleButton(stopThreadsButton, ALARM_COLOR);
        stopThreadsButton.addActionListener(e -> {
            if (streamController != null) {
                streamController.stopStreams();
                refreshCanvas();
            }
        });

        countBox = new JComboBox<>(COUNT_CHOICES);
        countBox.setSelectedItem(DEFAULT_COUNT);
        seedField = new JTextField(DEFAULT_SEED, 5);
        seedField.setToolTipText("Одинаковый seed даёт одинаковый набор датчиков. Пусто = случайный набор.");

        panel.add(createCaption("Датчиков:"));
        panel.add(countBox);
        panel.add(createCaption("Seed:"));
        panel.add(seedField);
        panel.add(loadButton);
        panel.add(generateButton);
        panel.add(saveButton);
        panel.add(alarmButton);
        panel.add(startThreadsButton);
        panel.add(stopThreadsButton);
        return panel;
    }

    private JLabel createCaption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(STATUS_FONT);
        label.setForeground(Color.WHITE);
        return label;
    }

    private void styleButton(AbstractButton button, Color color) {
        button.setFont(BUTTON_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9, 11, 9, 11));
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

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(STATUS_COLOR);
        bar.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));

        statusLabel = new JLabel(" ");
        statusLabel.setFont(STATUS_FONT);
        statusLabel.setForeground(STATUS_TEXT);
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(createLayersPanel(), BorderLayout.EAST);
        return bar;
    }

    private JPanel createLayersPanel() {
        JPanel layers = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        layers.setOpaque(false);
        layers.add(createLayerPanel("Слои:"));
        for (String type : SENSOR_TYPES) {
            JCheckBox box = new JCheckBox(type, true);
            box.setFont(STATUS_FONT);
            box.setForeground(STATUS_TEXT);
            box.setOpaque(false);
            box.setFocusPainted(false);
            box.addActionListener(e -> refreshCanvas());
            typeLayers.put(type, box);
            layers.add(box);
        }
        return layers;
    }

    private void loadFromFile() {
        try {
            List<Sensor> loaded = fileRepository.readRequired();
            if (loaded.size() > storage.getCapacity()) {
                throw new StorageFullException(storage.getCapacity());
            }
            replaceDataset(loaded);
        } catch (IOException | SensorFileFormatException
                 | DuplicateSensorException | StorageFullException e) {
            logger.logError(e);
            statusLabel.setText("Ошибка загрузки файла: " + e.getMessage());
        }
    }

    private void replaceDataset(List<Sensor> sensors)
            throws DuplicateSensorException, StorageFullException {
        if (streamController != null && streamController.isRunning()) {
            streamController.stopStreams(false);
        }
        storage.replaceAllValidated(sensors);
        resetFormAndRefresh();
    }

    private JLabel createLayerPanel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(STATUS_FONT);
        label.setForeground(STATUS_TEXT);
        return label;
    }

    private Sensor[] filterByLayers(Sensor[] sensors) {
        List<Sensor> result = new ArrayList<>();
        for (Sensor sensor : sensors) {
            JCheckBox layer = typeLayers.get(sensor.getType());
            if (layer == null || layer.isSelected()) {
                result.add(sensor);
            }
        }
        return result.toArray(new Sensor[0]);
    }

    private void generateSensors() {
        Random random;
        String seedText = seedField.getText().trim();
        if (seedText.isEmpty()) {
            random = new Random();
        } else {
            try {
                random = new Random(Long.parseLong(seedText));
            } catch (NumberFormatException e) {
                statusLabel.setText("Seed должен быть целым числом (или пустым для случайного набора)");
                return;
            }
        }

        int requested = (Integer) countBox.getSelectedItem();
        int count = Math.min(requested, storage.getCapacity());
        Sensor[] created = new SensorFactory(random).createSensors(count);

        try {
            replaceDataset(Arrays.asList(created));
            fitMapToSensors();
        } catch (DuplicateSensorException | StorageFullException e) {
            logger.logError(e);
            statusLabel.setText("Ошибка генерации: " + e.getMessage());
        }
    }

    private void saveToFileQuietly() {
        try {
            fileRepository.saveAll((SensorStorage) storage);
            statusLabel.setText(statusLabel.getText() + "   •   сохранено в " + fileRepository.getFile());
        } catch (IOException e) {
            logger.logError(e);
            statusLabel.setText("Ошибка сохранения: " + e.getMessage());
        }
    }

    private void fitMapToSensors() {
        if (storage.getCount() > 0) {
            canvas.fitMapToSensors();
        }
    }

    private void trackFormFocus(JFrame frame) {
        KeyboardFocusManager focusManager =
                KeyboardFocusManager.getCurrentKeyboardFocusManager();

        PropertyChangeListener listener = event -> {
            if (event.getNewValue() instanceof JTextField field
                    && SwingUtilities.isDescendingFrom(field, canvas)) {
                editingSensorForm = true;
            }
        };

        focusManager.addPropertyChangeListener("focusOwner", listener);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                focusManager.removePropertyChangeListener("focusOwner", listener);
            }
        });
    }

    private void resetFormAndRefresh() {
        editingSensorForm = false;
        refreshCanvas();
    }

    private void refreshCanvas() {
        if (editingSensorForm) {
            return;
        }
        Sensor[] base = alarmOnly ? storage.findAlarmSensors() : storage.getAll();
        Sensor[] shown = filterByLayers(base);
        selectedSensor = null;
        canvas.setSensors(shown);
        canvas.repaint();
        String streamInfo = "";
        if (streamController != null && (streamController.isRunning() || streamController.getPacketCount() > 0)) {
            streamInfo = "   •   пакетов: " + streamController.getPacketCount()
                    + ", коллизий: " + streamController.getCollisionCount();
        }

        statusLabel.setText("Показано датчиков: " + shown.length + " из " + storage.getCount()
                + (alarmOnly ? "   •   только аварийные" : "") + streamInfo);
    }

    private void handleCanvasEvent(PropertyChangeEvent event) {
        switch (event.getPropertyName()) {
            case "selectSensorById" -> {
                if (event.getNewValue() instanceof Integer id) {
                    selectSensorById(id);
                }
            }
            case "addSensor" -> {
                if (event.getNewValue() instanceof String[] data && data.length == 7) {
                    handleAddSensor(
                            data[0], data[3], data[2], data[4], data[5], data[1], data[6]);
                }
            }
            case "updateSensor", "deleteSensor" -> {
                if (selectedSensor == null) {
                    statusLabel.setText("Сначала выберите датчик на карте");
                    return;
                }

                int originalId = selectedSensor.getId();
                if (event.getPropertyName().equals("deleteSensor")) {
                    handleDeleteSensor(originalId);
                } else if (event.getNewValue() instanceof String[] data && data.length == 7) {
                    handleUpdateSensor(originalId, data[0], data[3], data[2],
                            data[4], data[5], data[1], data[6]);
                }
            }
            case "clearSensors" -> resetFormAndRefresh();
            default -> { }
        }
    }

    public boolean handleAddSensor(String idText, String xText, String yText, String radiusText, String valueText, String type, String status) {
        Sensor sensor = buildValidatedSensor(idText, xText, yText, radiusText, valueText, type, status);
        if (sensor == null) return false;

        try {
            storage.addUnique(sensor);
            resetFormAndRefresh();
            statusLabel.setText("Добавлен датчик ID=" + sensor.getId());
            return true;
        } catch (DuplicateSensorException | StorageFullException e) {
            logger.logError(e);
            JOptionPane.showMessageDialog(null, e.getMessage(), "Ошибка добавления", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    public boolean handleUpdateSensor(int originalId, String idText, String xText, String yText, String radiusText, String valueText, String type, String status) {
        Sensor updated = buildValidatedSensor(idText, xText, yText, radiusText, valueText, type, status);
        if (updated == null) return false;

        try {
            storage.updateById(originalId, updated);
            resetFormAndRefresh();
            statusLabel.setText("Обновлён датчик ID=" + updated.getId());
            return true;
        } catch (SensorNotFoundException | DuplicateSensorException e) {
            logger.logError(e);
            JOptionPane.showMessageDialog(null, e.getMessage(), "Ошибка обновления", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    public boolean handleDeleteSensor(int id) {
        try {
            storage.deleteById(id);
            if (selectedSensor != null && selectedSensor.getId() == id) {
                selectedSensor = null;
            }
            resetFormAndRefresh();
            statusLabel.setText("Удалён датчик ID=" + id);
            return true;
        } catch (SensorNotFoundException e) {
            logger.logError(e);
            JOptionPane.showMessageDialog(null, e.getMessage(), "Ошибка удаления", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private Sensor buildValidatedSensor(String idText, String xText, String yText,
                                        String radiusText, String valueText, String type, String status) {
        ValidationResult res = SensorValidator.validate(idText, xText, yText, radiusText, valueText, type, status);
        if (!res.isValid()) {
            JOptionPane.showMessageDialog(null, res.toMessage(), "Некорректные данные", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int id = Integer.parseInt(idText.trim());
        double x = Double.parseDouble(xText.trim().replace(',', '.'));
        double y = Double.parseDouble(yText.trim().replace(',', '.'));
        double r = Double.parseDouble(radiusText.trim().replace(',', '.'));
        double val = Double.parseDouble(valueText.trim().replace(',', '.'));

        switch (type.trim().toUpperCase()) {
            case "CO2":
                return new Co2Sensor(id, x, y, r, val, status.trim().toUpperCase());
            case "N2":
                return new GasSensor(id, x, y, r, val, status.trim().toUpperCase());
            default:
                return new TemperatureSensor(id, x, y, r, val, status.trim().toUpperCase());
        }
    }

    public Sensor getSelectedSensor() {
        return selectedSensor;
    }

    public void selectSensorById(int id) {
        this.selectedSensor = storage.findById(id);
        if (selectedSensor != null) {
            editingSensorForm = true;
            statusLabel.setText("Выбран датчик: " + selectedSensor.getType() + " #" + selectedSensor.getId());
        }
    }
}




