package ru.miet.osmsensors.model;

import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/** Единые правила для датчика и его текстовых представлений. */
public final class SensorValidator {
    public static final Set<String> TYPES = Set.of("T", "CO2", "N2");
    public static final Set<String> STATUSES = Set.of("OK", "WARNING", "ERROR");

    private SensorValidator() {}

    static int requireId(int id) {
        if (id < 0) throw new IllegalArgumentException("ID не может быть отрицательным");
        return id;
    }

    static double requireLongitude(double value) {
        return requireRange(value, -180, 180, "Долгота WGS84 должна быть от −180 до 180°");
    }

    static double requireLatitude(double value) {
        return requireRange(value, -90, 90, "Широта WGS84 должна быть от −90 до 90°");
    }

    static double requireRadius(double value) {
        return requireRange(value, 0, Double.MAX_VALUE, "Радиус в метрах не может быть отрицательным");
    }

    static double requireValue(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Ожидалось конечное число");
        return value;
    }

    private static double requireRange(double value, double min, double max, String message) {
        requireValue(value);
        if (value < min || value > max) throw new IllegalArgumentException(message);
        return value;
    }

    static String requireType(String text) {
        String type = normalize(text);
        if (!TYPES.contains(type)) throw new IllegalArgumentException("Допустимы T, CO2, N2");
        return type;
    }

    static String requireStatus(String text) {
        String status = normalize(text);
        if (!STATUSES.contains(status)) throw new IllegalArgumentException("Допустимы OK, WARNING, ERROR");
        return status;
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
    }

    public static int parseId(String text) {
        int id;
        try {
            id = Integer.parseInt(text == null ? "" : text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ID должен быть целым числом", e);
        }
        return requireId(id);
    }

    private static double parseDouble(String text) {
        try {
            return Double.parseDouble(text == null ? "" : text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ожидалось число", e);
        }
    }

    private static <T> T check(ValidationResult result, String field, Supplier<T> parse) {
        try {
            return parse.get();
        } catch (IllegalArgumentException e) {
            result.add(field, e.getMessage());
            return null;
        }
    }

    private record Form(ValidationResult result, Integer id, Double x, Double y,
                        Double radius, Double value, String type, String status) {}

    private static Form parse(String id, String x, String y, String radius,
                              String value, String type, String status) {
        ValidationResult result = new ValidationResult();
        return new Form(result,
                check(result, "ID", () -> parseId(id)),
                check(result, "Долгота", () -> requireLongitude(parseDouble(x))),
                check(result, "Широта", () -> requireLatitude(parseDouble(y))),
                check(result, "Радиус", () -> requireRadius(parseDouble(radius))),
                check(result, "Значение", () -> requireValue(parseDouble(value))),
                check(result, "Тип", () -> requireType(type)),
                check(result, "Статус", () -> requireStatus(status)));
    }

    /** x — долгота, y — широта. */
    public static ValidationResult validate(String id, String x, String y, String radius,
                                            String value, String type, String status) {
        return parse(id, x, y, radius, value, type, status).result();
    }

    public static Sensor createSensor(String id, String x, String y, String radius,
                                      String value, String type, String status) {
        Form form = parse(id, x, y, radius, value, type, status);
        if (!form.result().isValid()) throw new IllegalArgumentException(form.result().toMessage());
        return SensorFactory.createSensor(form.id(), form.x(), form.y(), form.radius(),
                form.value(), form.type(), form.status());
    }
}
