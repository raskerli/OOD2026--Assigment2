public class BufferReader {

    private final String readerName;
    private final RingBuffer buffer;
    private int itemsRead;

    public BufferReader(String readerName, RingBuffer buffer) {
        this.readerName = readerName;
        this.buffer = buffer;
        this.itemsRead = 0;
    }

    public Object read() {
        int availableItems = buffer.getSize();

        if (itemsRead >= availableItems) {
            return null;
        }

        Object value = buffer.read(itemsRead);
        itemsRead++;
        return value;
    }

    public boolean hasNext() {
        return itemsRead < buffer.getSize();
    }

    public int getReadCount() {
        return itemsRead;
    }

    public String getName() {
        return readerName;
    }
}
