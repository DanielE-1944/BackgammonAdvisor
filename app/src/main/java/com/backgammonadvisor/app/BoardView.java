package com.backgammonadvisor.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

/**
 * Draws the board. Your home board is bottom-right (points 1..6), you move 24 -> 1.
 * Columns: 0..5 left half, 6 = bar, 7..12 right half, 13 = borne-off tray.
 */
public class BoardView extends View {

    public interface Listener {
        void onPointTap(int idx);

        void onPointLongPress(int idx);
    }

    private Board board = new Board();
    private int[][] arrows = new int[0][];
    private int selected = -1;
    private boolean arrowsAfterOpponent = false;
    private int[] targets = new int[0];
    private int[] movable = new int[0];
    private Listener listener;

    private final Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint felt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointLight = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointDark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whiteChecker = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blackChecker = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkerEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint countWhite = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint countBlack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowHead = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint movableRing = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float unit, lab, top, bottom, r;
    private final GestureDetector detector;

    public BoardView(Context context) {
        this(context, null);
    }

    public BoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        frame.setColor(Color.parseColor("#5D3A1A"));
        felt.setColor(Color.parseColor("#2E6B3F"));
        pointLight.setColor(Color.parseColor("#E8D5A9"));
        pointDark.setColor(Color.parseColor("#A0412D"));
        barPaint.setColor(Color.parseColor("#4A2E14"));
        whiteChecker.setColor(Color.parseColor("#F7F3E8"));
        blackChecker.setColor(Color.parseColor("#1E1E1E"));
        checkerEdge.setStyle(Paint.Style.STROKE);
        checkerEdge.setColor(Color.parseColor("#777777"));
        label.setColor(Color.parseColor("#F3E6C8"));
        label.setTextAlign(Paint.Align.CENTER);
        countWhite.setColor(Color.BLACK);
        countWhite.setTextAlign(Paint.Align.CENTER);
        countWhite.setFakeBoldText(true);
        countBlack.setColor(Color.WHITE);
        countBlack.setTextAlign(Paint.Align.CENTER);
        countBlack.setFakeBoldText(true);
        arrow.setColor(Color.parseColor("#E6FFC107"));
        arrow.setStyle(Paint.Style.STROKE);
        arrow.setStrokeCap(Paint.Cap.ROUND);
        arrowHead.setColor(Color.parseColor("#E6FFC107"));
        arrowHead.setStyle(Paint.Style.FILL);
        selRing.setColor(Color.parseColor("#FFC107"));
        selRing.setStyle(Paint.Style.STROKE);
        movableRing.setColor(Color.parseColor("#B3FFC107"));
        movableRing.setStyle(Paint.Style.STROKE);

        detector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                int idx = hitTest(e.getX(), e.getY());
                if (idx >= 0 && listener != null) listener.onPointTap(idx);
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                int idx = hitTest(e.getX(), e.getY());
                if (idx >= 0 && listener != null) listener.onPointLongPress(idx);
            }
        });
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setBoard(Board b) {
        board = b;
        invalidate();
    }

    /** Highlights the checker picked up in the editor (-1 = none). */
    public void setSelected(int idx) {
        selected = idx;
        invalidate();
    }

    public void setArrows(int[][] a) {
        arrows = a == null ? new int[0][] : a;
        arrowsAfterOpponent = false;
        invalidate();
    }

    /**
     * Shows a move the opponent (black) has just played, drawn on the board after the move.
     * Steps use black's own numbering: from 25 = black's bar, to 0 = borne off.
     */
    public void setOpponentArrows(int[][] a) {
        arrows = a == null ? new int[0][] : a;
        arrowsAfterOpponent = true;
        invalidate();
    }

    /** Marks the checkers that can move this turn (thin yellow rings). */
    public void setMovable(int[] m) {
        movable = m == null ? new int[0] : m;
        invalidate();
    }

    /** Marks the points where the selected checker can go (index 0..24, or Board.OFF). */
    public void setTargets(int[] t) {
        targets = t == null ? new int[0] : t;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        float u = w / 14f;
        int h = (int) (u * 10.6f + 2 * u * 0.5f);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        unit = w / 14f;
        lab = unit * 0.5f;
        top = lab;
        bottom = h - lab;
        r = unit * 0.46f;
        label.setTextSize(unit * 0.33f);
        countWhite.setTextSize(r * 0.95f);
        countBlack.setTextSize(r * 0.95f);
        checkerEdge.setStrokeWidth(unit * 0.04f);
        arrow.setStrokeWidth(unit * 0.16f);
        selRing.setStrokeWidth(unit * 0.12f);
        movableRing.setStrokeWidth(unit * 0.07f);
    }

    private static int colOf(int p) {
        if (p <= 6) return 13 - p;
        if (p <= 12) return 12 - p;
        if (p <= 18) return p - 13;
        return p - 12;
    }

    private static boolean isTop(int p) {
        return p >= 13;
    }

    private float colX(int col) {
        return col * unit + unit / 2f;
    }

    /** Centre of the k-th checker (0-based) on board index idx (0..25). */
    private float[] checkerPos(int idx, int k) {
        int kk = Math.min(k, 4);
        float mid = (top + bottom) / 2f;
        if (idx == Board.MY_BAR) {
            return new float[]{colX(6), mid - r * 1.2f - kk * 2 * r};
        }
        if (idx == Board.OPP_BAR) {
            return new float[]{colX(6), mid + r * 1.2f + kk * 2 * r};
        }
        float x = colX(colOf(idx));
        float y = isTop(idx) ? top + r + kk * 2 * r : bottom - r - kk * 2 * r;
        return new float[]{x, y};
    }

    private int hitTest(float x, float y) {
        int col = (int) (x / unit);
        if (col == 13) return Board.OFF;
        if (col < 0 || col > 13) return -1;
        boolean upper = y < (top + bottom) / 2f;
        if (col == 6) return upper ? Board.MY_BAR : Board.OPP_BAR;
        if (upper) return col < 6 ? 13 + col : 12 + col;
        return col < 6 ? 12 - col : 13 - col;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        c.drawRect(0, 0, w, h, frame);
        c.drawRect(0, top, unit * 13, bottom, felt);
        c.drawRect(unit * 6, top, unit * 7, bottom, barPaint);
        c.drawRect(unit * 13, top, w, bottom, barPaint);

        float pointH = (bottom - top) * 0.42f;
        for (int p = 1; p <= 24; p++) {
            int col = colOf(p);
            float x0 = col * unit;
            float x1 = x0 + unit;
            Path path = new Path();
            if (isTop(p)) {
                path.moveTo(x0, top);
                path.lineTo(x1, top);
                path.lineTo((x0 + x1) / 2f, top + pointH);
            } else {
                path.moveTo(x0, bottom);
                path.lineTo(x1, bottom);
                path.lineTo((x0 + x1) / 2f, bottom - pointH);
            }
            path.close();
            c.drawPath(path, p % 2 == 0 ? pointLight : pointDark);
            float ly = isTop(p) ? lab * 0.72f : h - lab * 0.28f;
            c.drawText(String.valueOf(p), colX(col), ly, label);
        }
        c.drawText("BAR", colX(6), lab * 0.72f, label);
        c.drawText("OFF", colX(13), lab * 0.72f, label);

        for (int idx = 0; idx <= 25; idx++) {
            int v = board.pips[idx];
            if (v == 0) continue;
            boolean mine = v > 0;
            int n = Math.abs(v);
            for (int k = 0; k < Math.min(n, 5); k++) {
                float[] pos = checkerPos(idx, k);
                drawChecker(c, pos[0], pos[1], mine);
            }
            if (n > 5) {
                float[] pos = checkerPos(idx, 4);
                drawCount(c, pos[0], pos[1], n, mine);
            }
        }

        // Borne-off counts in the tray
        float mid = (top + bottom) / 2f;
        int oppOff = board.oppOff();
        int myOff = board.myOff();
        if (oppOff > 0) {
            drawChecker(c, colX(13), top + r * 1.5f, false);
            drawCount(c, colX(13), top + r * 1.5f, oppOff, false);
        }
        if (myOff > 0) {
            drawChecker(c, colX(13), bottom - r * 1.5f, true);
            drawCount(c, colX(13), bottom - r * 1.5f, myOff, true);
        }

        for (int mIdx : movable) {
            if (mIdx < 0 || mIdx > 25 || board.pips[mIdx] == 0) continue;
            float[] pos = checkerPos(mIdx, Math.abs(board.pips[mIdx]) - 1);
            c.drawCircle(pos[0], pos[1], r + unit * 0.06f, movableRing);
        }

        for (int tIdx : targets) {
            float[] pos;
            if (tIdx == Board.OFF || tIdx == 0) {
                pos = new float[]{colX(13), bottom - r * 1.5f};
            } else {
                int n = board.pips[tIdx] > 0 ? board.pips[tIdx] : 0;
                pos = checkerPos(tIdx, n);
            }
            c.drawCircle(pos[0], pos[1], r * 0.42f, arrowHead);
        }

        if (selected >= 0 && selected <= 25 && board.pips[selected] != 0) {
            int n = Math.abs(board.pips[selected]);
            float[] pos = checkerPos(selected, n - 1);
            c.drawCircle(pos[0], pos[1], r + unit * 0.08f, selRing);
        }

        drawArrows(c, mid);
    }

    private void drawChecker(Canvas c, float x, float y, boolean mine) {
        c.drawCircle(x, y, r, mine ? whiteChecker : blackChecker);
        c.drawCircle(x, y, r, checkerEdge);
    }

    private void drawCount(Canvas c, float x, float y, int n, boolean mine) {
        Paint p = mine ? countWhite : countBlack;
        float ty = y - (p.descent() + p.ascent()) / 2f;
        c.drawText(String.valueOf(n), x, ty, p);
    }

    private void drawArrows(Canvas c, float mid) {
        if (arrows.length == 0) return;
        if (arrowsAfterOpponent) {
            for (int[] step : arrows) {
                int from = step[0] == 25 ? Board.OPP_BAR : 25 - step[0];
                int fromCount = Math.abs(board.pips[from]);
                float[] a = checkerPos(from, fromCount);
                float[] b;
                if (step[1] == 0) {
                    b = new float[]{colX(13), top + r * 1.5f};
                } else {
                    int to = 25 - step[1];
                    b = checkerPos(to, Math.max(0, Math.abs(board.pips[to]) - 1));
                }
                drawArrow(c, a[0], a[1], b[0], b[1]);
            }
            return;
        }
        Board temp = board.copy();
        for (int[] step : arrows) {
            int from = step[0];
            int to = step[1];
            int fromCount = Math.max(1, Math.abs(temp.pips[from]));
            float[] a = checkerPos(from, fromCount - 1);
            float[] b;
            if (to == 0) {
                b = new float[]{colX(13), bottom - r * 1.5f};
            } else {
                int toCount = temp.pips[to] > 0 ? temp.pips[to] : 0;
                b = checkerPos(to, toCount);
            }
            drawArrow(c, a[0], a[1], b[0], b[1]);
            temp.applyMove((from == 25 ? "bar" : String.valueOf(from)) + "/" + (to == 0 ? "off" : String.valueOf(to)));
        }
    }

    private void drawArrow(Canvas c, float x1, float y1, float x2, float y2) {
        double ang = Math.atan2(y2 - y1, x2 - x1);
        float head = unit * 0.45f;
        float ex = (float) (x2 - Math.cos(ang) * head * 0.6);
        float ey = (float) (y2 - Math.sin(ang) * head * 0.6);
        c.drawLine(x1, y1, ex, ey, arrow);
        Path p = new Path();
        p.moveTo(x2, y2);
        p.lineTo((float) (x2 - head * Math.cos(ang - 0.45)), (float) (y2 - head * Math.sin(ang - 0.45)));
        p.lineTo((float) (x2 - head * Math.cos(ang + 0.45)), (float) (y2 - head * Math.sin(ang + 0.45)));
        p.close();
        c.drawPath(p, arrowHead);
        RectF dot = new RectF(x1 - unit * 0.12f, y1 - unit * 0.12f, x1 + unit * 0.12f, y1 + unit * 0.12f);
        c.drawOval(dot, arrowHead);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return detector.onTouchEvent(event) || super.onTouchEvent(event);
    }
}