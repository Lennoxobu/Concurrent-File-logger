# Concurrent File Logger

## Overview

A thread-safe asynchronous logger built using the producer-consumer pattern.
It accepts log entries from multiple concurrent threads and writes them to
a single file in the order they were received.

## Usage

The logger is intended to be used inside a try-with-resources block, which
automatically calls `close()` and ensures all submitted logs are flushed
to disk before the file handle is released:

    try (FileLogger logger = new FileLoggerImpl(Path.of("app.log"))) {
        logger.log("user logged in");
        logger.log("payment processed");
    }

## API Design

The client does not need access to the internal workings of the logger, so
the public surface is defined by the `FileLogger` interface, which exposes
two methods: `log()` for submitting entries and `close()` for shutting down.
With try-with-resources, `close()` is called automatically , so callers really only
use one method.

The implementation has the following components:

1. **`FileLoggerImpl`** — the orchestrator. Owns the lifecycle of the
   writer, the queue, the consumer task, and the executor that runs it.
   Centralizing lifecycle here keeps responsibilities clear and allows
   dependencies to be injected into the consumer rather than constructed
   inside it.

2. **`FileWriterTask`** — the consumer. Runs on a single dedicated thread,
   draining the queue and writing each entry to the file. Exits when it
   receives the "poison-pill" or when its thread is interrupted.
   A per-line flush ensures each entry is on disk before the next is
   processed.

3. **Unbounded `LinkedBlockingQueue`** — the buffer between producers and
   the consumer. The queue is unbounded so that producers never block on `log()`,
   regardless of disk speed.

4. **Single-thread `ExecutorService`** — runs the consumer task. Using an executor gives clean lifecycle methods
   (`shutdown`, `awaitTermination`) for graceful shutdown.

5. **Poison pill** — a unique string reference added to the queue when
   `close()` is called. Because the queue is FIFO, the consumer drains
   any logs enqueued before the pill, guaranteeing
   that all entries submitted before `close()` reach the file.

## Design Decisions

- **Logs are plain strings.** As the task doesn't mention Log levels or structure of logs provided to keep it simple i
  went with strings

- **Unbounded queue.** I chose an unbounded `LinkedBlockingQueue` so
  that `log()` never blocks producers, satisfying the "minimize
  blocking" requirement. Although if producers consistently outpace disk throughput, this will eventually
  lead to `OutOfMemoryError`. But this is acceptable for a lot of entries a short time.


- **Per-line flush.** Each entry is flushed to the underlying stream
  immediately after writing. This prioritizes durability and ordering
  correctness over raw throughput: every entry returned from a
  successful `log()` reaches the file before the consumer processes
  the next. Combined with the unbounded queue, this lets callers
  invoke `log()` as often as they like while guaranteeing entries
  appear in the file in submission order. A batched-flush variant
  would be faster but could lose recent entries in a crash.


- **`log()` after `close()` throws `IllegalStateException`.** Misuse
  is surfaced loudly rather than silently dropped or buffered.

- **I/O errors during writing are logged to stderr; the consumer
  continues.** A single failed write does not disable the logger.

## Testing

Two tests cover the contract:

- A single-threaded smoke test to verify that the logger works.
- A concurrent test with 10 producers each submitting 500 log entries ,
  verifying the total count after `close()` returns (5,000 lines).

  