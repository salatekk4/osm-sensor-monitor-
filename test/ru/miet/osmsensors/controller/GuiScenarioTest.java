package ru.miet.osmsensors.controller;

import com.sun.net.httpserver.HttpServer;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.viewer.GeoPosition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.miet.osmsensors.view.ConsoleView;
import ru.miet.osmsensors.view.GuiView;
import ru.miet.osmsensors.view.SensorCanvas;
import ru.miet.osmsensors.view.SensorFieldPanel;
import ru.miet.osmsensors.model.SensorFileRepository;
import ru.miet.osmsensors.model.SensorStorage;
import static org.junit.jupiter.api.Assertions.*;

class GuiScenarioTest {
    @Test
    void exercisesSwingComponentsWithLocalTilesAndCsv(@TempDir Path temp) throws Exception {
        HttpServer tiles = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger tileRequests = new AtomicInteger();
        ByteArrayOutputStream image = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB), "png", image);
        byte[] png = image.toByteArray();
        tiles.createContext("/", request -> {
            tileRequests.incrementAndGet();
            request.sendResponseHeaders(200, png.length);
            try (var output = request.getResponseBody()) { output.write(png); }
        });
        String property = "osm.tiles.baseUrl";
        String previousUrl = System.getProperty(property);
        tiles.start();
        System.setProperty(property, "http://127.0.0.1:" + tiles.getAddress().getPort());

        Path path = temp.resolve("sensors.csv");
        SensorStorage storage = new SensorStorage(4);
        try {
            TestView view = onEdt(() -> {
                TestView ui = new TestView(storage.getCapacity());
                new GuiController(storage, new SensorFileRepository(path),
                        new AppLogger(new ConsoleView())).connect(ui);
                if (GraphicsEnvironment.isHeadless()) {
                    ui.setSize(1100, 750);
                    layout(ui);
                } else {
                    ui.openWindow();
                }
                button(ui, "Сгенерировать").doClick(0);
                return ui;
            });
            try {
                waitFor(() -> storage.getCount() == 4 && button(view, "Сгенерировать").isEnabled());
                onEdt(() -> {
                    var screen = new BufferedImage(1100, 750, BufferedImage.TYPE_INT_RGB);
                    var graphics = screen.createGraphics();
                    try { view.printAll(graphics); } finally { graphics.dispose(); }
                    return null;
                });
                waitFor(() -> tileRequests.get() > 0);
                SensorCanvas canvas = view.canvas();
                act(() -> {
                    assertEquals(4, table(view).getRowCount());
                    table(view).getRowSorter().toggleSortOrder(0);
                    table(view).getRowSorter().toggleSortOrder(0);
                    assertTrue(canvas.selectSensorById(2));
                    assertEquals(2, table(view).getValueAt(table(view).getSelectedRow(), 0));
                    button(view, "Удалить").doClick(0);
                });
                assertNull(storage.findById(2));

                act(() -> {
                    button(view, "Сброс").doClick(0);
                    List<JTextField> fields = components(canvas, SensorFieldPanel.class).stream()
                            .flatMap(panel -> components(panel, JTextField.class).stream()).toList();
                    String[] values = {"12", "T", "55.755123459", "37.623456789", "120", "60", "OK"};
                    for (int i = 0; i < values.length; i++) fields.get(i).setText(values[i]);
                    button(view, "Добавить").doClick(0);
                    assertEquals(12, canvas.selectedId());
                    assertEquals("ДА", fields.get(7).getText());
                    fields.get(0).setText("13");
                    fields.get(5).setText("10");
                    button(view, "Изменить").doClick(0);
                    assertEquals(13, canvas.selectedId());
                    assertEquals("нет", fields.get(7).getText());
                });
                assertNull(storage.findById(12));
                assertEquals(55.755123459, storage.getById(13).getY());
                assertEquals(37.623456789, storage.getById(13).getX());

                act(() -> {
                    components(canvas, JComboBox.class).get(0).setSelectedItem("T");
                    assertEquals(storage.findByType("T").length, table(view).getRowCount());
                    components(view, JToggleButton.class).stream()
                            .filter(b -> b.getText().equals("Фильтр аварийных")).findFirst().orElseThrow().doClick(0);
                    assertEquals(java.util.Arrays.stream(storage.findByType("T")).filter(s -> s.isAlarm()).count(),
                            table(view).getRowCount());
                    components(canvas, JTextField.class).get(0).setText("13");
                    button(view, "Найти").doClick(0);
                    assertEquals(13, canvas.selectedId());
                    assertEquals(4, table(view).getRowCount());
                    JXMapViewer map = components(canvas, JXMapViewer.class).stream()
                            .max(java.util.Comparator.comparingInt(Component::getWidth)).orElseThrow();
                    Point2D point = map.convertGeoPositionToPoint(new GeoPosition(55.755123459, 37.623456789));
                    table(view).clearSelection();
                    map.dispatchEvent(new MouseEvent(map, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(),
                            0, (int) point.getX(), (int) point.getY(), 1, false, MouseEvent.BUTTON1));
                    assertEquals(13, canvas.selectedId());
                });

                act(() -> button(view, "Сохранить CSV").doClick(0));
                waitFor(() -> button(view, "Сохранить CSV").isEnabled());
                assertTrue(Files.readString(path).contains("13,T,37.623456789,55.755123459"));
                act(() -> button(view, "Сгенерировать").doClick(0));
                waitFor(() -> button(view, "Сгенерировать").isEnabled());
                assertNull(storage.findById(13));
                act(() -> button(view, "Загрузить CSV").doClick(0));
                waitFor(() -> button(view, "Загрузить CSV").isEnabled());
                assertEquals(10, storage.getById(13).getValue());

                Files.writeString(path, "bad row");
                act(() -> button(view, "Загрузить CSV").doClick(0));
                waitFor(() -> "Загрузка CSV".equals(view.error));
                assertEquals(10, storage.getById(13).getValue());
                act(() -> {
                    components(view, JTextField.class).get(0).setText("bad seed");
                    button(view, "Сгенерировать").doClick(0);
                });
                assertEquals("Ошибка генерации", view.error);
                assertEquals(10, storage.getById(13).getValue());
            } finally {
                onEdt(() -> { view.dispose(); return null; });
            }
        } finally {
            if (previousUrl == null) System.clearProperty(property);
            else System.setProperty(property, previousUrl);
            tiles.stop(0);
        }
    }

    private static JTable table(Container root) { return components(root, JTable.class).get(0); }

    private static JButton button(Container root, String text) {
        return components(root, JButton.class).stream().filter(b -> text.equals(b.getText()))
                .findFirst().orElseThrow();
    }

    private static <T extends Component> List<T> components(Container root, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Component component : root.getComponents()) {
            if (type.isInstance(component)) result.add(type.cast(component));
            if (component instanceof Container children) result.addAll(components(children, type));
        }
        return result;
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static void act(Runnable action) throws Exception {
        onEdt(() -> { action.run(); return null; });
    }

    private static void layout(Container root) {
        root.doLayout();
        for (Component component : root.getComponents()) {
            if (component instanceof Container children) layout(children);
        }
    }

    private static void waitFor(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(7);
        while (System.nanoTime() < deadline) {
            if (onEdt(condition::getAsBoolean)) return;
            Thread.sleep(25);
        }
        fail("Операция Swing не завершилась");
    }

    private static final class TestView extends GuiView {
        private volatile String error;

        TestView(int capacity) { super(capacity); }
        @Override public boolean confirmDelete(int id) { return true; }
        @Override public void showError(String action, String message) { error = action; }
    }
}
