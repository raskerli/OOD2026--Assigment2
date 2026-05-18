import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RingBuffer.
 *
 * Untestable / known limitations (documented, not fixed):
 *  - There is no way to observe overwritten data through the public API once
 *    the buffer is full and new writes arrive, because getSize() never exceeds
 *    capacity and read(logicalIndex) only covers valid slots.  Tests that must
 *    rely on overwrite behaviour therefore verify the *observable* state, not
 *    the internal array positions.
 *  - RingBuffer does not expose a reset/clear method, so each test creates a
 *    fresh instance.
 *  - Concurrent-safety of the synchronized methods is exercised with a simple
 *    multi-thread smoke test; exhaustive race-condition testing is out of scope
 *    for a single-process unit test suite.
 */
@DisplayName("RingBuffer Unit Tests")
class RingBufferTest {

    // ------------------------------------------------------------------ setup

    private RingBuffer buffer;

    @BeforeEach
    void setUp() {
        buffer = new RingBuffer(5);
    }

    // ============================================================
    // 1. Constructor / Initial State
    // ============================================================

    @Nested
    @DisplayName("1. Constructor & Initial State")
    class ConstructorTests {

        @Test
        @DisplayName("Capacity is set correctly")
        void capacityIsSetCorrectly() {
            assertEquals(5, buffer.getCapacity());
        }

        @Test
        @DisplayName("Initial size is zero")
        void initialSizeIsZero() {
            assertEquals(0, buffer.getSize());
        }

        @Test
        @DisplayName("Initial write index is zero")
        void initialWriteIndexIsZero() {
            assertEquals(0, buffer.getWriteIndex());
        }

        @Test
        @DisplayName("Reading from empty buffer returns null")
        void readFromEmptyBufferReturnsNull() {
            assertNull(buffer.read(0));
        }

        @Test
        @DisplayName("Buffer with capacity 1 is valid")
        void capacityOneBuffer() {
            RingBuffer tiny = new RingBuffer(1);
            assertEquals(1, tiny.getCapacity());
            assertEquals(0, tiny.getSize());
        }
    }

    // ============================================================
    // 2. Write Behaviour
    // ============================================================

    @Nested
    @DisplayName("2. Write Behaviour")
    class WriteTests {

        @Test
        @DisplayName("Single write increases size to 1")
        void singleWriteIncreasesSize() {
            buffer.write("X");
            assertEquals(1, buffer.getSize());
        }

        @Test
        @DisplayName("Writing up to capacity grows size correctly")
        void writeUpToCapacityGrowsSize() {
            for (int i = 0; i < 5; i++) {
                buffer.write(i);
                assertEquals(i + 1, buffer.getSize());
            }
        }

        @Test
        @DisplayName("Size does not exceed capacity on overflow")
        void sizeDoesNotExceedCapacity() {
            for (int i = 0; i < 10; i++) {
                buffer.write(i);
            }
            assertEquals(5, buffer.getSize());
        }

        @Test
        @DisplayName("Write index wraps around correctly after full capacity")
        void writeIndexWrapsAround() {
            for (int i = 0; i < 5; i++) buffer.write(i);
            // After 5 writes into a size-5 buffer the next slot is index 0 again
            assertEquals(0, buffer.getWriteIndex());
        }

        @Test
        @DisplayName("Write index advances by one per write")
        void writeIndexAdvancesPerWrite() {
            buffer.write("a");
            assertEquals(1, buffer.getWriteIndex());
            buffer.write("b");
            assertEquals(2, buffer.getWriteIndex());
        }

        @Test
        @DisplayName("Null value can be written")
        void nullValueCanBeWritten() {
            buffer.write(null);
            assertEquals(1, buffer.getSize());
            assertNull(buffer.read(0));
        }

        @Test
        @DisplayName("Different object types can be stored")
        void differentTypesCanBeStored() {
            buffer.write(42);
            buffer.write("hello");
            buffer.write(3.14);
            assertEquals(3, buffer.getSize());
            assertEquals(42,     buffer.read(0));
            assertEquals("hello",buffer.read(1));
            assertEquals(3.14,   buffer.read(2));
        }
    }

    // ============================================================
    // 3. Read Behaviour
    // ============================================================

    @Nested
    @DisplayName("3. Read Behaviour")
    class ReadTests {

        @Test
        @DisplayName("Read returns values in insertion order")
        void readReturnsValuesInInsertionOrder() {
            buffer.write("A");
            buffer.write("B");
            buffer.write("C");
            assertEquals("A", buffer.read(0));
            assertEquals("B", buffer.read(1));
            assertEquals("C", buffer.read(2));
        }

        @Test
        @DisplayName("Read with negative index returns null")
        void readNegativeIndexReturnsNull() {
            buffer.write("A");
            assertNull(buffer.read(-1));
        }

        @Test
        @DisplayName("Read with index equal to size returns null")
        void readIndexEqualToSizeReturnsNull() {
            buffer.write("A");
            assertNull(buffer.read(1));   // size is 1, valid indices are 0 only
        }

        @Test
        @DisplayName("Read with index beyond size returns null")
        void readIndexBeyondSizeReturnsNull() {
            buffer.write("A");
            assertNull(buffer.read(99));
        }

        @Test
        @DisplayName("Read does not consume / remove the item")
        void readIsNonDestructive() {
            buffer.write("A");
            assertEquals("A", buffer.read(0));
            assertEquals("A", buffer.read(0));  // still there
            assertEquals(1, buffer.getSize());
        }

        @Test
        @DisplayName("After overflow only the newest capacity items are readable")
        void afterOverflowNewestItemsAreReadable() {
            // Write 7 items into a capacity-5 buffer; oldest 2 are overwritten
            for (int i = 1; i <= 7; i++) buffer.write(i);
            // Logical index 0 should now be 3 (the oldest surviving item)
            assertEquals(3, buffer.read(0));
            assertEquals(4, buffer.read(1));
            assertEquals(5, buffer.read(2));
            assertEquals(6, buffer.read(3));
            assertEquals(7, buffer.read(4));
        }

        @Test
        @DisplayName("Read on full buffer at last valid index works")
        void readAtLastValidIndex() {
            buffer.write("A");
            buffer.write("B");
            buffer.write("C");
            buffer.write("D");
            buffer.write("E");
            assertEquals("E", buffer.read(4));
        }
    }

    // ============================================================
    // 4. getSize / getCapacity / getWriteIndex
    // ============================================================

    @Nested
    @DisplayName("4. Metadata Methods")
    class MetadataTests {

        @Test
        @DisplayName("getCapacity is immutable — stays the same after many writes")
        void capacityDoesNotChange() {
            for (int i = 0; i < 20; i++) buffer.write(i);
            assertEquals(5, buffer.getCapacity());
        }

        @Test
        @DisplayName("getSize reflects number of valid items, capped at capacity")
        void getSizeReflectsValidItems() {
            assertEquals(0, buffer.getSize());
            buffer.write("x");
            assertEquals(1, buffer.getSize());
            buffer.write("y");
            assertEquals(2, buffer.getSize());
        }

        @Test
        @DisplayName("getWriteIndex reflects circular position after overflow")
        void writeIndexAfterOverflow() {
            for (int i = 0; i < 7; i++) buffer.write(i);
            // 7 % 5 = 2
            assertEquals(2, buffer.getWriteIndex());
        }
    }

    // ============================================================
    // 5. Concurrency Smoke Test
    // ============================================================

    @Nested
    @DisplayName("5. Concurrency Smoke Test")
    class ConcurrencyTests {

        @Test
        @DisplayName("Concurrent writes do not throw exceptions and leave valid state")
        void concurrentWritesDoNotCorruptState() throws InterruptedException {
            RingBuffer shared = new RingBuffer(10);
            Thread t1 = new Thread(() -> {
                for (int i = 0; i < 100; i++) shared.write("T1-" + i);
            });
            Thread t2 = new Thread(() -> {
                for (int i = 0; i < 100; i++) shared.write("T2-" + i);
            });
            t1.start();
            t2.start();
            t1.join();
            t2.join();

            // After 200 writes into a 10-slot buffer the size must be exactly 10
            assertEquals(10, shared.getSize());
            // Write index must be 200 % 10 = 0
            assertEquals(0, shared.getWriteIndex());
        }
    }
}
