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
    /** Not an array index: the borne-off tray, used as a move target in the editor. */
    public static final int OFF = 26;

    public static final int MOVE_OK = 0;
    public static final int MOVE_INVALID = 1;
    public static final int MOVE_BLOCKED = 2;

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
     * Game result: 0 = not over; +1 / +2 / +3 = white wins a single game / gammon / backgammon;
     * -1 / -2 / -3 = black wins. Gammon: the loser has borne off no checker. Backgammon: also has
     * a checker on the bar or in the winner's home board.
     */
    public int result() {
        if (myCount() == 0) { // white has borne off all 15
            if (oppOff() > 0) return 1;
            if (pips[OPP_BAR] < 0) return 3;
            for (int i = 1; i <= 6; i++) if (pips[i] < 0) return 3;
            return 2;
        }
        if (oppCount() == 0) { // black has borne off all 15
            if (myOff() > 0) return -1;
            if (pips[MY_BAR] > 0) return -3;
            for (int i = 19; i <= 24; i++) if (pips[i] > 0) return -3;
            return -2;
        }
        return 0;
    }

    /**
     * Editor move: takes one checker from 'from' (either side) and puts it on 'to'.
     * Landing on a single opposing checker hits it (it goes to its bar);
     * a point with 2+ opposing checkers is blocked. 'to' may be OFF to bear the checker off.
     */
    public int moveChecker(int from, int to) {
        if (from < 0 || from > 25 || pips[from] == 0 || from == to) return MOVE_INVALID;
        int sign = pips[from] > 0 ? 1 : -1;
        if (to == OFF) {
            pips[from] -= sign;
            return MOVE_OK;
        }
        if (to < 0 || to > 25) return MOVE_INVALID;
        if (sign > 0 && to == OPP_BAR) return MOVE_INVALID;
        if (sign < 0 && to == MY_BAR) return MOVE_INVALID;
        int target = pips[to];
        if (target * sign < 0) {
            if (Math.abs(target) >= 2) return MOVE_BLOCKED;
            pips[to] = 0;
            if (sign > 0) pips[OPP_BAR]--; // hit a black checker
            else pips[MY_BAR]++;           // hit a white checker
        }
        pips[from] -= sign;
        pips[to] += sign;
        return MOVE_OK;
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
