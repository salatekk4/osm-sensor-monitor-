package ru.miet.osmsensors.model;

import java.util.concurrent.atomic.AtomicInteger;

public abstract sealed class Sensor implements Cloneable
        permits TemperatureSensor, Co2Sensor, GasSensor {
    private static final AtomicInteger sensorCount = new AtomicInteger();
    private final int id;
    private double x, y, radius, value;
    private String status;

    protected Sensor(int id, double x, double y, double radius, double value, String status) {
        this.id = SensorValidator.requireId(id);
        this.x = SensorValidator.requireLongitude(x);
        this.y = SensorValidator.requireLatitude(y);
        this.radius = SensorValidator.requireRadius(radius);
        this.value = SensorValidator.requireValue(value);
        this.status = SensorValidator.requireStatus(status);
        sensorCount.incrementAndGet();
    }

    public abstract String getType();
    public abstract boolean isAlarm();
    public static int getSensorCount() { return sensorCount.get(); }

    /**
     * Detached copy preserving the concrete subtype. Current sensor fields are
     * primitives and immutable Strings. If the hierarchy gains mutable reference
     * fields, copy them here as well.
     * Copying does not invoke a constructor or increment the creation counter.
     * The snapshot is synchronized with field updates.
     */
    public final synchronized Sensor copy() {
        try {
            return (Sensor) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public int getId() { return id; }
    public synchronized double getX() { return x; }
    public synchronized void setX(double x) { this.x = SensorValidator.requireLongitude(x); }
    public synchronized double getY() { return y; }
    public synchronized void setY(double y) { this.y = SensorValidator.requireLatitude(y); }
    public synchronized double getRadius() { return radius; }
    public synchronized void setRadius(double radius) { this.radius = SensorValidator.requireRadius(radius); }
    public synchronized double getValue() { return value; }
    public synchronized void setValue(double value) { this.value = SensorValidator.requireValue(value); }
    public synchronized String getStatus() { return status; }
    public synchronized void setStatus(String status) { this.status = SensorValidator.requireStatus(status); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return id == ((Sensor) o).id;
    }

    @Override
    public int hashCode() { return Integer.hashCode(id); }

    @Override
    public synchronized String toString() {
        return String.format(
            "ID: %-3d | Тип: %-3s | Позиция: (%6.2f; %6.2f) | Радиус: %5.2f | Значение: %6.2f | Статус: %-7s | Авария: %s",
            id, getType(), x, y, radius, value, status, isAlarm() ? "ДА" : "нет");
    }
}
