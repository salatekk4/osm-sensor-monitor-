package ru.miet.osmsensors.model;

import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Фоновый источник показаний: в цикле имитирует поток данных одного датчика
 * и пишет их в потокобезопасное хранилище через upsert().
 * Запуск: new Thread(worker, "sensor-" + id).start();
 * Задержку между показаниями можно менять на лету (setDelay), остановка - stop().
 */
public class SensorWorker implements Runnable {

    /** Подписчик на новые показания (GUI должен переключаться в EDT через SwingUtilities.invokeLater). */
    public interface ReadingListener {
        void onReading(Sensor sensor, WriteResult result);
    }

    public static final long MIN_DELAY_MS = 10;
    private static final Logger LOG = Logger.getLogger(SensorWorker.class.getName());

    private final SensorStorage storage;
    private final Sensor template;
    private final Random random = new Random();

    private volatile long delayMs;
    private volatile boolean running = true;
    private volatile ReadingListener listener;
    private Thread runner;

    private double current;

    /**
     * @param storage  общее потокобезопасное хранилище
     * @param template датчик-образец: определяет id, тип, координаты, радиус и начальное значение
     * @param delayMs  задержка между показаниями, мс
     */
    public SensorWorker(SensorStorage storage, Sensor template, long delayMs) {
        if (storage == null || template == null) {
            throw new IllegalArgumentException("storage и template не могут быть null");
        }
        this.storage = storage;
        this.template = template.copy();
        this.current = this.template.getValue();
        setDelay(delayMs);
    }

    public void setDelay(long delayMs) {
        this.delayMs = Math.max(MIN_DELAY_MS, delayMs);
    }

    public long getDelay() {
        return delayMs;
    }

    public int getSensorId() {
        return template.getId();
    }

    public void setListener(ReadingListener listener) {
        this.listener = listener;
    }

    public boolean isRunning() {
        return running;
    }

    /** Просит воркер остановиться и прерывает текущий sleep. */
    public synchronized void stop() {
        running = false;
        if (runner != null && runner != Thread.currentThread()) runner.interrupt();
    }

    @Override
    public void run() {
        synchronized (this) {
            if (!running || runner != null) return;
            runner = Thread.currentThread();
        }
        try {
            while (running && !Thread.currentThread().isInterrupted()) {
                Sensor reading = nextReading();
                WriteResult result = storage.upsert(reading, System.currentTimeMillis());

                ReadingListener subscriber = listener;
                if (subscriber != null) {
                    try {
                        subscriber.onReading(reading, result);
                    } catch (RuntimeException e) {
                        LOG.log(Level.WARNING, "Ошибка подписчика датчика " + template.getId(), e);
                    }
                }
                if (running) Thread.sleep(delayMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            synchronized (this) {
                running = false;
                runner = null;
            }
        }
    }

    private Sensor nextReading() {
        current += (random.nextDouble() - 0.5) * 4.0;
        double p = random.nextDouble();
        Sensor reading = template.copy();
        reading.setValue(current);
        reading.setStatus(p < 0.02 ? "ERROR" : (p < 0.10 ? "WARNING" : "OK"));
        return reading;
    }
}
