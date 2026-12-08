package ru.miet.osmsensors.model;

/** Сводка замеров для одной коллекции и одного размера. */
public class ExperimentResult {
    private final String collectionName;
    private final int size;
    private final long totalAddNanos;
    private final long totalRemoveNanos;
    private final int removeCount;

    ExperimentResult(String collectionName, int size, long totalAddNanos,
                     long totalRemoveNanos, int removeCount) {
        this.collectionName = collectionName;
        this.size = size;
        this.totalAddNanos = totalAddNanos;
        this.totalRemoveNanos = totalRemoveNanos;
        this.removeCount = removeCount;
    }

    public String getCollectionName() { return collectionName; }
    public int getSize() { return size; }
    public long getTotalAddNanos() { return totalAddNanos; }
    public long getTotalRemoveNanos() { return totalRemoveNanos; }
    public double getAverageAddNanos() { return (double) totalAddNanos / size; }
    public double getAverageRemoveNanos() { return (double) totalRemoveNanos / removeCount; }

    @Override
    public String toString() {
        return String.format(
                "%s, размер %d: add (всего %d нс, среднее %.1f нс), remove (всего %d нс, среднее %.1f нс)",
                collectionName, size, totalAddNanos, getAverageAddNanos(),
                totalRemoveNanos, getAverageRemoveNanos());
    }
}
