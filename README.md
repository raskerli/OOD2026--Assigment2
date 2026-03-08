# Ring Buffer Project

## Overview
This project demonstrates a simple ring buffer in Java with one writer and multiple independent readers. A ring buffer stores data in a fixed-size array and reuses array positions in a circular way. When the buffer becomes full, new values replace the oldest ones.

The program contains four classes:
- `RingBuffer`
- `BufferWriter`
- `BufferReader`
- `Main`

## How the Project Works
The writer places values into the shared buffer. Each reader keeps its own reading progress, so readers do not block each other and reading does not remove data from the buffer. Since the storage size is limited, older values can be overwritten when too many new values are written.

This means:
- one writer adds data
- many readers can read separately
- readers may read at different speeds
- slow readers can miss old data if it has already been overwritten

## Class Explanations

### 1. RingBuffer
`RingBuffer` is the main storage class of the project. It keeps the data inside a fixed-size array and manages circular writing.

#### Responsibilities
- store elements in a fixed-capacity array
- keep track of the next write position
- track how many valid elements are currently available
- return values based on their logical reading order

#### Important Fields
- `elements`: array used to store objects
- `capacity`: maximum size of the buffer
- `nextWritePosition`: array index where the next value will be inserted
- `currentSize`: number of valid values currently stored

#### Main Methods
- `write(Object value)`
  - inserts a new value into the buffer
  - moves the write position forward
  - overwrites the oldest data if the buffer is already full

- `read(int logicalIndex)`
  - reads an item according to logical order, not raw array position
  - returns `null` if the requested index is invalid

- `getSize()`
  - returns the number of valid items currently stored

- `getCapacity()`
  - returns the total buffer capacity

- `getWriteIndex()`
  - returns the position where the next write will happen

#### Why `synchronized` is used
Some methods in this class are marked as `synchronized` so that shared data is accessed safely. This helps avoid inconsistent results when multiple objects use the same buffer.

---

### 2. BufferWriter
`BufferWriter` is a helper class responsible for writing values into the ring buffer.

#### Responsibilities
- send values to the shared `RingBuffer`
- count how many total write operations have been performed

#### Important Fields
- `buffer`: reference to the shared ring buffer
- `totalWrites`: stores the number of values written by this writer

#### Main Methods
- `write(Object value)`
  - passes the value to the buffer
  - increases the write counter

- `getWriteCount()`
  - returns the total number of written values

#### Why this class exists
This class separates writing logic from the buffer itself. The buffer handles storage, while the writer handles writing activity and statistics.

---

### 3. BufferReader
`BufferReader` represents one independent reader. Every reader has its own reading progress.

#### Responsibilities
- read unread values from the shared buffer
- remember how many items this specific reader has already consumed
- allow multiple readers to work independently from one another

#### Important Fields
- `readerName`: identifies the reader
- `buffer`: reference to the shared ring buffer
- `itemsRead`: number of items already read by this reader

#### Main Methods
- `read()`
  - returns the next unread item for this reader
  - returns `null` if there is nothing new available
  - increases the reader's progress after a successful logical read

- `hasNext()`
  - checks whether more unread data exists for this reader

- `getReadCount()`
  - returns how many items this reader has read

- `getName()`
  - returns the reader name

#### Important behavior
Reading does not remove items from the buffer. Because of that, several readers can access the same stored values. However, if the writer overwrites old values before a reader reaches them, that reader may miss some data.

---

### 4. Main
`Main` is the driver class that demonstrates how the system works.

#### What it does
- creates a ring buffer with capacity 5
- creates one writer
- creates three readers
- writes values into the buffer in stages
- shows that readers can read at different times
- demonstrates overwrite behavior after the buffer becomes full

#### Demonstration flow
1. The writer inserts `A`, `B`, and `C`
2. `ReaderA` reads those values
3. The writer inserts `D` and `E`
4. `ReaderB` reads all currently available values
5. `ReaderA` continues from its previous position
6. The writer inserts `F`, `G`, `H`, `I`, and `J`
7. `ReaderC` starts late and may miss older values because of overwriting

## File List
- `RingBuffer.java`: shared circular storage
- `BufferWriter.java`: single writer logic
- `BufferReader.java`: reader logic with independent progress
- `Main.java`: example execution

## How to Compile and Run
Use these commands in the terminal:

```bash
javac Main.java RingBuffer.java BufferWriter.java BufferReader.java
java Main
```

## Expected Learning Points
This project helps explain:
- circular array behavior
- overwrite logic in fixed-size buffers
- single-writer design
- multiple independent readers
- separation of responsibilities between classes

## Notes
This implementation is useful as a simple educational example. In larger real-world systems, ring buffers may include more advanced synchronization, sequence tracking, and stronger support for concurrent processing.
