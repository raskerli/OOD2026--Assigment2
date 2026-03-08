public class Main {

    public static void main(String[] args) {
        RingBuffer buffer = new RingBuffer(5);

        BufferWriter writer = new BufferWriter(buffer);

        BufferReader readerA = new BufferReader("ReaderA", buffer);
        BufferReader readerB = new BufferReader("ReaderB", buffer);
        BufferReader readerC = new BufferReader("ReaderC", buffer);

        System.out.println("=== Writer adds: A, B, C ===");
        writer.write("A");
        writer.write("B");
        writer.write("C");

        System.out.println("\n--- ReaderA starts ---");
        while (readerA.hasNext()) {
            System.out.println("ReaderA received: " + readerA.read());
        }

        System.out.println("\n=== Writer adds: D, E ===");
        writer.write("D");
        writer.write("E");

        System.out.println("\n--- ReaderB starts ---");
        while (readerB.hasNext()) {
            System.out.println("ReaderB received: " + readerB.read());
        }

        System.out.println("\n--- ReaderA continues ---");
        while (readerA.hasNext()) {
            System.out.println("ReaderA received: " + readerA.read());
        }

        System.out.println("\n=== Writer adds 5 more values: F, G, H, I, J ===");
        writer.write("F");
        writer.write("G");
        writer.write("H");
        writer.write("I");
        writer.write("J");

        System.out.println("\n--- ReaderC starts late ---");
        while (readerC.hasNext()) {
            System.out.println("ReaderC received: " + readerC.read());
        }

        System.out.println("\n=== Finished. Total written items: " + writer.getWriteCount() + " ===");
    }
}
