package ru.miet.osmsensors;

import java.util.List;
import java.awt.GraphicsEnvironment;
import java.util.NoSuchElementException;
import javax.swing.SwingUtilities;
import java.io.IOException;

import ru.miet.osmsensors.model.*;
import ru.miet.osmsensors.view.ConsoleView;
import ru.miet.osmsensors.view.GuiView;
import ru.miet.osmsensors.controller.AppController;
import ru.miet.osmsensors.controller.AppLogger;
import ru.miet.osmsensors.controller.AppConfig;
import ru.miet.osmsensors.controller.GuiController;

import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    private static final int DEFAULT_LIMIT = 20;

    private static final int GUI_DEFAULT_LIMIT = 1000;

    private static final int DEFAULT_DEMO_COUNT = 10;

    private static final long BENCHMARK_SEED = 12345L;

    private static final Path CONFIG_FILE = Paths.get("config.properties");

    public static void main(String[] args) {
        boolean demoMode = false;
        boolean benchmarkMode = false;
        boolean consoleMode = false;
        int limit = -1;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--demo")) {
                demoMode = true;
            } else if (arg.equals("--benchmark")) {
                benchmarkMode = true;
            } else if (arg.equals("--console")){
                consoleMode = true;
            } else if (arg.equals("--gui")) {
                consoleMode = false;
            } else if (arg.equals("--limit")) {
                try {
                    int value = Integer.parseInt(args[i + 1]);
                    i++;
                    if (value < 0) {
                        System.out.println("--limit не может быть отрицательным, использую значение по умолчанию: " + DEFAULT_LIMIT);
                    } else {
                        limit = value;
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Некорректное значение --limit");
                } catch (ArrayIndexOutOfBoundsException e) {
                    System.out.println("После --limit не указано число");
                }
            }
        }

        if (benchmarkMode) {
            runBenchmark();
            return;
        }

        boolean guiMode = !consoleMode;
        if (limit < 0) {
            limit = guiMode ? GUI_DEFAULT_LIMIT : DEFAULT_LIMIT;
        }

        System.out.println("Запуск приложения. Демо-режим: " + demoMode + ", " + " limit: " + limit);

        AppConfig config;
        try {
            config = AppConfig.load(CONFIG_FILE);
        } catch (IOException e) {
            System.out.println("Не удалось прочитать настройки: " + e.getMessage());
            return;
        }

        ConsoleView view = new ConsoleView(config.isRoot());

        AppLogger logger = new AppLogger(view);

        SensorRepository storage = new SensorStorage(limit);
        SensorFileRepository fileRepository = new SensorFileRepository(Paths.get(config.getDbfile()));
        AppController controller = new AppController(storage, view, logger, fileRepository, config);

        if (guiMode) {
            if (GraphicsEnvironment.isHeadless()) {
                System.err.println("Для GUI нужен рабочий стол. Для запуска в терминале используйте --console.");
                return;
            }
            if (demoMode) System.out.println("--demo заполняет только консольный режим.");
            SwingUtilities.invokeLater(() -> {
                if (GuiView.askLogin(config::checkCredentials, AppConfig.MAX_LOGIN_ATTEMPTS)) {
                    logger.logInfo("Старт GUI. Пользователь: " + config.getLogin());
                    new GuiController(storage, fileRepository, logger).start();
                    if (config.isAutotests()) new Thread(controller::runAutoTests, "console-self-tests").start();
                }
            });
            return;
        }

        try {
            if (!controller.login()) return;
            if (config.isAutotests()) controller.runAutoTests();
            if (demoMode) {
                controller.initDefaultData(Math.min(storage.getCapacity(), DEFAULT_DEMO_COUNT));
                demonstrateEqualsAndHashCode(storage);
            }
            controller.startInteractiveLoop();
        } catch (NoSuchElementException e) {
            view.printMessage("Ввод завершён. Выход из программы.");
        }
    }

    private static void runBenchmark() {
        System.out.println("Режим --benchmark: эксперимент ArrayList vs LinkedList (может занять несколько секунд)...");

        List<ExperimentResult> results = new SensorCollectionExperiment(BENCHMARK_SEED).runAll();

        System.out.println();
        System.out.println(String.format("%-8s | %-10s | %16s | %16s | %16s | %16s",
                "Размер", "Коллекция", "add всего, мс", "add среднее, нс", "remove всего, мс", "remove средн., нс"));
        System.out.println("---------+------------+------------------+------------------+------------------+------------------");
        for (ExperimentResult r : results) {
            System.out.println(String.format("%-8d | %-10s | %16.3f | %16.1f | %16.3f | %16.1f",
                    r.getSize(), r.getCollectionName(),
                    r.getTotalAddNanos() / 1_000_000.0, r.getAverageAddNanos(),
                    r.getTotalRemoveNanos() / 1_000_000.0, r.getAverageRemoveNanos()));
        }
        System.out.println();
        System.out.println("Время зависит от компьютера и загрузки процессора — для выводов запусти несколько раз.");
    }

    private static Sensor sameClassWithSameId(Sensor original) {
        int id = original.getId();
        switch (original.getType()) {
            case "CO2":
                return new Co2Sensor(id, 0, 0, 0, 0, "OK");
            case "N2":
                return new GasSensor(id, 0, 0, 0, 0, "OK");
            default:
                return new TemperatureSensor(id, 0, 0, 0, 0, "OK");
        }
    }

    private static void demonstrateEqualsAndHashCode(SensorRepository storage) {
        Sensor[] all = storage.getAll();
        if (all.length == 0) {
            System.out.println("Демо equals()/hashCode() пропущено: хранилище пустое.");
            return;
        }

        Sensor original = all[0];
        Sensor duplicateById = sameClassWithSameId(original);

        System.out.println("Проверка equals()/hashCode()");
        System.out.println("Реальный датчик из storage, id=" + original.getId()
                + ", и новый объект с тем же id, но другими полями:");
        System.out.println("equals(): " + original.equals(duplicateById));
        System.out.println("hashCode совпадает: " + (original.hashCode() == duplicateById.hashCode()));

        if (all.length > 1) {
            Sensor another = all[1];
            System.out.println("Для контраста — два РАЗНЫХ реальных датчика из storage (id "
                    + original.getId() + " и " + another.getId() + "):");
            System.out.println("equals(): " + original.equals(another));
        }
    }
}
