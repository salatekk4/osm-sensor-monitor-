package ru.miet.osmsensors.model;

/** Датчик с таким id уже есть в хранилище. */
public class DuplicateSensorException extends Exception {
    public DuplicateSensorException(int sensorId) {
        super("Датчик с id=" + sensorId + " уже существует");
    }
}
