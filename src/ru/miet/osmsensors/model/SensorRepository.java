package ru.miet.osmsensors.model;

import java.util.Collection;

/** Repository contract. Returned sensors are detached from stored state. */
public interface SensorRepository {
    Sensor findById(int id);
    Sensor[] findByType(String type);
    Sensor[] getAll();
    int getCount();
    int getCapacity();
    Sensor[] findAlarmSensors();
    void addUnique(Sensor s) throws DuplicateSensorException, StorageFullException;
    Sensor getById(int id) throws SensorNotFoundException;
    void updateById(int id, Sensor updatedSensor)
            throws SensorNotFoundException, DuplicateSensorException;
    void deleteById(int id) throws SensorNotFoundException;

    /** Adds the complete batch atomically, retaining the existing records. */
    void addAllUnique(Collection<? extends Sensor> sensors)
            throws DuplicateSensorException, StorageFullException;

    /** Replaces the complete batch atomically. Invalid input leaves the repository unchanged. */
    void replaceAllValidated(Collection<? extends Sensor> sensors)
            throws DuplicateSensorException, StorageFullException;
}
