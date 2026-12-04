package ru.miet.osmsensors.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.HashSet;
import java.util.Set;
import javax.swing.*;
import org.jxmapviewer.JXMapKit;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.viewer.GeoPosition;
import ru.miet.osmsensors.model.Sensor;
import ru.miet.osmsensors.model.SensorMapStyle;

@SuppressWarnings("serial")
public class SensorCanvas extends JPanel {
    private static final int TABLE_WIDTH = 430;
    private static final int TABLE_HEIGHT = 375;
    private static final double MARKER_RADIUS = 4;
    private static final double EQUATOR_METRES = 40_075_016.686;

    private final MapLoader mapLoader = new MapLoader();
    private final JXMapKit mapKit = mapLoader.getMapKit();
    private final JXMapViewer mapViewer = mapKit.getMainMap();
    private final SensorTableModel sensorTable = new SensorTableModel();
    private final JTable table = new JTable(sensorTable);
    private final SensorFieldPanel fields = new SensorFieldPanel();

    private final JButton add = new JButton("Добавить");
    private final JButton change = new JButton("Изменить");
    private final JButton delete = new JButton("Удалить");
    private final JButton reset = new JButton("Сброс");
    private final JTextField search = new JTextField(7);
    private final JButton find = new JButton("Найти");
    private final JComboBox<String> type = new JComboBox<>(new String[] {"Все", "T", "CO2", "N2"});

    private Sensor[] sensors = new Sensor[0];
    private Sensor selected;
    private boolean refreshing;
    private boolean busy;

    public SensorCanvas() {
        super(new BorderLayout());
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!refreshing && !e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                showSelection(row < 0 ? null : sensorTable.getSensorAt(table.convertRowIndexToModel(row)), true);
            }
        });

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 2));
        filters.add(new JLabel("ID"));
        filters.add(search);
        filters.add(find);
        filters.add(new JLabel("Тип"));
        filters.add(type);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 3));
        for (JButton button : new JButton[] {add, change, delete, reset}) actions.add(button);
        JPanel editor = new JPanel(new BorderLayout());
        editor.add(actions, BorderLayout.NORTH);
        editor.add(fields, BorderLayout.CENTER);
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.add(filters, BorderLayout.NORTH);
        tablePanel.add(new JScrollPane(table), BorderLayout.CENTER);
        tablePanel.add(editor, BorderLayout.SOUTH);

        JLabel attribution = new JLabel(" © OpenStreetMap contributors ");
        attribution.setOpaque(true);
        attribution.setBackground(Color.WHITE);
        JLayeredPane layeredPane = new JLayeredPane() {
            @Override public Dimension getPreferredSize() { return new Dimension(800, 600); }
            @Override public void doLayout() {
                mapKit.setBounds(0, 0, getWidth(), getHeight());
                int width = Math.min(TABLE_WIDTH, getWidth());
                tablePanel.setBounds(getWidth() - width, 0, width, Math.min(TABLE_HEIGHT, getHeight()));
                Dimension size = attribution.getPreferredSize();
                attribution.setBounds(getWidth() - size.width, getHeight() - size.height, size.width, size.height);
            }
        };
        layeredPane.add(mapKit, JLayeredPane.DEFAULT_LAYER);
        layeredPane.add(tablePanel, JLayeredPane.PALETTE_LAYER);
        layeredPane.add(attribution, JLayeredPane.PALETTE_LAYER);
        add(layeredPane, BorderLayout.CENTER);

        mapViewer.setOverlayPainter((graphics, viewer, w, h) -> paintSensors(graphics));
        mapViewer.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (busy || !SwingUtilities.isLeftMouseButton(event)) return;
                Sensor hit = findOnMap(event.getPoint());
                if (hit != null) selectSensorById(hit.getId(), false);
            }
        });
        updateControls();
    }

    public void onAdd(Runnable action) { add.addActionListener(e -> action.run()); }
    public void onChange(Runnable action) { change.addActionListener(e -> action.run()); }
    public void onDelete(Runnable action) { delete.addActionListener(e -> action.run()); }
    public void onReset(Runnable action) { reset.addActionListener(e -> action.run()); }
    public void onFind(Runnable action) {
        search.addActionListener(e -> action.run());
        find.addActionListener(e -> action.run());
    }
    public void onTypeFilter(Runnable action) {
        type.addActionListener(e -> { if (!refreshing) action.run(); });
    }
    public String searchText() { return search.getText(); }
    public String filterType() { return type.getSelectedIndex() == 0 ? null : (String) type.getSelectedItem(); }
    public SensorFieldPanel.Input input() { return fields.input(); }
    public Integer selectedId() { return selected == null ? null : selected.getId(); }

    public void clearFilters() {
        search.setText("");
        refreshing = true;
        try {
            type.setSelectedIndex(0);
        } finally {
            refreshing = false;
        }
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        updateControls();
    }

    private void updateControls() {
        add.setEnabled(!busy);
        change.setEnabled(!busy && selected != null);
        delete.setEnabled(!busy && selected != null);
        reset.setEnabled(!busy);
        find.setEnabled(!busy);
        search.setEnabled(!busy);
        type.setEnabled(!busy);
        table.setEnabled(!busy);
        for (var component : fields.getComponents()) component.setEnabled(!busy);
    }

    public void setSensors(Sensor[] sensors, Integer preserveId) {
        this.sensors = sensors;
        refreshing = true;
        try {
            table.clearSelection();
            sensorTable.setSensors(sensors);
        } finally {
            refreshing = false;
        }
        if (preserveId != null && selectSensorById(preserveId, false)) return;
        showSelection(null, false);
    }

    public boolean selectSensorById(int id) { return selectSensorById(id, true); }

    private boolean selectSensorById(int id, boolean centerMap) {
        for (int i = 0; i < sensorTable.getRowCount(); i++) {
            Sensor sensor = sensorTable.getSensorAt(i);
            if (sensor.getId() == id) {
                int row = table.convertRowIndexToView(i);
                refreshing = true;
                try {
                    table.setRowSelectionInterval(row, row);
                    table.scrollRectToVisible(table.getCellRect(row, 0, true));
                } finally {
                    refreshing = false;
                }
                showSelection(sensor, centerMap);
                return true;
            }
        }
        return false;
    }

    private void showSelection(Sensor sensor, boolean centerMap) {
        selected = sensor;
        fields.setSensor(sensor);
        updateControls();
        if (centerMap && sensor != null && isMappable(sensor)) {
            mapViewer.setCenterPosition(position(sensor));
        }
        mapViewer.repaint();
    }

    public static boolean isMappable(Sensor sensor) {
        return ru.miet.osmsensors.model.GeoPosition.fromSensor(sensor).isWebMercatorSupported();
    }

    public void fitMapToSensors() {
        Set<GeoPosition> points = new HashSet<>();
        for (Sensor sensor : sensors) {
            if (isMappable(sensor)) points.add(position(sensor));
        }
        if (points.size() == 1) mapViewer.setCenterPosition(points.iterator().next());
        if (points.size() > 1 && mapViewer.getWidth() > 0) mapViewer.zoomToBestFit(points, 0.9);
    }

    public void dispose() { mapLoader.dispose(); }

    private static GeoPosition position(Sensor sensor) {
        return new GeoPosition(sensor.getY(), sensor.getX());
    }

    private double coveragePixels(Sensor sensor) {
        int zoom = mapViewer.getZoom();
        double worldPixels = (double) mapViewer.getTileFactory().getMapSize(zoom).width
                * mapViewer.getTileFactory().getTileSize(zoom);
        double metresPerPixel = EQUATOR_METRES * Math.cos(Math.toRadians(sensor.getY())) / worldPixels;
        return sensor.getRadius() / metresPerPixel;
    }

    private void paintSensors(Graphics2D graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (Sensor sensor : sensors) {
                if (sensor != selected && isMappable(sensor)) paintSensor(g, sensor);
            }
            if (selected != null && isMappable(selected)) paintSensor(g, selected);
        } finally {
            g.dispose();
        }
    }

    private void paintSensor(Graphics2D g, Sensor sensor) {
        Point2D point = mapViewer.convertGeoPositionToPoint(position(sensor));
        double farthestX = Math.max(Math.abs(point.getX()), Math.abs(point.getX() - mapViewer.getWidth()));
        double farthestY = Math.max(Math.abs(point.getY()), Math.abs(point.getY() - mapViewer.getHeight()));
        double radius = Math.max(MARKER_RADIUS, Math.min(coveragePixels(sensor), Math.hypot(farthestX, farthestY) + 2));
        g.setColor(SensorMapStyle.fillColorForStatus(sensor.getStatus()));
        g.fill(circle(point, radius));
        g.setColor(SensorMapStyle.colorForStatus(sensor.getStatus()));
        g.draw(circle(point, radius));
        g.fill(circle(point, MARKER_RADIUS));
        if (sensor == selected) {
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(2));
            g.draw(circle(point, MARKER_RADIUS + 3));
        }
        if (sensor == selected || sensors.length <= 40) {
            g.setColor(Color.BLACK);
            g.drawString(sensor.getType() + "#" + sensor.getId(), (float) point.getX() + 8, (float) point.getY() - 6);
        }
    }

    private static Ellipse2D circle(Point2D center, double radius) {
        return new Ellipse2D.Double(center.getX() - radius, center.getY() - radius, 2 * radius, 2 * radius);
    }

    private Sensor findOnMap(Point2D clicked) {
        Sensor closest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (Sensor sensor : sensors) {
            if (!isMappable(sensor)) continue;
            double candidate = clicked.distance(mapViewer.convertGeoPositionToPoint(position(sensor)));
            if (candidate <= Math.max(coveragePixels(sensor), MARKER_RADIUS + 3) && candidate < distance) {
                distance = candidate;
                closest = sensor;
            }
        }
        return closest;
    }
}
