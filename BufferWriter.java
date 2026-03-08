public class BufferWriter {

    private final RingBuffer buffer;
    private int totalWrites;

    public BufferWriter(RingBuffer buffer) {
        this.buffer = buffer;
        this.totalWrites = 0;
    }

    public void write(Object value) {
        buffer.write(value);
        totalWrites++;
    }

    public int getWriteCount() {
        return totalWrites;
    }
}
