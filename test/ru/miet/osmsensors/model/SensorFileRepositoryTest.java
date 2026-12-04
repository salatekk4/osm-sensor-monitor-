package ru.miet.osmsensors.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class SensorFileRepositoryTest {
    @TempDir Path temp;

    @Test
    void roundTripsAllFieldsAndSupportsAtomicReplacement() throws Exception {
        Path path = temp.resolve("nested/sensors.csv");
        SensorFileRepository files = new SensorFileRepository(path);
        SensorRepository storage = new SensorStorage(2);
        storage.addUnique(new Co2Sensor(7, 37.623456789, 55.755123459, 0.125, 1000.0000001, "warning"));
        files.saveAll(storage);
        assertEquals(SensorFileRepository.HEADER, Files.readAllLines(path).get(0));
        SensorRepository loaded = new SensorStorage(2);
        loaded.addUnique(SensorStorageTest.temperature(1, 20));
        files.loadReplacingInto(loaded);
        Sensor result = loaded.getById(7);
        assertInstanceOf(Co2Sensor.class, result);
        assertEquals(37.623456789, result.getX());
        assertEquals(55.755123459, result.getY());
        assertEquals(0.125, result.getRadius());
        assertEquals(1000.0000001, result.getValue());
        assertEquals("WARNING", result.getStatus());
        assertTrue(result.isAlarm());
        assertNull(loaded.findById(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2,T,0,90.01,0,20,OK", "2,T,0,0,0,NaN,OK", "2,T,0,0,0,20,",
            "2,T,0,0,0,20", "2,XX,0,0,0,20,OK", "1,CO2,0,0,0,20,OK", "x,T,0,0,0,20,OK"})
    void reportsInvalidLineAndKeepsCurrentStorage(String row) throws Exception {
        Path path = temp.resolve("bad.csv");
        Files.writeString(path, SensorFileRepository.HEADER + "\n1,T,0,0,0,20,OK\n" + row + "\n");
        SensorFileRepository files = new SensorFileRepository(path);
        SensorRepository storage = new SensorStorage(4);
        storage.addUnique(SensorStorageTest.temperature(9, 60));
        SensorFileFormatException error = assertThrows(SensorFileFormatException.class,
                () -> files.loadReplacingInto(storage));
        assertEquals(3, error.getLineNumber());
        assertEquals(1, storage.getCount());
        assertEquals(60, storage.getById(9).getValue());
    }

    @Test
    void rejectsMalformedUtf8AndMissingFileButAcceptsEmptyCsv() throws Exception {
        Path path = temp.resolve("sensors.csv");
        SensorFileRepository files = new SensorFileRepository(path);
        SensorRepository storage = new SensorStorage(2);
        storage.addUnique(SensorStorageTest.temperature(1, 20));
        assertThrows(NoSuchFileException.class, () -> files.loadReplacingInto(storage));
        Files.write(path, new byte[] {(byte) 0xc3, 0x28});
        assertThrows(IOException.class, () -> files.loadReplacingInto(storage));
        assertEquals(1, storage.getCount());
        Files.writeString(path, "");
        files.loadReplacingInto(storage);
        assertEquals(0, storage.getCount());
    }

    @Test
    void readsLegacyHeaderlessCsvWithBomAndComments() throws Exception {
        Path path = temp.resolve("legacy.csv");
        Files.writeString(path, "\uFEFF# comment\r\n\r\n0,t,180,-90,0,-20,ok\r\n", StandardCharsets.UTF_8);
        Sensor result = new SensorFileRepository(path).readRequired().get(0);
        assertEquals(0, result.getId());
        assertEquals(180, result.getX());
        assertEquals(-90, result.getY());
    }

    @Test
    void rejectedFileUpdatePreservesPreviousBytesAndFailedMoveCleansTemporaryFile() throws Exception {
        Path path = temp.resolve("sensors.csv");
        SensorFileRepository files = new SensorFileRepository(path);
        files.add(SensorStorageTest.temperature(1, 20));
        byte[] before = Files.readAllBytes(path);
        assertThrows(DuplicateSensorException.class, () -> files.add(SensorStorageTest.temperature(1, 60)));
        assertArrayEquals(before, Files.readAllBytes(path));

        Path directory = Files.createDirectory(temp.resolve("directory.csv"));
        Path marker = Files.writeString(directory.resolve("keep.txt"), "keep");
        assertThrows(IOException.class, () -> new SensorFileRepository(directory).saveAll(new SensorStorage()));
        assertEquals("keep", Files.readString(marker));
        try (var entries = Files.list(temp)) {
            assertTrue(entries.noneMatch(entry -> entry.getFileName().toString().startsWith(".sensor-")));
        }
    }
}
