package com.backgammonadvisor.app;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

/**
 * Talks to the wildbg engine (libwildbg.so) over its UBGI text protocol,
 * the same way ChessAdvisor talks to Stockfish over UCI.
 */
public class Engine {

    private final String path;
    private Process process;
    private BufferedReader in;
    private BufferedWriter out;

    public Engine(String nativeLibraryDir) {
        this.path = nativeLibraryDir + File.separator + "libwildbg.so";
    }

    public synchronized void start() throws IOException {
        if (process != null && isAlive()) return;
        File f = new File(path);
        if (!f.exists()) throw new IOException("libwildbg.so not found");
        process = new ProcessBuilder(path).redirectErrorStream(true).start();
        in = new BufferedReader(new InputStreamReader(process.getInputStream()));
        out = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
        send("ubgi");
        readUntil("ubgiok");
        send("newgame");
    }

    private boolean isAlive() {
        try {
            process.exitValue();
            return false;
        } catch (IllegalThreadStateException e) {
            return true;
        }
    }

    /** Returns the best move such as "8/5 6/5", or "pass". */
    public synchronized String bestMove(String positionId, int die1, int die2) throws IOException {
        start();
        send("position gnubgid " + positionId);
        send("dice " + die1 + " " + die2);
        send("go role chequer");
        send("isready");
        String best = null;
        String error = null;
        while (true) {
            String line = in.readLine();
            if (line == null) {
                stop();
                throw new IOException(error != null ? error : "engine stopped");
            }
            line = line.trim();
            if (line.startsWith("bestmove ")) {
                best = line.substring("bestmove ".length()).trim();
            } else if (line.startsWith("error") && error == null) {
                error = line;
            } else if (line.equals("readyok")) {
                break;
            }
        }
        if (error != null) throw new IOException(error);
        if (best == null) throw new IOException("no move");
        return best;
    }

    private void send(String cmd) throws IOException {
        out.write(cmd);
        out.write("\n");
        out.flush();
    }

    private void readUntil(String token) throws IOException {
        String line;
        while ((line = in.readLine()) != null) {
            if (line.trim().equals(token)) return;
        }
        throw new IOException("engine did not answer " + token);
    }

    public synchronized void stop() {
        if (process == null) return;
        try {
            send("quit");
        } catch (IOException ignored) {
        }
        process.destroy();
        process = null;
    }
}
