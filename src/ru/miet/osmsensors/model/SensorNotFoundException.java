package ru.miet.osmsensors.model;

/** Датчик с таким id не найден в хранилище. */
public class SensorNotFoundException extends Exception {
    public SensorNotFoundException(int sensorId) {
        super("Датчик с id=" + sensorId + " не найден");
    }
}
