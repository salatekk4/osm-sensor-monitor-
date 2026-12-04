package ru.miet.osmsensors.model;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SensorWorkerTest {
    @Test
    void detachesTemplateRejectsConcurrentRunAndInterruptsSleepOnStop() throws Exception {
        SensorStorage storage = new SensorStorage(1);
        Sensor template = SensorStorageTest.temperature(7, 20);
        SensorWorker worker = new SensorWorker(storage, template, 60_000);
        template.setX(0);
        CountDownLatch reading = new CountDownLatch(1);
        AtomicInteger notifications = new AtomicInteger();
        worker.setListener((sensor, result) -> {
            notifications.incrementAndGet();
            reading.countDown();
        });
        Thread first = new Thread(worker, "worker-test-1");
        Thread second = new Thread(worker, "worker-test-2");
        first.start();
        try {
            assertTrue(reading.await(3, TimeUnit.SECONDS));
            second.start();
            second.join(1_000);
            assertFalse(second.isAlive());
            assertEquals(1, notifications.get());
            assertEquals(37.6, storage.getById(7).getX());
        } finally {
            worker.stop();
            first.join(3_000);
            second.join(3_000);
        }
        assertFalse(first.isAlive());
        assertFalse(worker.isRunning());
        worker.run();
        assertEquals(1, notifications.get());
    }

    @Test
    void supportsStopBeforeStartAndExternalInterruption() throws Exception {
        SensorStorage storage = new SensorStorage(1);
        SensorWorker stopped = new SensorWorker(storage, SensorStorageTest.temperature(1, 10), 0);
        assertEquals(SensorWorker.MIN_DELAY_MS, stopped.getDelay());
        stopped.stop();
        stopped.run();
        assertEquals(0, storage.getCount());
        SensorWorker interrupted = new SensorWorker(storage, SensorStorageTest.temperature(1, 10), 60_000);
        CountDownLatch latch = new CountDownLatch(1);
        interrupted.setListener((sensor, result) -> latch.countDown());
        Thread thread = new Thread(interrupted, "interrupted-worker-test");
        thread.start();
        try {
            assertTrue(latch.await(3, TimeUnit.SECONDS));
        } finally {
            thread.interrupt();
            thread.join(3_000);
        }
        assertFalse(thread.isAlive());
        assertFalse(interrupted.isRunning());
    }
}
