package ru.miet.osmsensors.model;

/** Immutable WGS84 position in decimal degrees. Constructor order: latitude, longitude. */
public final class GeoPosition {
    public static final double WEB_MERCATOR_MAX_LATITUDE = 85.0511287798066;
    private final double latitude;
    private final double longitude;

    public GeoPosition(double latitude, double longitude) {
        this.latitude = SensorValidator.requireLatitude(latitude);
        this.longitude = SensorValidator.requireLongitude(longitude);
    }

    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isWebMercatorSupported() {
        return Math.abs(latitude) <= WEB_MERCATOR_MAX_LATITUDE;
    }

    /** Explicit adapter only: legacy x=longitude, y=latitude. No migration or guessing. */
    public static GeoPosition fromSensor(Sensor sensor) {
        if (sensor == null) throw new IllegalArgumentException("Sensor must not be null");
        return new GeoPosition(sensor.getY(), sensor.getX());
    }
}
