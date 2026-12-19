package com.backgammonadvisor.app;

/** Builds the GNU Backgammon position ID (14 characters, e.g. "4HPwATDgc/ABMA" for the start). */
public final class PositionId {

    private static final char[] B64 =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

    private PositionId() {
    }

    public static String encode(Board board) {
        int[] p = board.pips;
        byte[] key = new byte[10];
        int bit = 0;

        // Player not on roll: their points 1..24 (our 24..1), then their bar (our index 0)
        for (int point = 24; point >= 0; point--) {
            int n = p[point] < 0 ? -p[point] : 0;
            for (int i = 0; i < n; i++) {
                key[bit / 8] |= (byte) (1 << (bit % 8));
                bit++;
            }
            bit++;
        }
        // Player on roll: points 1..24, then bar (index 25)
        for (int point = 1; point <= 25; point++) {
            int n = p[point] > 0 ? p[point] : 0;
            for (int i = 0; i < n; i++) {
                key[bit / 8] |= (byte) (1 << (bit % 8));
                bit++;
            }
            bit++;
        }
        return base64NoPad(key);
    }

    private static String base64NoPad(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i + 3 <= data.length) {
            int v = ((data[i] & 0xff) << 16) | ((data[i + 1] & 0xff) << 8) | (data[i + 2] & 0xff);
            sb.append(B64[(v >> 18) & 63]).append(B64[(v >> 12) & 63])
                    .append(B64[(v >> 6) & 63]).append(B64[v & 63]);
            i += 3;
        }
        int rest = data.length - i;
        if (rest == 1) {
            int v = (data[i] & 0xff) << 16;
            sb.append(B64[(v >> 18) & 63]).append(B64[(v >> 12) & 63]);
        } else if (rest == 2) {
            int v = ((data[i] & 0xff) << 16) | ((data[i + 1] & 0xff) << 8);
            sb.append(B64[(v >> 18) & 63]).append(B64[(v >> 12) & 63]).append(B64[(v >> 6) & 63]);
        }
        return sb.toString();
    }
}
