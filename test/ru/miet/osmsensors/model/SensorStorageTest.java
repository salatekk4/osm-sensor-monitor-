package ru.miet.osmsensors.model;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SensorStorageTest {
    private final SensorStorage storage = new SensorStorage(2);

    static Sensor temperature(int id, double value) {
        return new TemperatureSensor(id, 37.6, 55.7, 120, value, "OK");
    }

    @Test
    void addsSearchesFiltersAndDeletes() throws Exception {
        Sensor cold = temperature(1, -30);
        Sensor gas = new GasSensor(2, 37, 55, 10, 78, "ERROR");
        storage.addUnique(cold);
        assertTrue(storage.add(gas));
        assertEquals(gas, storage.getById(2));
        assertArrayEquals(new Sensor[] {gas}, storage.findByType(" n2 "));
        assertArrayEquals(new Sensor[] {cold}, storage.findAlarmSensors());
        storage.deleteById(2);
        assertNull(storage.findById(2));
        assertThrows(SensorNotFoundException.class, () -> storage.deleteById(2));
    }

    @Test
    void rejectsNullDuplicateAcrossTypesAndOverflow() throws Exception {
        assertFalse(storage.add(null));
        assertThrows(IllegalArgumentException.class, () -> storage.addUnique(null));
        storage.addUnique(temperature(0, 20));
        Sensor duplicate = new GasSensor(0, 0, 0, 0, 0, "OK");
        assertFalse(storage.add(duplicate));
        assertThrows(DuplicateSensorException.class, () -> storage.addUnique(duplicate));
        storage.addUnique(temperature(1, 20));
        assertThrows(StorageFullException.class, () -> storage.addUnique(temperature(2, 20)));
        SensorStorage empty = new SensorStorage(0);
        assertFalse(empty.add(temperature(1, 0)));
        assertEquals(WriteResult.STORAGE_FULL, empty.upsert(temperature(1, 0), 0));
    }

    @Test
    void updatesOrRenamesAtomicallyAndPreservesOrder() throws Exception {
        storage.addUnique(temperature(1, 10));
        storage.addUnique(temperature(2, 20));
        assertThrows(DuplicateSensorException.class, () -> storage.updateById(1, temperature(2, 70)));
        assertEquals(10, storage.getById(1).getValue());
        assertEquals(20, storage.getById(2).getValue());
        Sensor edited = new Co2Sensor(3, 1, 2, 3, 1100, "OK");
        storage.updateById(1, edited);
        assertNull(storage.findById(1));
        assertEquals(edited, storage.getAll()[0]);
        assertEquals(2, storage.getAll()[1].getId());
        assertThrows(SensorNotFoundException.class, () -> storage.updateById(1, edited));
    }

    @Test
    void detachesInputsAndEveryQueryResult() throws Exception {
        Sensor source = temperature(1, 60);
        storage.addUnique(source);
        source.setValue(0);
        storage.getById(1).setValue(0);
        storage.findById(1).setValue(0);
        storage.getAll()[0].setValue(0);
        storage.findByType("T")[0].setValue(0);
        storage.findAlarmSensors()[0].setValue(0);
        assertEquals(60, storage.getById(1).getValue());
        Sensor updated = temperature(1, 70);
        storage.updateById(1, updated);
        updated.setValue(0);
        assertEquals(70, storage.getById(1).getValue());
    }

    @Test
    void bulkFailurePreservesDataAndTimestamps() throws Exception {
        assertEquals(WriteResult.ADDED, storage.upsert(temperature(1, 30), 100));
        assertThrows(DuplicateSensorException.class,
                () -> storage.addAllUnique(List.of(temperature(2, 1), temperature(1, 1))));
        assertThrows(DuplicateSensorException.class,
                () -> storage.replaceAllValidated(List.of(temperature(2, 1), temperature(2, 1))));
        assertThrows(StorageFullException.class,
                () -> storage.replaceAllValidated(List.of(temperature(2, 1), temperature(3, 1), temperature(4, 1))));
        assertThrows(IllegalArgumentException.class,
                () -> storage.replaceAllValidated(Arrays.asList(temperature(2, 1), null)));
        assertEquals(1, storage.getCount());
        assertEquals(WriteResult.STALE_IGNORED, storage.upsert(temperature(1, 50), 99));
        assertEquals(30, storage.getById(1).getValue());
    }

    @Test
    void bulkReplacementDetachesAndClearsOldTimestamps() throws Exception {
        storage.upsert(temperature(1, 20), 100);
        Sensor source = temperature(2, 30);
        storage.replaceAllValidated(List.of(source));
        source.setValue(0);
        assertNull(storage.findById(1));
        assertEquals(30, storage.getById(2).getValue());
        assertEquals(WriteResult.ADDED, storage.upsert(temperature(1, 10), 0));
        assertEquals(WriteResult.UPDATED, storage.upsert(temperature(1, 11), 0));
        assertEquals(11, storage.getById(1).getValue());
        storage.replaceAllValidated(List.of());
        assertEquals(0, storage.getCount());
    }
}
