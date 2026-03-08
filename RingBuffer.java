public class RingBuffer {

    private final Object[] elements;
    private final int capacity;
    private int nextWritePosition;
    private int currentSize;

    public RingBuffer(int capacity) {
        this.capacity = capacity;
        this.elements = new Object[capacity];
        this.nextWritePosition = 0;
        this.currentSize = 0;
    }

    public synchronized void write(Object value) {
        elements[nextWritePosition] = value;
        nextWritePosition = (nextWritePosition + 1) % capacity;

        if (currentSize < capacity) {
            currentSize++;
        }
    }

    public synchronized Object read(int logicalIndex) {
        if (logicalIndex < 0 || logicalIndex >= currentSize) {
            return null;
        }

        int firstValidIndex = (nextWritePosition - currentSize + capacity) % capacity;
        int realIndex = (firstValidIndex + logicalIndex) % capacity;
        return elements[realIndex];
    }

    public synchronized int getSize() {
        return currentSize;
    }

    public int getCapacity() {
        return capacity;
    }

    public synchronized int getWriteIndex() {
        return nextWritePosition;
    }
}
