package com.opencheps.engine;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.util.Log;

import java.io.BufferedWriter;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class StockfishEngine {

    public static class Pv {
        public final String uci;
        public final int cp;
        public final boolean mate;
        public Pv(String uci, int cp, boolean mate) {
            this.uci = uci; this.cp = cp; this.mate = mate;
        }
    }

    private static final String TAG = "OC/Engine";
    private static final long ANALYSIS_GRACE_MS = 5000;

    private Process proc;
    private BufferedWriter in;
    private UciOutputReader out;
    private volatile boolean ready;
    private int currentMultiPv;

    public synchronized void start(Context ctx) throws Exception {
        if (ready) return;
        ApplicationInfo ai = ctx.getApplicationInfo();
        File bin = new File(ai.nativeLibraryDir, "libstockfish.so");
        if (!bin.exists()) throw new IllegalStateException("Stockfish binary missing at " + bin);

        try {
            ProcessBuilder pb = new ProcessBuilder(bin.getAbsolutePath());
            pb.redirectErrorStream(true);
            pb.directory(ctx.getFilesDir());
            proc = pb.start();
            in = new BufferedWriter(new OutputStreamWriter(
                    proc.getOutputStream(), StandardCharsets.UTF_8));
            out = new UciOutputReader(new InputStreamReader(
                    proc.getInputStream(), StandardCharsets.UTF_8));

            send("uci");
            waitFor("uciok", 6000);
            send("setoption name Threads value 2");
            send("setoption name Hash value 48");
            send("setoption name Move Overhead value 100");
            send("setoption name UCI_LimitStrength value false");
            send("setoption name Ponder value false");
            setMultiPv(3);
            send("isready");
            waitFor("readyok", 6000);
            ready = true;
            Log.i(TAG, "Stockfish ready: " + bin.getAbsolutePath());
        } catch (Exception e) {
            stopProcess();
            throw e;
        }
    }

    public synchronized List<Pv> topMoves(String fen, int movetimeMs, int multiPv)
            throws Exception {
        if (!ready) throw new IllegalStateException("engine not started");
        if (fen == null || fen.trim().isEmpty()) throw new IllegalArgumentException("FEN is empty");
        if (fen.indexOf('\n') >= 0 || fen.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("FEN must be a single line");
        }
        if (movetimeMs < 1 || movetimeMs > 60000) {
            throw new IllegalArgumentException("movetime must be between 1 and 60000 ms");
        }
        if (multiPv < 1 || multiPv > 3) throw new IllegalArgumentException("MultiPV must be 1..3");

        try {
            setMultiPv(multiPv);
            send("ucinewgame");
            send("position fen " + fen);
            send("go movetime " + movetimeMs);

            String[] bestByIdx = new String[multiPv + 1];
            int[] cpByIdx = new int[multiPv + 1];
            boolean[] mateByIdx = new boolean[multiPv + 1];
            String bestMove = null;
            long timeoutMs = Math.max(ANALYSIS_GRACE_MS, (long) movetimeMs + ANALYSIS_GRACE_MS);
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);

            String line;
            while (true) {
                line = readBefore(deadline);
                if (line == null) throw new IllegalStateException("Stockfish exited during analysis");
                if (line.startsWith("bestmove")) {
                    String[] bestMoveTokens = line.split("\\s+");
                    bestMove = bestMoveTokens.length > 1 ? bestMoveTokens[1] : null;
                    break;
                }
                if (!line.startsWith("info ") || !line.contains(" pv ")) continue;
                int idx = 1, cp = 0;
                boolean mate = false;
                String[] tok = line.split("\\s+");
                String pvMove = null;
                for (int i = 0; i < tok.length - 1; i++) {
                    switch (tok[i]) {
                        case "multipv": idx = parseSafe(tok[i + 1], 1); break;
                        case "cp": cp = parseSafe(tok[i + 1], 0); break;
                        case "mate":
                            int m = parseSafe(tok[i + 1], 0);
                            mate = true;
                            cp = m > 0 ? 100000 - m : -100000 - m;
                            break;
                        case "pv": pvMove = tok[i + 1]; break;
                        default: break;
                    }
                }
                if (pvMove != null && idx >= 1 && idx <= multiPv) {
                    bestByIdx[idx] = pvMove;
                    cpByIdx[idx] = cp;
                    mateByIdx[idx] = mate;
                }
            }

            List<Pv> result = new ArrayList<>();
            for (int i = 1; i <= multiPv; i++) {
                if (bestByIdx[i] != null) result.add(new Pv(bestByIdx[i], cpByIdx[i], mateByIdx[i]));
            }
            if (result.isEmpty() && bestMove != null
                    && !"(none)".equals(bestMove) && !"0000".equals(bestMove)) {
                result.add(new Pv(bestMove, 0, false));
            }
            return result;
        } catch (Exception e) {
            stopProcess();
            throw e;
        }
    }

    private void setMultiPv(int n) throws Exception {
        if (n != currentMultiPv) {
            send("setoption name MultiPV value " + n);
            currentMultiPv = n;
        }
    }

    private int parseSafe(String s, int defaultValue) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return defaultValue; }
    }

    public synchronized void stop() {
        stopProcess();
    }

    private void stopProcess() {
        ready = false;
        currentMultiPv = 0;
        if (in != null) {
            try {
                in.write("quit\n");
                in.flush();
            } catch (Exception ignored) {}
            try { in.close(); } catch (Exception ignored) {}
            in = null;
        }
        if (proc != null) {
            try {
                if (!proc.waitFor(500, TimeUnit.MILLISECONDS)) {
                    proc.destroy();
                    if (!proc.waitFor(500, TimeUnit.MILLISECONDS)) {
                        proc.destroyForcibly();
                        proc.waitFor(500, TimeUnit.MILLISECONDS);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                proc.destroyForcibly();
                try { proc.waitFor(500, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            proc = null;
        }
        if (out != null) {
            try { out.close(); } catch (Exception ignored) {}
            out = null;
        }
    }

    private void send(String cmd) throws Exception {
        if (in == null) throw new IllegalStateException("Stockfish input is closed");
        in.write(cmd);
        in.newLine();
        in.flush();
    }

    private void waitFor(String token, long timeoutMs) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        String line;
        while ((line = readBefore(deadline)) != null) {
            if (line.contains(token)) return;
        }
        throw new IllegalStateException("Stockfish exited waiting for " + token);
    }

    private String readBefore(long deadlineNanos) throws Exception {
        long remaining = deadlineNanos - System.nanoTime();
        if (remaining <= 0) throw new TimeoutException("Timed out waiting for Stockfish response");
        long remainingMs = Math.max(1, TimeUnit.NANOSECONDS.toMillis(remaining));
        return out.readLine(remainingMs);
    }
}
