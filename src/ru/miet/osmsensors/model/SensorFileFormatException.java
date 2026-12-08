package ru.miet.osmsensors.model;

/** Ошибка формата файла датчиков: строка не соответствует CSV-схеме. */
public class SensorFileFormatException extends Exception {
    public SensorFileFormatException(int lineNumber, String message) {
        super("Строка " + lineNumber + ": " + message);
    }

    public SensorFileFormatException(int lineNumber, String message, Throwable cause) {
        super("Строка " + lineNumber + ": " + message, cause);
    }
}
