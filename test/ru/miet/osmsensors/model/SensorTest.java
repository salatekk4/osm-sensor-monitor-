package ru.miet.osmsensors.model;

import java.util.HashSet;
import java.util.Set;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class SensorTest {
    @ParameterizedTest
    @CsvSource({"T,-20,false", "T,50,false", "T,50.001,true", "T,-20.001,true",
            "CO2,1000,false", "CO2,1000.001,true", "N2,80,false", "N2,80.001,true"})
    void validatesAlarmBoundariesSeparatelyFromStatus(String type, double value, boolean alarm) {
        Sensor sensor = SensorFactory.createSensor(0, -180, 90, 0, value, type, " ok ");
        assertEquals(alarm, sensor.isAlarm());
        assertEquals("OK", sensor.getStatus());
    }

    @ParameterizedTest
    @CsvSource({"T,TemperatureSensor","CO2,Co2Sensor","N2,GasSensor"})
    void createsExpectedSubtype(String type, String subtype) {
        Sensor sensor = SensorValidator.createSensor("1", "37,75", "-90", "0", "57,1", type, "warning");
        assertEquals(subtype, sensor.getClass().getSimpleName());
        assertEquals(37.75, sensor.getX());
        assertEquals(-90, sensor.getY());
        assertEquals(57.1, sensor.getValue());
        assertEquals("WARNING", sensor.getStatus());
    }

    @Test
    void rejectsInvalidConstructionForEverySubtype() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new TemperatureSensor(-1, 0, 0, 0, 1, "OK")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Co2Sensor(1, 181, 0, 0, 1, "OK")),
                () -> assertThrows(IllegalArgumentException.class, () -> new GasSensor(1, 0, 91, 0, 1, "OK")),
                () -> assertThrows(IllegalArgumentException.class, () -> new GasSensor(1, 0, 0, -1, 1, "OK")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Co2Sensor(1, 0, 0, 1, 1, null)),
                () -> assertThrows(IllegalArgumentException.class, () -> new GasSensor(1, 0, 0, 1, Double.NaN, "OK")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Infinity", "-Infinity", "NaN", "1e400", "", "abc"})
    void rejectsInvalidFormNumbers(String value) {
        assertThrows(IllegalArgumentException.class,
                () -> SensorValidator.createSensor("1", "0", "0", "0", value, "N2", "OK"));
    }

    @Test
    void reportsMissingFieldsInOneValidationResult() {
        ValidationResult result = SensorValidator.validate("2147483648", null, "", null, "1", "H2", null);
        assertEquals(Set.of("ID", "Долгота", "Широта", "Радиус", "Тип", "Статус"),
                result.getErrors().keySet());
    }

    @Test
    void rejectsInvalidMutationAndKeepsOriginalData() {
        Sensor s = new TemperatureSensor(1, 2, 3, 4, 5, "OK");
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> s.setY(-91)),
                () -> assertThrows(IllegalArgumentException.class, () -> s.setX(Double.NaN)),
                () -> assertThrows(IllegalArgumentException.class, () -> s.setRadius(Double.POSITIVE_INFINITY)),
                () -> assertThrows(IllegalArgumentException.class, () -> s.setValue(Double.NEGATIVE_INFINITY)),
                () -> assertThrows(IllegalArgumentException.class, () -> s.setStatus("offline")));
        assertEquals(2, s.getX());
        assertEquals(3, s.getY());
        assertEquals(4, s.getRadius());
        assertEquals(5, s.getValue());
        assertEquals("OK", s.getStatus());
    }

    @Test
    void preservesClassAndIdEqualityAfterUpdatesAndCopies() {
        Sensor s = new TemperatureSensor(1, 2, 3, 4, 5, "OK");
        Set<Sensor> set = new HashSet<>();
        set.add(s);
        int count = Sensor.getSensorCount();
        Sensor copy = s.copy();
        assertNotSame(s, copy);
        assertEquals(count, Sensor.getSensorCount());
        s.setValue(60);
        s.setX(-180);
        assertTrue(set.contains(s));
        assertTrue(set.contains(copy));
        assertEquals(s.hashCode(), copy.hashCode());
        assertNotEquals(s, new GasSensor(1, 2, 3, 4, 5, "OK"));
    }

    @Test
    void reproducesSeedAndGeneratesValidSnapshots() {
        Sensor[] a = new SensorFactory(new Random(42)).createSensors(50);
        Sensor[] b = new SensorFactory(new Random(42)).createSensors(50);
        for (int i = 0; i < a.length; i++) {
            assertEquals(i + 1, a[i].getId());
            assertEquals(a[i].getType(), b[i].getType());
            assertEquals(a[i].getX(), b[i].getX());
            assertEquals(a[i].getY(), b[i].getY());
            assertEquals(a[i].getRadius(), b[i].getRadius());
            assertEquals(a[i].getValue(), b[i].getValue());
            assertEquals(a[i].getStatus(), b[i].getStatus());
        }
    }
}
