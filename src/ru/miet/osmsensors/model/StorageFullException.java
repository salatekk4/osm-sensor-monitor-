package ru.miet.osmsensors.model;

/** В хранилище нет свободного места. */
public class StorageFullException extends Exception {
    public StorageFullException(int capacity) {
        super("Хранилище заполнено (ёмкость " + capacity + ")");
    }
}
