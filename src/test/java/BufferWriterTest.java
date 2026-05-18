import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BufferWriter.
 *
 * Untestable / known limitations:
 *  - BufferWriter.write() delegates entirely to RingBuffer; testing its side
 *    effects therefore requires reading back through the shared RingBuffer.
 *    This is an integration-style assertion but is unavoidable given the API.
 */
@DisplayName("BufferWriter Unit Tests")
class BufferWriterTest {

    private RingBuffer buffer;
    private BufferWriter writer;

    @BeforeEach
    void setUp() {
        buffer = new RingBuffer(5);
        writer = new BufferWriter(buffer);
    }

    // ============================================================
    // 1. Initial State
    // ============================================================

    @Nested
    @DisplayName("1. Initial State")
    class InitialStateTests {

        @Test
        @DisplayName("Write count starts at zero")
        void writeCountStartsAtZero() {
            assertEquals(0, writer.getWriteCount());
        }
    }

    // ============================================================
    // 2. write() behaviour
    // ============================================================

    @Nested
    @DisplayName("2. write() Behaviour")
    class WriteTests {

        @Test
        @DisplayName("Write count increments after each write")
        void writeCountIncrementsAfterEachWrite() {
            writer.write("A");
            assertEquals(1, writer.getWriteCount());
            writer.write("B");
            assertEquals(2, writer.getWriteCount());
            writer.write("C");
            assertEquals(3, writer.getWriteCount());
        }

        @Test
        @DisplayName("Write count increments even after buffer overflows")
        void writeCountKeepsGrowingBeyondCapacity() {
            for (int i = 0; i < 10; i++) writer.write(i);
            assertEquals(10, writer.getWriteCount());
        }

        @Test
        @DisplayName("Written value is visible in the buffer")
        void writtenValueIsVisibleInBuffer() {
            writer.write("Hello");
            assertEquals("Hello", buffer.read(0));
        }

        @Test
        @DisplayName("Multiple written values are stored in order")
        void multipleWritesStoredInOrder() {
            writer.write("X");
            writer.write("Y");
            writer.write("Z");
            assertEquals("X", buffer.read(0));
            assertEquals("Y", buffer.read(1));
            assertEquals("Z", buffer.read(2));
        }

        @Test
        @DisplayName("Writing null is accepted and counted")
        void writingNullIsAccepted() {
            writer.write(null);
            assertEquals(1, writer.getWriteCount());
            assertNull(buffer.read(0));
        }

        @Test
        @DisplayName("Writing integer values works")
        void writingIntegerValues() {
            writer.write(100);
            writer.write(200);
            assertEquals(100, buffer.read(0));
            assertEquals(200, buffer.read(1));
        }

        @Test
        @DisplayName("Buffer size matches write count up to capacity")
        void bufferSizeMatchesWriteCountUpToCapacity() {
            for (int i = 1; i <= 5; i++) {
                writer.write(i);
                assertEquals(i, buffer.getSize());
            }
        }

        @Test
        @DisplayName("Buffer size stays at capacity after overflow")
        void bufferSizeStaysAtCapacityAfterOverflow() {
            for (int i = 0; i < 10; i++) writer.write(i);
            assertEquals(5, buffer.getSize());
        }
    }

    // ============================================================
    // 3. getWriteCount()
    // ============================================================

    @Nested
    @DisplayName("3. getWriteCount()")
    class WriteCountTests {

        @Test
        @DisplayName("Write count is independent of buffer capacity")
        void writeCountIndependentOfCapacity() {
            // Buffer holds only 5 items but writer tracks all 20
            for (int i = 0; i < 20; i++) writer.write(i);
            assertEquals(20, writer.getWriteCount());
        }

        @Test
        @DisplayName("Write count does not reset after overflow")
        void writeCountDoesNotResetAfterOverflow() {
            for (int i = 0; i < 6; i++) writer.write(i);   // one past capacity
            assertEquals(6, writer.getWriteCount());
        }
    }
}
