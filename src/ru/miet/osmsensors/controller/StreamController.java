package ru.miet.osmsensors.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import ru.miet.osmsensors.model.*;

public class StreamController {
    private final SensorStorage storage;
    private final List<Thread> threads = new ArrayList<>();

    private volatile boolean running = false;
    private volatile long packetCount = 0;

    private Runnable onDataUpdated;
    private Consumer<String> onStatusChanged;

    public StreamController(SensorStorage storage) {
        this.storage = storage;
    }

    public void setOnDataUpdated(Runnable onDataUpdated) {
        this.onDataUpdated = onDataUpdated;
    }

    public void setOnStatusChanged(Consumer<String> onStatusChanged) {
        this.onStatusChanged = onStatusChanged;
    }

    public synchronized void startStreams(int threadCount, long delayMs) {
        if (running) {
            return;
        }

        if (storage.getCount() == 0) {
            notifyStatus("Нет датчиков для запуска потоков (сначала сгенерируйте или загрузите)");
            return;
        }

        running = true;

        for (int i = 0; i < threadCount; i++) {
            final int streamIndex = i + 1;
            Thread thread = new Thread(() -> runStreamLoop(delayMs), "sensor-stream-" + streamIndex);
            thread.setDaemon(true);
            threads.add(thread);
            thread.start();
        }

        notifyStatus("Потоки запущены (" + threadCount + " шт.)");
    }

    private void runStreamLoop(long delayMs) {
        Random random = new Random();
        Thread worker = Thread.currentThread();

        while (true) {
            boolean written = false;

            synchronized (this) {
                if (!running || worker.isInterrupted()) {
                    return;
                }

                synchronized (storage) {
                    Sensor[] all = storage.getAll();
                    if (all.length > 0) {
                        Sensor target = all[random.nextInt(all.length)];
                        Sensor updated = generateNextReading(target, random);
                        storage.upsert(updated, System.currentTimeMillis());
                        packetCount++;
                        written = true;
                    }
                }
            }

            Runnable refresh = onDataUpdated;
            if (written && refresh != null) {
                SwingUtilities.invokeLater(() -> {
                    if (isActiveWorker(worker)) {
                        refresh.run();
                    }
                });
            }

            try {
                Thread.sleep(Math.max(10, delayMs));
            } catch (InterruptedException e) {
                worker.interrupt();
                return;
            }
        }
    }

    private synchronized boolean isActiveWorker(Thread worker) {
        return threads.contains(worker);
    }

    private Sensor generateNextReading(Sensor target, Random random) {
        double nextValue = target.getValue() + (random.nextDouble() - 0.5) * 10.0;
        double p = random.nextDouble();
        String status = p < 0.15 ? "ERROR" : (p < 0.40 ? "WARNING" : "OK");

        int id = target.getId();
        double x = target.getX();
        double y = target.getY();
        double r = target.getRadius();

        switch (target.getType().toUpperCase()) {
            case "CO2":
                return new Co2Sensor(id, x, y, r, nextValue, status);
            case "N2":
                return new GasSensor(id, x, y, r, nextValue, status);
            default:
                return new TemperatureSensor(id, x, y, r, nextValue, status);
        }
    }

    public void stopStreams() {
        stopStreams(true);
    }

    synchronized void stopStreams(boolean showStatus) {
        running = false;
        for (Thread thread : threads) {
            thread.interrupt();
        }
        threads.clear();

        if (showStatus) {
            notifyStatus("Потоки остановлены");
        }
    }

    public boolean isRunning() {
        return running;
    }

    public long getPacketCount() {
        return packetCount;
    }

    public long getCollisionCount() {
        return storage.getCollisionCount();
    }
    public synchronized int getActiveThreadCount() {
        int active = 0;
        for (Thread t: threads) {
            if (t.isAlive()) active++;
        }
        return active;
    }

    private void notifyStatus(String message) {
        if (onStatusChanged != null) {
            SwingUtilities.invokeLater(() -> onStatusChanged.accept(message));
        }
    }
}
