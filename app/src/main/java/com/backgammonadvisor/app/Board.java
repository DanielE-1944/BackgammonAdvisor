package com.backgammonadvisor.app;

/**
 * Backgammon position, same layout as the wildbg engine.
 * Index 1..24 = points seen from the player on roll ("you"), who moves from 24 towards 1.
 * Positive values = your checkers, negative values = opponent's checkers.
 * Index 25 = your bar (>= 0), index 0 = opponent's bar (<= 0).
 * Checkers that are not on the board or on the bar are borne off.
 */
public class Board {
    public static final int MY_BAR = 25;
    public static final int OPP_BAR = 0;
    public static final int MAX = 15;

    public final int[] pips = new int[26];

    public static Board start() {
        Board b = new Board();
        b.pips[24] = 2;
        b.pips[13] = 5;
        b.pips[8] = 3;
        b.pips[6] = 5;
        b.pips[1] = -2;
        b.pips[12] = -5;
        b.pips[17] = -3;
        b.pips[19] = -5;
        return b;
    }

    public Board copy() {
        Board b = new Board();
        System.arraycopy(pips, 0, b.pips, 0, pips.length);
        return b;
    }

    /** The same position seen from the opponent's side (the opponent becomes the player on roll). */
    public Board flipped() {
        Board b = new Board();
        for (int i = 0; i <= 25; i++) {
            b.pips[i] = -pips[25 - i];
        }
        return b;
    }

    public int myCount() {
        int s = 0;
        for (int i = 1; i <= 25; i++) if (pips[i] > 0) s += pips[i];
        return s;
    }

    public int oppCount() {
        int s = 0;
        for (int i = 0; i <= 24; i++) if (pips[i] < 0) s -= pips[i];
        return s;
    }

    public int myOff() {
        return MAX - myCount();
    }

    public int oppOff() {
        return MAX - oppCount();
    }

    public int myPips() {
        int s = 0;
        for (int i = 1; i <= 25; i++) if (pips[i] > 0) s += pips[i] * i;
        return s;
    }

    public int oppPips() {
        int s = 0;
        for (int i = 0; i <= 24; i++) if (pips[i] < 0) s += (-pips[i]) * (25 - i);
        return s;
    }

    /** Adds one checker. Returns false if not allowed (side already has 15, or wrong bar). */
    public boolean add(int idx, boolean mine) {
        if (idx < 0 || idx > 25) return false;
        if (mine) {
            if (idx == OPP_BAR || myCount() >= MAX) return false;
            if (pips[idx] < 0) pips[idx] = 0;
            pips[idx]++;
        } else {
            if (idx == MY_BAR || oppCount() >= MAX) return false;
            if (pips[idx] > 0) pips[idx] = 0;
            pips[idx]--;
        }
        return true;
    }

    /** Removes one checker (of whichever side is there). */
    public boolean remove(int idx) {
        if (idx < 0 || idx > 25 || pips[idx] == 0) return false;
        if (pips[idx] > 0) pips[idx]--;
        else pips[idx]++;
        return true;
    }

    /**
     * Parses an engine move such as "8/5 6/5", "bar/22 13/11", "6/off 5/off" or "pass".
     * Returns pairs {from, to}: from 25 = bar, to 0 = borne off.
     */
    public static int[][] parseMove(String move) {
        if (move == null) return new int[0][];
        move = move.trim();
        if (move.isEmpty() || move.equals("pass")) return new int[0][];
        String[] parts = move.split("\\s+");
        int[][] steps = new int[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            String[] ft = parts[i].split("/");
            steps[i] = new int[]{parsePoint(ft[0]), parsePoint(ft[1])};
        }
        return steps;
    }

    private static int parsePoint(String s) {
        if (s.equals("bar")) return MY_BAR;
        if (s.equals("off")) return 0;
        return Integer.parseInt(s);
    }

    /** Plays your move on the board (hits are sent to the opponent's bar). */
    public void applyMove(String move) {
        for (int[] step : parseMove(move)) {
            int from = step[0];
            int to = step[1];
            if (pips[from] > 0) pips[from]--;
            if (to == 0) continue; // borne off
            if (pips[to] == -1) {
                pips[to] = 0;
                pips[OPP_BAR]--;
            }
            pips[to]++;
        }
    }
}
