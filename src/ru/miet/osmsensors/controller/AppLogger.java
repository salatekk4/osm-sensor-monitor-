package ru.miet.osmsensors.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;
import ru.miet.osmsensors.view.ConsoleView;

public class AppLogger {
    private static final Logger LOG = Logger.getLogger(AppLogger.class.getName());

    static {
        try (InputStream config = AppLogger.class.getResourceAsStream("logging.properties")) {
            if (config == null) throw new IOException("logging.properties не найден");
            Files.createDirectories(Path.of("logs"));
            LogManager.getLogManager().readConfiguration(config);
        } catch (IOException | SecurityException e) {
            System.err.println("Не удалось настроить файл журнала: " + e.getMessage());
        }
    }

    private final AtomicInteger errors = new AtomicInteger();
    private final ConsoleView view;

    public AppLogger(ConsoleView view) {
        this.view = view;
    }

    public void logInfo(String message) { LOG.info(message); }
    public void logWarning(String message) { LOG.warning(message); }
    public void logErrorMessage(String message) { LOG.severe(message); }

    public void logError(Exception e) {
        errors.incrementAndGet();
        view.printError(e);
        LOG.log(Level.SEVERE, e.getMessage(), e);
    }

    public int getErrorCount() { return errors.get(); }
}
