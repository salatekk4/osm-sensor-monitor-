package ru.miet.osmsensors.model;

import java.util.concurrent.atomic.AtomicInteger;

public abstract sealed class Sensor implements Cloneable
        permits TemperatureSensor, Co2Sensor, GasSensor {
    private static final AtomicInteger sensorCount = new AtomicInteger();
    private final int id;
    private final double x, y, radius;
    private final String status;
    private double value;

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
     * The snapshot is synchronized with reading updates.
     */
    public final synchronized Sensor copy() {
        try {
            return (Sensor) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public int getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getRadius() { return radius; }
    public synchronized double getValue() { return value; }
    public synchronized void setValue(double value) { this.value = SensorValidator.requireValue(value); }
    public String getStatus() { return status; }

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
