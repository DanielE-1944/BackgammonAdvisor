package com.backgammonadvisor.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Backgammon move rules for the player on roll (white, moving 24 -> 1), on a {@link Board}.
 * A step is {from, to}: from 25 = bar, to 0 = borne off.
 * A full move is the list of steps that uses the dice according to the rules:
 * as many dice as possible, and the larger die when only one of two can be played.
 */
public final class Rules {

    private Rules() {
    }

    /** All legal full moves (each a list of steps). Empty list = no legal move (pass). */
    public static List<List<int[]>> legalMoves(Board board, int d1, int d2) {
        List<List<int[]>> all = new ArrayList<>();
        if (d1 == d2) {
            search(board.copy(), new int[]{d1, d1, d1, d1}, 0, new ArrayList<>(), all);
        } else {
            search(board.copy(), new int[]{d1, d2}, 0, new ArrayList<>(), all);
            search(board.copy(), new int[]{d2, d1}, 0, new ArrayList<>(), all);
        }
        int max = 0;
        for (List<int[]> m : all) max = Math.max(max, m.size());
        List<List<int[]>> best = new ArrayList<>();
        for (List<int[]> m : all) if (m.size() == max) best.add(m);
        // Only one die can be played: the larger one must be used if possible
        if (max == 1 && d1 != d2) {
            int big = Math.max(d1, d2);
            List<List<int[]>> withBig = new ArrayList<>();
            for (List<int[]> m : best) if (m.get(0)[2] == big) withBig.add(m);
            if (!withBig.isEmpty()) best = withBig;
        }
        if (max == 0) best.clear();
        return best;
    }

    /** Depth-first search over dice in the given order; records every maximal sequence reached. */
    private static void search(Board b, int[] dice, int i, List<int[]> path, List<List<int[]>> out) {
        if (i == dice.length) {
            out.add(new ArrayList<>(path));
            return;
        }
        List<int[]> steps = singleSteps(b, dice[i]);
        if (steps.isEmpty()) {
            out.add(new ArrayList<>(path));
            return;
        }
        for (int[] s : steps) {
            Board next = b.copy();
            applyStep(next, s[0], s[1]);
            path.add(new int[]{s[0], s[1], dice[i]});
            search(next, dice, i + 1, path, out);
            path.remove(path.size() - 1);
        }
    }

    /** Legal single steps with one die. */
    static List<int[]> singleSteps(Board b, int die) {
        List<int[]> res = new ArrayList<>();
        int[] p = b.pips;
        if (p[Board.MY_BAR] > 0) {
            int t = 25 - die;
            if (p[t] >= -1) res.add(new int[]{Board.MY_BAR, t});
            return res;
        }
        boolean bearOff = canBearOff(b);
        for (int from = 24; from >= 1; from--) {
            if (p[from] <= 0) continue;
            int t = from - die;
            if (t >= 1) {
                if (p[t] >= -1) res.add(new int[]{from, t});
            } else if (bearOff) {
                if (t == 0 || !hasCheckerAbove(b, from)) res.add(new int[]{from, 0});
            }
        }
        return res;
    }

    static boolean canBearOff(Board b) {
        for (int i = 7; i <= 25; i++) if (b.pips[i] > 0) return false;
        return true;
    }

    private static boolean hasCheckerAbove(Board b, int from) {
        for (int i = from + 1; i <= 6; i++) if (b.pips[i] > 0) return true;
        return false;
    }

    /** Plays one step for white (hits a single black checker, sends it to black's bar). */
    public static void applyStep(Board b, int from, int to) {
        b.pips[from]--;
        if (to == 0) return;
        if (b.pips[to] == -1) {
            b.pips[to] = 0;
            b.pips[Board.OPP_BAR]--;
        }
        b.pips[to]++;
    }

    /** Next steps allowed after the steps already played this turn. */
    public static List<int[]> nextSteps(List<List<int[]>> legal, List<int[]> played) {
        List<int[]> res = new ArrayList<>();
        for (List<int[]> m : legal) {
            if (!startsWith(m, played) || m.size() <= played.size()) continue;
            int[] s = m.get(played.size());
            boolean dup = false;
            for (int[] r : res) if (r[0] == s[0] && r[1] == s[1]) dup = true;
            if (!dup) res.add(new int[]{s[0], s[1]});
        }
        return res;
    }

    /**
     * Finds the steps for moving one checker from 'from' to 'to' this turn, possibly using
     * several dice in a row (e.g. 24 -> 13 with 6-5). Returns null if that is not legal.
     */
    public static List<int[]> findPath(List<List<int[]>> legal, List<int[]> played, int from, int to) {
        List<int[]> bestPath = null;
        for (List<int[]> m : legal) {
            if (!startsWith(m, played)) continue;
            int pos = from;
            List<int[]> path = new ArrayList<>();
            for (int k = played.size(); k < m.size(); k++) {
                int[] s = m.get(k);
                if (s[0] != pos) break;
                path.add(new int[]{s[0], s[1]});
                pos = s[1];
                if (pos == to) {
                    if (bestPath == null || path.size() < bestPath.size()) bestPath = new ArrayList<>(path);
                    break;
                }
                if (pos == 0) break;
            }
        }
        return bestPath;
    }

    /** True when the steps played complete a legal move (or there was nothing to play). */
    public static boolean isComplete(List<List<int[]>> legal, List<int[]> played) {
        if (legal.isEmpty()) return true;
        for (List<int[]> m : legal) {
            if (m.size() == played.size() && startsWith(m, played)) return true;
        }
        return false;
    }

    private static boolean startsWith(List<int[]> m, List<int[]> prefix) {
        if (prefix.size() > m.size()) return false;
        for (int i = 0; i < prefix.size(); i++) {
            if (m.get(i)[0] != prefix.get(i)[0] || m.get(i)[1] != prefix.get(i)[1]) return false;
        }
        return true;
    }

    /** Formats steps as notation, e.g. "13/7 8/7" or "bar/22 6/off". */
    public static String notation(List<int[]> steps) {
        if (steps.isEmpty()) return "pass";
        StringBuilder sb = new StringBuilder();
        for (int[] s : steps) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(s[0] == 25 ? "bar" : String.valueOf(s[0])).append('/')
              .append(s[1] == 0 ? "off" : String.valueOf(s[1]));
        }
        return sb.toString();
    }
}
