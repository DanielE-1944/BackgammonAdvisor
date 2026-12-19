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

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String[][] TEXT = {
            // key, English, Hebrew
            {"title", "Backgammon Advisor", "יועץ שש-בש"},
            {"lang", "עברית", "English"},
            {"move", "Move", "הזזה"},
            {"addWhite", "+ White", "+ לבן"},
            {"addBlack", "+ Black", "+ שחור"},
            {"hint", "Move: tap a checker (white or black), then tap where it goes — tap OFF to bear it off. + White / + Black: tap a point to add a checker. Long-press removes a checker. You (white) move from 24 to 1, home bottom right.",
                    "הזזה: מקישים על אבן (לבנה או שחורה) ואז על המקום שאליו היא זזה — OFF להוצאה מהלוח. ‎+ לבן / + שחור: מקישים על נקודה כדי להוסיף אבן. לחיצה ארוכה מסירה אבן. אתה (לבן) נע מ-24 ל-1, הבית שלך למטה מימין."},
            {"blocked", "That point is blocked (2+ opposing checkers).", "הנקודה חסומה (2 אבנים או יותר של היריב)."},
            {"dice", "Your dice:", "הקוביות שלך:"},
            {"roll", "Roll", "הטל"},
            {"best", "Best move", "המהלך הטוב ביותר"},
            {"apply", "Apply move", "בצע מהלך"},
            {"start", "Starting position", "עמדת פתיחה"},
            {"clear", "Clear board", "נקה לוח"},
            {"pips", "Pip count — you: %d   opponent: %d", "ספירת נקודות — אתה: %d   יריב: %d"},
            {"thinking", "Thinking…", "חושב…"},
            {"result", "Best move: %s", "המהלך הטוב ביותר: %s"},
            {"pass", "No legal move — you must pass.", "אין מהלך חוקי — אתה מפסיד את התור."},
            {"noMine", "Place at least one of your checkers.", "הצב לפחות אבן אחת שלך."},
            {"full", "Each side has at most 15 checkers.", "לכל צד יש לכל היותר 15 אבנים."},
            {"engineErr", "Engine error: %s", "שגיאת מנוע: %s"},
            {"noMove", "Ask for the best move first.", "בקש קודם את המהלך הטוב ביותר."},
            {"footer", "Engine: wildbg (MIT / Apache-2.0) · no doubling-cube advice",
                    "מנוע: wildbg (MIT / Apache-2.0) · ללא ייעוץ על קוביית ההכפלה"},
    };

    private boolean hebrew;
    private Board board = Board.start();
    private String lastMove;
    private static final int MODE_MOVE = 0, MODE_ADD_WHITE = 1, MODE_ADD_BLACK = 2;
    private int mode = MODE_MOVE;
    private int selected = -1;

    private Engine engine;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private LinearLayout root;
    private BoardView boardView;
    private TextView titleView, pipsView, hintView, diceLabel, resultView, footerView;
    private Button langButton, rollButton, bestButton, applyButton, startButton, clearButton;
    private Button moveButton, addWhiteButton, addBlackButton;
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
                if (mode == MODE_MOVE) {
                    handleMoveTap(idx);
                    return;
                }
                if (idx == Board.OFF) return;
                boolean mine = mode == MODE_ADD_WHITE;
                if (!board.add(idx, mine)) {
                    if ((mine && board.myCount() >= Board.MAX) || (!mine && board.oppCount() >= Board.MAX)) {
                        Toast.makeText(MainActivity.this, t("full"), Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                positionChanged();
            }

            @Override
            public void onPointLongPress(int idx) {
                if (idx == Board.OFF) return;
                setSelected(-1);
                if (board.remove(idx)) positionChanged();
            }
        });

        pipsView = new TextView(this);
        pipsView.setTextSize(14);
        pipsView.setTextColor(Color.DKGRAY);
        pipsView.setPadding(0, dp(6), 0, dp(6));
        root.addView(pipsView);

        // Edit mode: move checkers, or add white / black checkers
        LinearLayout modeRow = row();
        moveButton = new Button(this);
        addWhiteButton = new Button(this);
        addBlackButton = new Button(this);
        moveButton.setOnClickListener(v -> setMode(MODE_MOVE));
        addWhiteButton.setOnClickListener(v -> setMode(MODE_ADD_WHITE));
        addBlackButton.setOnClickListener(v -> setMode(MODE_ADD_BLACK));
        modeRow.addView(moveButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        modeRow.addView(addWhiteButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        modeRow.addView(addBlackButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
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
            board = Board.start();
            setSelected(-1);
            positionChanged();
        });
        clearButton = new Button(this);
        clearButton.setOnClickListener(v -> {
            board = new Board();
            setSelected(-1);
            positionChanged();
        });
        setupRow.addView(startButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        setupRow.addView(clearButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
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
        clearButton.setText(t("clear"));
        footerView.setText(t("footer"));
        setTitle(t("title"));
    }

    private void setMode(int m) {
        mode = m;
        setSelected(-1);
        updateModeButtons();
    }

    private void updateModeButtons() {
        styleMode(moveButton, t("move"), mode == MODE_MOVE);
        styleMode(addWhiteButton, t("addWhite"), mode == MODE_ADD_WHITE);
        styleMode(addBlackButton, t("addBlack"), mode == MODE_ADD_BLACK);
    }

    private void styleMode(Button b, String label, boolean active) {
        b.setText(active ? "\u2714 " + label : label);
        b.setAlpha(active ? 1f : 0.55f);
        b.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
    }

    private void setSelected(int idx) {
        selected = idx;
        if (boardView != null) boardView.setSelected(idx);
    }

    /** Move mode: first tap picks up a checker, second tap puts it down. */
    private void handleMoveTap(int idx) {
        if (selected < 0) {
            if (idx >= 0 && idx <= 25 && board.pips[idx] != 0) setSelected(idx);
            return;
        }
        if (idx == selected) {
            setSelected(-1);
            return;
        }
        int res = board.moveChecker(selected, idx);
        if (res == Board.MOVE_BLOCKED) {
            Toast.makeText(this, t("blocked"), Toast.LENGTH_SHORT).show();
            return;
        }
        if (res == Board.MOVE_OK) {
            setSelected(-1);
            positionChanged();
        } else if (idx >= 0 && idx <= 25 && board.pips[idx] != 0) {
            setSelected(idx); // tapped another checker: pick that one up instead
        }
    }

    private void positionChanged() {
        clearResult();
        refresh();
    }

    private void clearResult() {
        lastMove = null;
        if (resultView != null) resultView.setText("");
        if (boardView != null) boardView.setArrows(null);
    }

    private void refresh() {
        boardView.setBoard(board);
        pipsView.setText(String.format(t("pips"), board.myPips(), board.oppPips()));
        if (lastMove != null) showMove(lastMove);
    }

    private int dieValue(Spinner s) {
        return s.getSelectedItemPosition() + 1;
    }

    private void askBestMove() {
        if (board.myCount() == 0) {
            resultView.setText(t("noMine"));
            return;
        }
        final String id = PositionId.encode(board);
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
                if (!java.util.Arrays.equals(asked.pips, board.pips)) {
                    resultView.setText("");
                    return; // board changed meanwhile
                }
                if (err != null) {
                    resultView.setText(String.format(t("engineErr"), err));
                    return;
                }
                lastMove = m;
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
        // Keep the move notation left-to-right inside Hebrew text
        resultView.setText(String.format(t("result"), "\u2066" + move + "\u2069"));
        boardView.setArrows(Board.parseMove(move));
    }

    private void applyBestMove() {
        if (lastMove == null) {
            Toast.makeText(this, t("noMove"), Toast.LENGTH_SHORT).show();
            return;
        }
        setSelected(-1);
        board.applyMove(lastMove);
        positionChanged();
    }
}
