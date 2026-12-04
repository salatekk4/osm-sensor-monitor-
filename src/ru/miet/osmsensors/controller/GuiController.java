package ru.miet.osmsensors.controller;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;
import ru.miet.osmsensors.model.Sensor;
import ru.miet.osmsensors.model.SensorFactory;
import ru.miet.osmsensors.model.SensorFileRepository;
import ru.miet.osmsensors.model.SensorRepository;
import ru.miet.osmsensors.model.SensorValidator;
import ru.miet.osmsensors.view.GuiView;
import ru.miet.osmsensors.view.SensorCanvas;
import ru.miet.osmsensors.view.SensorFieldPanel;

public class GuiController {
    private final SensorRepository storage;
    private final SensorFileRepository files;
    private final AppLogger logger;
    private GuiView view;
    private SensorCanvas canvas;

    public GuiController(SensorRepository storage, SensorFileRepository files, AppLogger logger) {
        this.storage = storage;
        this.files = files;
        this.logger = logger;
    }

    /** Вызывается на EDT после успешного входа. */
    public void start() {
        connect(new GuiView(storage.getCapacity()));
        view.openWindow();
        if (storage.getCount() == 0 && storage.getCapacity() > 0) generate();
    }

    void connect(GuiView view) {
        this.view = view;
        canvas = view.canvas();
        canvas.onAdd(() -> changeSensor(false));
        canvas.onChange(() -> changeSensor(true));
        canvas.onDelete(this::deleteSensor);
        canvas.onFind(this::findSensor);
        canvas.onReset(this::reset);
        canvas.onTypeFilter(this::refreshSelection);
        view.onAlarmFilter(this::refreshSelection);
        view.onGenerate(this::generate);
        view.onLoad(this::load);
        view.onSave(this::save);
        refresh(null);
    }

    private void changeSensor(boolean update) {
        Integer selected = canvas.selectedId();
        if (update && selected == null) return;
        try {
            SensorFieldPanel.Input input = canvas.input();
            Sensor edited = SensorValidator.createSensor(input.id(), input.longitude(), input.latitude(),
                    input.radius(), input.value(), input.type(), input.status());
            if (update) storage.updateById(selected, edited);
            else storage.addUnique(edited);
            if (!matches(edited)) view.clearFilters();
            refresh(edited.getId());
            showSelected(edited, update ? "Датчик изменён." : "Датчик добавлен.");
        } catch (Exception e) {
            error(update ? "Ошибка изменения" : "Ошибка добавления", e);
        }
    }

    private void deleteSensor() {
        Integer id = canvas.selectedId();
        if (id == null || !view.confirmDelete(id)) return;
        try {
            storage.deleteById(id);
            refresh(null);
        } catch (Exception e) {
            error("Ошибка удаления", e);
        }
    }

    private void findSensor() {
        try {
            Sensor sensor = storage.getById(SensorValidator.parseId(canvas.searchText()));
            if (!matches(sensor)) {
                view.clearFilters();
                refresh(null);
            }
            showSelected(sensor, "Датчик найден.");
        } catch (Exception e) {
            error("Ошибка поиска", e);
        }
    }

    private void showSelected(Sensor sensor, String message) {
        canvas.selectSensorById(sensor.getId());
        if (!SensorCanvas.isMappable(sensor)) message += " Широта вне проекции карты.";
        view.showStatus(message);
    }

    private void reset() {
        view.clearFilters();
        refresh(null);
        canvas.fitMapToSensors();
    }

    private void refreshSelection() { refresh(canvas.selectedId()); }

    private void refresh(Integer selected) {
        Sensor[] all = storage.getAll();
        Sensor[] shown = Arrays.stream(all).filter(this::matches).toArray(Sensor[]::new);
        canvas.setSensors(shown, selected);
        view.showStatus("Показано датчиков: " + shown.length + " из " + all.length);
    }

    private boolean matches(Sensor sensor) {
        String type = canvas.filterType();
        return (type == null || sensor.getType().equals(type)) && (!view.alarmOnly() || sensor.isAlarm());
    }

    private void generate() {
        String seed = view.seed();
        Random random;
        try {
            random = seed.isEmpty() ? new Random() : new Random(Long.parseLong(seed));
        } catch (NumberFormatException e) {
            error("Ошибка генерации", new IllegalArgumentException("Seed должен быть целым числом или пустым.", e));
            return;
        }
        int count = view.requestedCount();
        background("Генерация", () -> {
            Sensor[] generated = new SensorFactory(random).createSensors(count);
            storage.replaceAllValidated(Arrays.asList(generated));
        }, () -> {
            refresh(null);
            canvas.fitMapToSensors();
        });
    }

    private void load() {
        background("Загрузка CSV", () -> files.loadReplacingInto(storage), () -> {
            refresh(null);
            canvas.fitMapToSensors();
        });
    }

    private void save() {
        background("Сохранение CSV", () -> files.saveAll(storage),
                () -> view.showStatus("Датчики сохранены в " + files.getFile()));
    }

    private void background(String name, BackgroundOperation action, Runnable onSuccess) {
        view.setBusy(true);
        view.showStatus(name + "…");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                action.run();
                return null;
            }

            @Override protected void done() {
                view.setBusy(false);
                try {
                    get();
                    onSuccess.run();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    error(name, e);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    error(name, cause instanceof Exception ex ? ex : e);
                }
            }
        }.execute();
    }

    private void error(String action, Exception e) {
        logger.logError(e);
        view.showError(action, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
    }

    @FunctionalInterface
    private interface BackgroundOperation {
        void run() throws Exception;
    }
}
