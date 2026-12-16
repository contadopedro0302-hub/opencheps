package com.opencheps.engine;

import org.junit.Test;

import java.io.PipedReader;
import java.io.PipedWriter;
import java.io.Reader;
import java.io.IOException;
import java.util.concurrent.TimeoutException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

public class UciOutputReaderTest {

    @Test public void blockedReadTimesOutAndLaterOutputCanBeRead() throws Exception {
        PipedWriter writer = new PipedWriter();
        UciOutputReader reader = new UciOutputReader(new PipedReader(writer));
        try {
            long start = System.nanoTime();
            try {
                reader.readLine(50);
                fail("Expected a bounded timeout");
            } catch (TimeoutException expected) {
                long elapsedMs = (System.nanoTime() - start) / 1_000_000;
                if (elapsedMs > 1000) fail("Timeout took too long: " + elapsedMs + " ms");
            }

            writer.write("uciok\n");
            writer.flush();
            assertEquals("uciok", reader.readLine(1000));
        } finally {
            reader.close();
            writer.close();
        }
    }

    @Test public void endOfStreamIsReportedInsteadOfBlocking() throws Exception {
        PipedWriter writer = new PipedWriter();
        UciOutputReader reader = new UciOutputReader(new PipedReader(writer));
        writer.close();
        try {
            assertNull(reader.readLine(1000));
        } finally {
            reader.close();
        }
    }

    @Test public void readerFailureIsPropagated() throws Exception {
        UciOutputReader reader = new UciOutputReader(new Reader() {
            @Override public int read(char[] buffer, int offset, int length) throws IOException {
                throw new IOException("simulated pipe failure");
            }
            @Override public void close() {}
        });
        try {
            try {
                reader.readLine(1000);
                fail("Expected the pipe error to propagate");
            } catch (IOException expected) {
                assertEquals("simulated pipe failure", expected.getMessage());
            }
        } finally {
            reader.close();
        }
    }
}
