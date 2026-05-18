import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BufferReader.
 *
 * Untestable / known limitations (documented, not modified):
 *  - BufferReader.read() uses buffer.getSize() as a snapshot guard; if the
 *    writer advances past the reader's position between getSize() and read()
 *    in a multithreaded scenario the reader could silently miss items.  This
 *    is a design limitation of the source code and is noted here rather than
 *    tested, because reproducing it reliably in a unit test requires
 *    instrumentation of the source code which is not permitted.
 *  - BufferReader has no way to reset itemsRead; each test therefore creates
 *    a fresh reader instance.
 */
@DisplayName("BufferReader Unit Tests")
class BufferReaderTest {

    private RingBuffer buffer;
    private BufferWriter writer;

    @BeforeEach
    void setUp() {
        buffer = new RingBuffer(5);
        writer = new BufferWriter(buffer);
    }

    // ============================================================
    // 1. Constructor / Initial State
    // ============================================================

    @Nested
    @DisplayName("1. Constructor & Initial State")
    class InitialStateTests {

        @Test
        @DisplayName("Read count starts at zero")
        void readCountStartsAtZero() {
            BufferReader reader = new BufferReader("R", buffer);
            assertEquals(0, reader.getReadCount());
        }

        @Test
        @DisplayName("getName returns the name supplied at construction")
        void getNameReturnsCorrectName() {
            BufferReader reader = new BufferReader("Alice", buffer);
            assertEquals("Alice", reader.getName());
        }

        @Test
        @DisplayName("hasNext returns false on empty buffer")
        void hasNextFalseOnEmptyBuffer() {
            BufferReader reader = new BufferReader("R", buffer);
            assertFalse(reader.hasNext());
        }

        @Test
        @DisplayName("read returns null on empty buffer")
        void readReturnsNullOnEmptyBuffer() {
            BufferReader reader = new BufferReader("R", buffer);
            assertNull(reader.read());
        }
    }

    // ============================================================
    // 2. hasNext()
    // ============================================================

    @Nested
    @DisplayName("2. hasNext()")
    class HasNextTests {

        @Test
        @DisplayName("hasNext true when buffer has unread items")
        void hasNextTrueWhenUnreadItemsExist() {
            writer.write("A");
            BufferReader reader = new BufferReader("R", buffer);
            assertTrue(reader.hasNext());
        }

        @Test
        @DisplayName("hasNext false after reader exhausts all items")
        void hasNextFalseAfterAllItemsRead() {
            writer.write("A");
            writer.write("B");
            BufferReader reader = new BufferReader("R", buffer);
            reader.read();
            reader.read();
            assertFalse(reader.hasNext());
        }

        @Test
        @DisplayName("hasNext reflects new writes after reader was exhausted")
        void hasNextReflectsNewWritesAfterExhaustion() {
            writer.write("A");
            BufferReader reader = new BufferReader("R", buffer);
            reader.read();                    // exhaust current item
            assertFalse(reader.hasNext());
            writer.write("B");               // new data arrives
            assertTrue(reader.hasNext());
        }
    }

    // ============================================================
    // 3. read()
    // ============================================================

    @Nested
    @DisplayName("3. read()")
    class ReadTests {

        @Test
        @DisplayName("read returns items in insertion order")
        void readReturnsItemsInOrder() {
            writer.write("A");
            writer.write("B");
            writer.write("C");
            BufferReader reader = new BufferReader("R", buffer);
            assertEquals("A", reader.read());
            assertEquals("B", reader.read());
            assertEquals("C", reader.read());
        }

        @Test
        @DisplayName("read returns null when no more items available")
        void readReturnsNullWhenExhausted() {
            writer.write("A");
            BufferReader reader = new BufferReader("R", buffer);
            reader.read();
            assertNull(reader.read());
        }

        @Test
        @DisplayName("Read count increments on each successful read")
        void readCountIncrementsOnSuccess() {
            writer.write("A");
            writer.write("B");
            BufferReader reader = new BufferReader("R", buffer);
            reader.read();
            assertEquals(1, reader.getReadCount());
            reader.read();
            assertEquals(2, reader.getReadCount());
        }

        @Test
        @DisplayName("Read count does NOT increment when read returns null")
        void readCountDoesNotIncrementOnNull() {
            BufferReader reader = new BufferReader("R", buffer);
            reader.read();   // returns null — nothing to read
            assertEquals(0, reader.getReadCount());
        }

        @Test
        @DisplayName("Two readers on the same buffer are independent")
        void twoReadersAreIndependent() {
            writer.write("A");
            writer.write("B");
            writer.write("C");
            BufferReader r1 = new BufferReader("R1", buffer);
            BufferReader r2 = new BufferReader("R2", buffer);

            assertEquals("A", r1.read());
            assertEquals("A", r2.read());   // R2 starts from the beginning
            assertEquals("B", r1.read());
            assertEquals("B", r2.read());
        }

        @Test
        @DisplayName("Reader picks up items written after it started reading")
        void readerPicksUpLaterWrites() {
            writer.write("A");
            BufferReader reader = new BufferReader("R", buffer);
            assertEquals("A", reader.read());

            writer.write("B");
            assertTrue(reader.hasNext());
            assertEquals("B", reader.read());
        }

        @Test
        @DisplayName("Reader that starts late sees only items still in buffer")
        void lateReaderSeesOnlyItemsInBuffer() {
            // Fill buffer past capacity; only last 5 survive
            for (int i = 1; i <= 7; i++) writer.write(i);
            BufferReader lateReader = new BufferReader("Late", buffer);

            // Buffer now holds 3,4,5,6,7
            assertEquals(3, lateReader.read());
            assertEquals(4, lateReader.read());
            assertEquals(5, lateReader.read());
            assertEquals(6, lateReader.read());
            assertEquals(7, lateReader.read());
            assertFalse(lateReader.hasNext());
        }

        @Test
        @DisplayName("Reader handles full buffer read without errors")
        void readerHandlesFullBufferRead() {
            for (int i = 0; i < 5; i++) writer.write(i);
            BufferReader reader = new BufferReader("R", buffer);
            int count = 0;
            while (reader.hasNext()) {
                assertNotNull(reader.read());
                count++;
            }
            assertEquals(5, count);
        }
    }

    // ============================================================
    // 4. getReadCount()
    // ============================================================

    @Nested
    @DisplayName("4. getReadCount()")
    class ReadCountTests {

        @Test
        @DisplayName("Read count equals number of successful reads")
        void readCountEqualsSuccessfulReads() {
            writer.write("X");
            writer.write("Y");
            writer.write("Z");
            BufferReader reader = new BufferReader("R", buffer);
            while (reader.hasNext()) reader.read();
            assertEquals(3, reader.getReadCount());
        }

        @Test
        @DisplayName("Read count is not shared between different readers")
        void readCountNotSharedBetweenReaders() {
            writer.write("A");
            writer.write("B");
            BufferReader r1 = new BufferReader("R1", buffer);
            BufferReader r2 = new BufferReader("R2", buffer);

            r1.read(); r1.read();
            r2.read();

            assertEquals(2, r1.getReadCount());
            assertEquals(1, r2.getReadCount());
        }
    }

    // ============================================================
    // 5. getName()
    // ============================================================

    @Nested
    @DisplayName("5. getName()")
    class GetNameTests {

        @Test
        @DisplayName("getName returns name even after reads")
        void getNameAfterReads() {
            writer.write("A");
            BufferReader reader = new BufferReader("TestReader", buffer);
            reader.read();
            assertEquals("TestReader", reader.getName());
        }

        @Test
        @DisplayName("Different readers have different names")
        void differentReadersHaveDifferentNames() {
            BufferReader r1 = new BufferReader("Alpha", buffer);
            BufferReader r2 = new BufferReader("Beta", buffer);
            assertNotEquals(r1.getName(), r2.getName());
        }
    }

    // ============================================================
    // 6. Integration — Main scenario replay
    // ============================================================

    @Nested
    @DisplayName("6. Integration — Main scenario")
    class IntegrationTests {

        @Test
        @DisplayName("Reproduces the full Main.java demonstration without errors")
        void reproducesMainScenario() {
            // buffer capacity 5
            BufferWriter w = new BufferWriter(buffer);
            BufferReader readerA = new BufferReader("ReaderA", buffer);
            BufferReader readerB = new BufferReader("ReaderB", buffer);
            BufferReader readerC = new BufferReader("ReaderC", buffer);

            // Phase 1: write A, B, C
            w.write("A"); w.write("B"); w.write("C");

            // ReaderA reads A, B, C
            assertEquals("A", readerA.read());
            assertEquals("B", readerA.read());
            assertEquals("C", readerA.read());
            assertFalse(readerA.hasNext());

            // Phase 2: write D, E
            w.write("D"); w.write("E");

            // ReaderB reads A, B, C, D, E
            assertEquals("A", readerB.read());
            assertEquals("B", readerB.read());
            assertEquals("C", readerB.read());
            assertEquals("D", readerB.read());
            assertEquals("E", readerB.read());
            assertFalse(readerB.hasNext());

            // ReaderA continues from position 3 (D, E)
            assertEquals("D", readerA.read());
            assertEquals("E", readerA.read());
            assertFalse(readerA.hasNext());

            // Phase 3: write F, G, H, I, J  (overflows; A–E evicted)
            w.write("F"); w.write("G"); w.write("H");
            w.write("I"); w.write("J");

            // ReaderC starts late — should see only F, G, H, I, J
            assertEquals("F", readerC.read());
            assertEquals("G", readerC.read());
            assertEquals("H", readerC.read());
            assertEquals("I", readerC.read());
            assertEquals("J", readerC.read());
            assertFalse(readerC.hasNext());

            assertEquals(10, w.getWriteCount());
        }
    }
}
