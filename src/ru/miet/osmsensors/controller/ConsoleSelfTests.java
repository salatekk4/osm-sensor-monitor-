package ru.miet.osmsensors.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import ru.miet.osmsensors.model.*;
import ru.miet.osmsensors.view.ConsoleView;

/** Демонстрационные проверки из меню root и настройки autotests. */
class ConsoleSelfTests {
    private static final int COUNT = 10_000;
    private final ConsoleView view;
    private final AppLogger logger;

    ConsoleSelfTests(ConsoleView view, AppLogger logger) {
        this.view = view;
        this.logger = logger;
    }

    boolean runAll() {
        try {
            Random random = new Random(42);
            Sensor[] generated = new SensorFactory(random).createSensors(COUNT);
            SensorRepository storage = new SensorStorage(COUNT);
            storage.addAllUnique(Arrays.asList(generated));
            require(storage.getCount() == COUNT, "Генерация 10 000 датчиков");
            for (int i = 0; i < 100; i++) {
                Sensor expected = generated[random.nextInt(COUNT)];
                if (!expected.equals(storage.getById(expected.getId()))) {
                    throw new IllegalStateException("Датчик не найден: " + expected.getId());
                }
            }
            require(true, "Поиск 100 датчиков по ID");
            require(storage.findById(COUNT + 1) == null, "Поиск отсутствующего ID");
            verifyFile(storage, generated);
            return true;
        } catch (Exception e) {
            logger.logError(e);
            return false;
        }
    }

    private void verifyFile(SensorRepository storage, Sensor[] generated) throws Exception {
        Path path = Files.createTempFile("osm-sensor-self-test-", ".csv");
        try {
            SensorFileRepository files = new SensorFileRepository(path);
            files.saveAll(storage);
            require(Files.size(path) > SensorFileRepository.HEADER.length(), "Сохранение CSV");
            SensorRepository loaded = new SensorStorage(COUNT);
            files.loadReplacingInto(loaded);
            Sensor[] restored = loaded.getAll();
            require(Arrays.equals(restored, generated), "Восстановление всех ID и типов из CSV");
        } finally {
            Files.deleteIfExists(path);
        }
    }

    private void require(boolean passed, String name) {
        if (!passed) throw new IllegalStateException("Проверка провалена: " + name);
        view.printMessage("Проверка пройдена: " + name);
        logger.logInfo("Проверка пройдена: " + name);
    }
}
