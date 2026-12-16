package com.opencheps.engine;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class UciOutputReader implements Closeable {

    private static final Object END_OF_STREAM = new Object();

    private final BufferedReader reader;
    private final BlockingQueue<Object> lines = new LinkedBlockingQueue<>();
    private final ExecutorService readerExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "stockfish-stdout");
        thread.setDaemon(true);
        return thread;
    });

    UciOutputReader(Reader reader) {
        this.reader = reader instanceof BufferedReader
                ? (BufferedReader) reader : new BufferedReader(reader);
        readerExecutor.execute(() -> {
            try {
                String line;
                while ((line = this.reader.readLine()) != null) {
                    lines.put(line);
                }
                lines.offer(END_OF_STREAM);
            } catch (IOException e) {
                lines.offer(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                lines.offer(e);
            }
        });
    }

    String readLine(long timeoutMs) throws IOException, InterruptedException, TimeoutException {
        Object result = lines.poll(timeoutMs, TimeUnit.MILLISECONDS);
        if (result == null) throw new TimeoutException("Timed out waiting for Stockfish output");
        if (result == END_OF_STREAM) return null;
        if (result instanceof IOException) throw (IOException) result;
        if (result instanceof InterruptedException) throw (InterruptedException) result;
        return (String) result;
    }

    @Override public void close() throws IOException {
        readerExecutor.shutdownNow();
        reader.close();
    }
}
