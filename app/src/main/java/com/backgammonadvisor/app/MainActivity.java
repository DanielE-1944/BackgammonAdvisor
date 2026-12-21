package com.backgammonadvisor.app;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String[][] TEXT = {
            // key, English, Hebrew
            {"title", "Backgammon Advisor", "יועץ שש-בש"},
            {"lang", "עברית", "English"},
            {"moveOff", "Move: off", "הזזה: כבוי"},
            {"moveOn", "Move: on", "הזזה: פעיל"},
            {"white", "White", "לבן"},
            {"black", "Black", "שחור"},
            {"hint", "Choose the color to play (White or Black). Move off: Roll, Best move and Apply move play that color with the engine. Move on: move checkers of that color by hand — tap a checker, then where it goes (OFF to bear off). White moves from 24 to 1, black from 1 to 24.",
                    "בחר את הצבע שמשחק (לבן או שחור). הזזה כבויה: \"הטל\", \"המהלך הטוב ביותר\" ו\"בצע מהלך\" משחקים את הצבע הזה עם המנוע. הזזה פעילה: מזיזים אבנים בצבע הזה ביד — מקישים על אבן ואז על היעד (OFF להוצאה). הלבן נע מ-24 ל-1, השחור מ-1 ל-24."},
            {"cantMove", "That checker can't move with these dice.", "האבן הזו לא יכולה לזוז עם הקוביות האלה."},
            {"illegal", "Not a legal move for these dice.", "זה לא מהלך חוקי לקוביות האלה."},
            {"noLegalPass", "No legal move for %s with %d-%d — the turn passes to %s.", "אין מהלך חוקי ל%s עם %d-%d — התור עובר ל%s."},
            {"turnDone", "%s played %d-%d. Now %s's turn — roll the dice.", "%s שיחק %d-%d. עכשיו תור ה%s — הטל את הקוביות."},
            {"win1", "%s wins! 🎉", "%s ניצח! 🎉"},
            {"win2", "%s wins a gammon! 🎉 (double)", "%s ניצח בגמון! 🎉 (כפול)"},
            {"win3", "%s wins a backgammon! 🎉 (triple)", "%s ניצח בבקגמון! 🎉 (משולש)"},
            {"gameOver", "The game is over — tap Starting position for a new game.", "המשחק נגמר — הקש \"עמדת פתיחה\" למשחק חדש."},
            {"resultColor", "Best move for %s: %s", "המהלך הטוב ביותר ל%s: %s"},
            {"noColor", "Place at least one %s checker.", "צריך לפחות אבן אחת בצבע %s."},
            {"turnMoveOn", "Turn Move on to move checkers by hand.", "הפעל הזזה כדי להזיז אבנים ביד."},
            {"wrongColor", "Moving %s checkers — change the color to move the others.", "נבחרו אבנים בצבע %s — החלף צבע כדי להזיז את האחרות."},
            {"blocked", "That point is blocked (2+ opposing checkers).", "הנקודה חסומה (2 אבנים או יותר של היריב)."},
            {"dice", "Your dice:", "הקוביות שלך:"},
            {"roll", "Roll", "הטל"},
            {"best", "Best move", "המהלך הטוב ביותר"},
            {"apply", "Apply move", "בצע מהלך"},
            {"start", "Starting position", "עמדת פתיחה"},
            {"pips", "Pip count — you: %d   opponent: %d", "ספירת נקודות — אתה: %d   יריב: %d"},
            {"thinking", "Thinking…", "חושב…"},
            {"result", "Best move: %s", "המהלך הטוב ביותר: %s"},
            {"pass", "No legal move — you must pass.", "אין מהלך חוקי — אתה מפסיד את התור."},
            {"noMine", "Place at least one of your checkers.", "הצב לפחות אבן אחת שלך."},
            {"full", "Each side has at most 15 checkers.", "לכל צד יש לכל היותר 15 אבנים."},
            {"engineErr", "Engine error: %s", "שגיאת מנוע: %s"},
            {"noMove", "Ask for the best move first.", "בקש קודם את המהלך הטוב ביותר."},
            {"footer", "Version %s · Engine: wildbg (MIT / Apache-2.0) · no doubling-cube advice",
                    "גרסה %s · מנוע: wildbg (MIT / Apache-2.0) · ללא ייעוץ על קוביית ההכפלה"},
    };

    private boolean hebrew;
    private Board board = Board.start();
    private String lastMove;
    private boolean lastMoveBlack = false;

    // A hand-played turn (Move on): limited to the dice, then the turn passes to the other color
    private Board handTurnStart = null;
    private List<List<int[]>> handLegal = new ArrayList<>();
    private final List<int[]> handPlayed = new ArrayList<>();
    private int handD1, handD2;
    private boolean moveOn = false;     // hand moves allowed only when on
    private boolean moveWhite = true;   // which color is moved by hand
    private int selected = -1;

    private Engine engine;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private LinearLayout root;
    private BoardView boardView;
    private TextView titleView, pipsView, hintView, diceLabel, resultView, footerView;
    private Button langButton, rollButton, bestButton, applyButton, startButton;
    private Button moveButton, whiteButton, blackButton;
    private Spinner die1, die2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        hebrew = prefs.getBoolean("hebrew", false);
        if (savedInstanceState != null) {
            int[] saved = savedInstanceState.getIntArray("pips");
            if (saved != null && saved.length == 26) {
                board = new Board();
                System.arraycopy(saved, 0, board.pips, 0, 26);
            }
        }

        engine = new Engine(getApplicationInfo().nativeLibraryDir);
        executor.submit(() -> {
            try {
                engine.start();
            } catch (Exception ignored) {
                // reported when the user asks for a move
            }
        });

        buildUi();
        applyLanguage();
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntArray("pips", board.pips);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.submit(() -> engine.stop());
        executor.shutdown();
    }

    /** The versionName from build.gradle.kts (e.g. "1.1"), read from the installed app. */
    private String appVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    private String t(String key) {
        for (String[] row : TEXT) {
            if (row[0].equals(key)) return hebrew ? row[2] : row[1];
        }
        return key;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F4ECDD"));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(24));
        scroll.addView(root);

        // Title row
        LinearLayout titleRow = row();
        titleView = new TextView(this);
        titleView.setTextSize(22);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(Color.parseColor("#5D3A1A"));
        titleRow.addView(titleView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        langButton = new Button(this);
        langButton.setOnClickListener(v -> {
            hebrew = !hebrew;
            getPreferences(MODE_PRIVATE).edit().putBoolean("hebrew", hebrew).apply();
            applyLanguage();
            refresh();
        });
        titleRow.addView(langButton);
        root.addView(titleRow);

        // Board (always left-to-right, regardless of language)
        boardView = new BoardView(this);
        boardView.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(8);
        root.addView(boardView, blp);
        boardView.setListener(new BoardView.Listener() {
            @Override
            public void onPointTap(int idx) {
                if (board.result() != 0) {
                    Toast.makeText(MainActivity.this, t("gameOver"), Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!moveOn) {
                    Toast.makeText(MainActivity.this, t("turnMoveOn"), Toast.LENGTH_SHORT).show();
                    return;
                }
                handleMoveTap(idx);
            }

            @Override
            public void onPointLongPress(int idx) {
                // no hand changes by long-press
            }
        });

        pipsView = new TextView(this);
        pipsView.setTextSize(14);
        pipsView.setTextColor(Color.DKGRAY);
        pipsView.setPadding(0, dp(6), 0, dp(6));
        root.addView(pipsView);

        // Hand moves: Move on/off + which color
        LinearLayout modeRow = row();
        moveButton = new Button(this);
        whiteButton = new Button(this);
        blackButton = new Button(this);
        moveButton.setOnClickListener(v -> {
            cancelHandTurn();
            moveOn = !moveOn;
            setSelected(-1);
            updateModeButtons();
        });
        whiteButton.setOnClickListener(v -> {
            cancelHandTurn();
            moveWhite = true;
            setSelected(-1);
            clearResult();
            updateModeButtons();
        });
        blackButton.setOnClickListener(v -> {
            cancelHandTurn();
            moveWhite = false;
            setSelected(-1);
            clearResult();
            updateModeButtons();
        });
        modeRow.addView(moveButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        modeRow.addView(whiteButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        modeRow.addView(blackButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(modeRow);

        hintView = new TextView(this);
        hintView.setTextSize(13);
        hintView.setTextColor(Color.GRAY);
        root.addView(hintView);

        // Dice row
        LinearLayout diceRow = row();
        diceRow.setPadding(0, dp(10), 0, 0);
        diceLabel = new TextView(this);
        diceLabel.setTextSize(16);
        diceRow.addView(diceLabel);
        die1 = diceSpinner();
        die2 = diceSpinner();
        diceRow.addView(die1);
        diceRow.addView(die2);
        rollButton = new Button(this);
        rollButton.setOnClickListener(v -> {
            die1.setSelection(random.nextInt(6));
            die2.setSelection(random.nextInt(6));
        });
        diceRow.addView(rollButton);
        root.addView(diceRow);

        // Action row
        LinearLayout actions = row();
        bestButton = new Button(this);
        bestButton.setOnClickListener(v -> askBestMove());
        applyButton = new Button(this);
        applyButton.setOnClickListener(v -> applyBestMove());
        actions.addView(bestButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actions.addView(applyButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(actions);

        resultView = new TextView(this);
        resultView.setTextSize(20);
        resultView.setTypeface(Typeface.DEFAULT_BOLD);
        resultView.setTextColor(Color.parseColor("#2E6B3F"));
        resultView.setPadding(0, dp(10), 0, dp(10));
        resultView.setGravity(Gravity.CENTER);
        root.addView(resultView);

        LinearLayout setupRow = row();
        startButton = new Button(this);
        startButton.setOnClickListener(v -> {
            handTurnStart = null;
            handPlayed.clear();
            board = Board.start();
            setSelected(-1);
            positionChanged();
        });
        setupRow.addView(startButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(setupRow);

        footerView = new TextView(this);
        footerView.setTextSize(11);
        footerView.setTextColor(Color.GRAY);
        footerView.setPadding(0, dp(16), 0, 0);
        root.addView(footerView);

        setContentView(scroll);

        // Android 15 draws the app edge-to-edge: keep content clear of the status and navigation bars
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private Spinner diceSpinner() {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"1", "2", "3", "4", "5", "6"});
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(a);
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (handTurnStart != null && (dieValue(die1) != handD1 || dieValue(die2) != handD2)) {
                    cancelHandTurn();
                }
                clearResult();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        return s;
    }

    private void applyLanguage() {
        root.setLayoutDirection(hebrew ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        boardView.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        titleView.setText(t("title"));
        langButton.setText(t("lang"));
        updateModeButtons();
        hintView.setText(t("hint"));
        diceLabel.setText(t("dice"));
        rollButton.setText(t("roll"));
        bestButton.setText(t("best"));
        applyButton.setText(t("apply"));
        startButton.setText(t("start"));
        footerView.setText(String.format(t("footer"), appVersion()));
        setTitle(t("title"));
    }

    private void updateModeButtons() {
        styleMode(moveButton, t(moveOn ? "moveOn" : "moveOff"), moveOn);
        styleMode(whiteButton, t("white"), moveWhite);
        styleMode(blackButton, t("black"), !moveWhite);
    }

    private void styleMode(Button b, String label, boolean active) {
        b.setText(active ? "\u2714 " + label : label);
        b.setAlpha(active ? 1f : 0.55f);
        b.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
    }

    private void setSelected(int idx) {
        selected = idx;
        if (boardView == null) return;
        boardView.setSelected(idx);
        if (idx < 0 || handTurnStart == null) {
            boardView.setTargets(null, false);
            return;
        }
        List<Integer> tg = targetsFrom(toMover(idx));
        int[] arr = new int[tg.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = fromMover(tg.get(i));
        boardView.setTargets(arr, !moveWhite);
    }

    private boolean isChosenColor(int idx) {
        if (idx < 0 || idx > 25 || board.pips[idx] == 0) return false;
        return moveWhite ? board.pips[idx] > 0 : board.pips[idx] < 0;
    }

    // ---- Hand-played turn, limited to the dice --------------------------------

    /** Board index -> point number for the side to move (its own numbering: 25 = bar, 0 = off). */
    private int toMover(int idx) {
        if (idx == Board.OFF) return 0;
        if (moveWhite) return idx;
        return idx == Board.OPP_BAR ? 25 : 25 - idx;
    }

    private int fromMover(int p) {
        if (p == 0) return Board.OFF;
        if (moveWhite) return p;
        return p == 25 ? Board.OPP_BAR : 25 - p;
    }

    private Board moverBoard() {
        return moveWhite ? board.copy() : board.flipped();
    }

    private String colorName(boolean white) {
        return t(white ? "white" : "black");
    }

    /** Starts a hand turn with the current dice. Returns false if the turn passed (no legal move). */
    private boolean ensureHandTurn() {
        if (handTurnStart != null) return true;
        handD1 = dieValue(die1);
        handD2 = dieValue(die2);
        handTurnStart = board.copy();
        handPlayed.clear();
        handLegal = Rules.legalMoves(moverBoard(), handD1, handD2);
        if (handLegal.isEmpty()) {
            String msg = String.format(t("noLegalPass"), colorName(moveWhite), handD1, handD2, colorName(!moveWhite));
            endHandTurn();
            resultView.setText(msg);
            return false;
        }
        return true;
    }

    /** Turn complete: the other color plays next. */
    private void endHandTurn() {
        handTurnStart = null;
        handPlayed.clear();
        moveWhite = !moveWhite;
        setSelected(-1);
        updateModeButtons();
    }

    /** Takes back a half-played hand turn (dice, color or Move changed in the middle). */
    private void cancelHandTurn() {
        if (handTurnStart != null && !handPlayed.isEmpty()) board = handTurnStart;
        handTurnStart = null;
        handPlayed.clear();
        setSelected(-1);
        if (boardView != null) refresh();
    }

    private List<Integer> targetsFrom(int from) {
        List<Integer> res = new ArrayList<>();
        for (List<int[]> m : handLegal) {
            if (m.size() <= handPlayed.size()) continue;
            boolean ok = true;
            for (int i = 0; i < handPlayed.size(); i++) {
                if (m.get(i)[0] != handPlayed.get(i)[0] || m.get(i)[1] != handPlayed.get(i)[1]) {
                    ok = false;
                    break;
                }
            }
            if (!ok) continue;
            int pos = from;
            for (int k = handPlayed.size(); k < m.size(); k++) {
                int[] st = m.get(k);
                if (st[0] != pos) break;
                pos = st[1];
                if (!res.contains(pos)) res.add(pos);
                if (pos == 0) break;
            }
        }
        return res;
    }

    /** Move on: tap a checker of the chosen color, then where it goes — only legal moves for the dice. */
    private void handleMoveTap(int idx) {
        if (selected < 0) {
            if (isChosenColor(idx)) {
                if (!ensureHandTurn()) return;
                if (targetsFrom(toMover(idx)).isEmpty()) {
                    Toast.makeText(this, t("cantMove"), Toast.LENGTH_SHORT).show();
                    return;
                }
                setSelected(idx);
            } else if (idx >= 0 && idx <= 25 && board.pips[idx] != 0) {
                Toast.makeText(this, String.format(t("wrongColor"), colorName(moveWhite)), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (idx == selected) {
            setSelected(-1);
            return;
        }
        List<int[]> path = Rules.findPath(handLegal, handPlayed, toMover(selected), toMover(idx));
        if (path == null) {
            if (isChosenColor(idx) && !targetsFrom(toMover(idx)).isEmpty()) {
                setSelected(idx); // pick up another checker instead
            } else {
                Toast.makeText(this, t("illegal"), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        Board mb = moverBoard();
        for (int[] st : path) Rules.applyStep(mb, st[0], st[1]);
        board = moveWhite ? mb : mb.flipped();
        handPlayed.addAll(path);
        setSelected(-1);
        positionChanged();
        if (announceIfOver()) return;
        if (Rules.isComplete(handLegal, handPlayed)) {
            String msg = String.format(t("turnDone"), colorName(moveWhite), handD1, handD2, colorName(!moveWhite));
            endHandTurn();
            resultView.setText(msg);
        }
    }

    private void positionChanged() {
        clearResult();
        refresh();
    }

    private void clearResult() {
        lastMove = null;
        if (resultView != null) resultView.setText(winText()); // the win message stays until a new game
        if (boardView != null) boardView.setArrows(null);
    }

    private void refresh() {
        boardView.setBoard(board);
        pipsView.setText(String.format(t("pips"), board.myPips(), board.oppPips()));
        if (lastMove != null) showMove(lastMove);
        if (board.result() != 0 && resultView != null) resultView.setText(winText()); // e.g. after a language change
    }

    private int dieValue(Spinner s) {
        return s.getSelectedItemPosition() + 1;
    }

    private void askBestMove() {
        if (board.result() != 0) {
            Toast.makeText(this, t("gameOver"), Toast.LENGTH_SHORT).show();
            return;
        }
        // A half-played hand turn is taken back first: the engine plays the whole roll
        if (handTurnStart != null && !handPlayed.isEmpty()) cancelHandTurn();
        final boolean black = !moveWhite;
        if ((black ? board.oppCount() : board.myCount()) == 0) {
            resultView.setText(String.format(t("noColor"), t(black ? "black" : "white")));
            return;
        }
        // The engine always plays "the player on roll": for black, ask with the board seen from black's side
        final String id = PositionId.encode(black ? board.flipped() : board);
        final int d1 = dieValue(die1);
        final int d2 = dieValue(die2);
        final Board asked = board.copy();
        resultView.setText(t("thinking"));
        bestButton.setEnabled(false);
        executor.submit(() -> {
            String move = null;
            String error = null;
            try {
                move = engine.bestMove(id, d1, d2);
            } catch (Exception e) {
                error = e.getMessage();
            }
            final String m = move;
            final String err = error;
            main.post(() -> {
                bestButton.setEnabled(true);
                if (!java.util.Arrays.equals(asked.pips, board.pips) || black == moveWhite) {
                    resultView.setText("");
                    return; // board changed meanwhile
                }
                if (err != null) {
                    resultView.setText(String.format(t("engineErr"), err));
                    return;
                }
                lastMove = m;
                lastMoveBlack = black;
                showMove(m);
            });
        });
    }

    private void showMove(String move) {
        if (move.equals("pass")) {
            resultView.setText(t("pass"));
            boardView.setArrows(null);
            return;
        }
        // Keep the move notation left-to-right inside Hebrew text; black's move is shown with the board's numbers
        String shown = lastMoveBlack ? toBoardNumbers(move) : move;
        resultView.setText(String.format(t("resultColor"), t(lastMoveBlack ? "black" : "white"), "\u2066" + shown + "\u2069"));
        boardView.setArrows(Board.parseMove(move), lastMoveBlack);
    }

    private void applyBestMove() {
        if (lastMove == null) {
            Toast.makeText(this, t("noMove"), Toast.LENGTH_SHORT).show();
            return;
        }
        setSelected(-1);
        boolean wasWhite = !lastMoveBlack;
        if (lastMoveBlack) {
            Board f = board.flipped();
            f.applyMove(lastMove);
            board = f.flipped();
        } else {
            board.applyMove(lastMove);
        }
        handTurnStart = null;
        handPlayed.clear();
        positionChanged();
        if (announceIfOver()) return;
        // the turn passes to the other color
        moveWhite = !wasWhite;
        updateModeButtons();
        resultView.setText(String.format(t("turnDone"), colorName(wasWhite), dieValue(die1), dieValue(die2), colorName(!wasWhite)));
    }

    /** The win message for the current board ("" if the game is not over). */
    private String winText() {
        int r = board.result();
        if (r == 0) return "";
        return String.format(t("win" + Math.abs(r)), colorName(r > 0));
    }

    /** If a color has borne off all its checkers, announces the winner. Returns true when the game is over. */
    private boolean announceIfOver() {
        int r = board.result();
        if (r == 0) return false;
        String msg = winText();
        handTurnStart = null;
        handPlayed.clear();
        lastMove = null;
        setSelected(-1);
        boardView.setArrows(null);
        resultView.setText(msg);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        return true;
    }

    /** Black's move from the engine (black's numbering) written with the numbers printed on the board. */
    private static String toBoardNumbers(String move) {
        StringBuilder sb = new StringBuilder();
        for (int[] st : Board.parseMove(move)) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(st[0] == 25 ? "bar" : String.valueOf(25 - st[0])).append('/')
              .append(st[1] == 0 ? "off" : String.valueOf(25 - st[1]));
        }
        return sb.toString();
    }
}
