package com.backgammonadvisor.app;

import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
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
            {"tabAnalyze", "Analyze", "ניתוח"},
            {"tabPlay", "Play vs engine", "משחק נגד המנוע"},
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
            {"pipsPlay", "Pip count — you: %d   engine: %d", "ספירת נקודות — אתה: %d   מנוע: %d"},
            {"thinking", "Thinking…", "חושב…"},
            {"result", "Best move: %s", "המהלך הטוב ביותר: %s"},
            {"pass", "No legal move — you must pass.", "אין מהלך חוקי — אתה מפסיד את התור."},
            {"noMine", "Place at least one of your checkers.", "הצב לפחות אבן אחת שלך."},
            {"full", "Each side has at most 15 checkers.", "לכל צד יש לכל היותר 15 אבנים."},
            {"engineErr", "Engine error: %s", "שגיאת מנוע: %s"},
            {"noMove", "Ask for the best move first.", "בקש קודם את המהלך הטוב ביותר."},
            // Play vs engine
            {"newGame", "New game", "משחק חדש"},
            {"undo", "Undo", "בטל"},
            {"hintBtn", "Hint", "רמז"},
            {"playBest", "Play best move", "שחק את המהלך הטוב ביותר"},
            {"youPlayedBest", "You played the best move: %s", "שיחקת את המהלך הטוב ביותר: %s"},
            {"newGameStatus", "New game — tap 🎲 Roll: you and the engine each roll one die. The higher number starts.", "משחק חדש — הקש 🎲 הטל: אתה והמנוע מטילים קובייה אחת כל אחד. המספר הגבוה מתחיל."},
            {"openingTie", "Opening roll — you %d, engine %d. A tie — tap 🎲 Roll again.", "הטלת פתיחה — אתה %d, המנוע %d. תיקו — הקש 🎲 הטל שוב."},
            {"openingDice", "You %s   ·   Engine %s", "אתה %s   ·   המנוע %s"},
            {"openingYouRolled", "You rolled %d. Tap 🎲 Roll again to roll the engine's die.", "הטלת %d. הקש 🎲 הטל שוב כדי להטיל את הקובייה של המנוע."},
            {"openingDone", "Opening roll — you %d, engine %d. %s Tap ▶ Start.", "הטלת פתיחה — אתה %d, המנוע %d. %s הקש ▶ התחל."},
            {"startGame", "▶ Start", "▶ התחל"},
            {"newGameStatusReal", "New game — enter the opening roll, then tap who starts.", "משחק חדש — הזן את הטלת הפתיחה ובחר מי מתחיל."},
            {"opening", "Opening roll — you %d, engine %d. %s", "הטלת פתיחה — אתה %d, המנוע %d. %s"},
            {"openYou", "You start.", "אתה מתחיל."},
            {"openEngine", "The engine starts.", "המנוע מתחיל."},
            {"iStart", "I start", "אני מתחיל"},
            {"engineStarts", "Engine starts", "המנוע מתחיל"},
            {"playMyRoll", "Play my roll", "שחק את ההטלה שלי"},
            {"enginePlays", "Engine plays this roll", "המנוע משחק את ההטלה"},
            {"enterEngineDice", "Engine's turn — tap 🎲 Roll.", "תור המנוע — הקש 🎲 הטל."},
            {"enterEngineDiceReal", "Engine's turn — enter its dice and tap \"Engine plays this roll\".", "תור המנוע — הזן את הקוביות שלו והקש \"המנוע משחק את ההטלה\"."},
            {"randomRoll", "🎲 Roll", "🎲 הטל"},
            {"realDiceOff", "Real dice: off", "קוביות אמיתיות: כבוי"},
            {"realDiceOn", "Real dice: on", "קוביות אמיתיות: פעיל"},
            {"yourMove", "Your move: %d-%d. Tap a checker, then where it goes.", "התור שלך: %d-%d. מקישים על אבן ואז על היעד."},
            {"youPass", "No legal move with %d-%d — you pass.", "אין מהלך חוקי עם %d-%d — אתה מוותר על התור."},
            {"engineThinking", "Engine rolled %d-%d… thinking", "המנוע הטיל %d-%d… חושב"},
            {"enginePlayed", "Engine rolled %d-%d and played %s.", "המנוע הטיל %d-%d ושיחק %s."},
            {"enginePassed", "Engine rolled %d-%d and cannot move.", "המנוע הטיל %d-%d ואין לו מהלך."},
            {"tapRoll", "Your turn — tap 🎲 Roll.", "תורך — הקש 🎲 הטל."},
            {"tapRollReal", "Your turn — enter your dice and tap \"Play my roll\".", "תורך — הזן את הקוביות שלך והקש \"שחק את ההטלה שלי\"."},
            {"cantMove", "That checker can't move with these dice.", "האבן הזו לא יכולה לזוז עם הקוביות האלה."},
            {"illegal", "Not a legal move for your dice.", "זה לא מהלך חוקי לקוביות שלך."},
            {"youWin", "You win! 🎉", "ניצחת! 🎉"},
            {"youWinGammon", "You win a gammon! 🎉", "ניצחת בגמון! 🎉"},
            {"engineWins", "The engine wins.", "המנוע ניצח."},
            {"engineWinsGammon", "The engine wins a gammon.", "המנוע ניצח בגמון."},
            {"hintText", "Hint: %s", "רמז: %s"},
            {"playHelp", "You are white and move from 24 to 1. Two ways to play your roll: tap \"Play best move\" to let the engine move for you, or move yourself — tap a checker, yellow dots show where it can go (OFF to bear off). \"Hint\" only shows the best move.",
                    "אתה הלבן ונע מ-24 ל-1. שתי דרכים לשחק את ההטלה: \"שחק את המהלך הטוב ביותר\" — המנוע מזיז בשבילך, או להזיז בעצמך — מקישים על אבן ונקודות צהובות מראות לאן היא יכולה לזוז (OFF להוצאה). \"רמז\" רק מראה את המהלך הטוב ביותר."},
            {"footer", "Engine: wildbg (MIT / Apache-2.0) · no doubling-cube advice",
                    "מנוע: wildbg (MIT / Apache-2.0) · ללא ייעוץ על קוביית ההכפלה"},
    };

    private static final String[] DIE_FACES = {"", "⚀", "⚁", "⚂", "⚃", "⚄", "⚅"};

    private boolean hebrew;

    // ---- Analyze mode state
    private Board board = Board.start();
    private String lastMove;
    private static final int MODE_MOVE = 0, MODE_ADD_WHITE = 1, MODE_ADD_BLACK = 2;
    private int mode = MODE_MOVE;
    private int selected = -1;

    // ---- Play mode state
    private boolean playing = false;
    private static final int P_OPEN_ENGINE = 6, P_OPEN_DONE = 7;
    private int openW, openB;
    private static final int P_START = 4, P_ROLL = 0, P_MOVE = 1, P_ENGINE_DICE = 5, P_ENGINE = 2, P_OVER = 3;
    private int phase = P_OVER;
    private Board game;
    private Board turnStart;
    private int pd1, pd2;
    private List<List<int[]>> legal = new ArrayList<>();
    private final List<int[]> played = new ArrayList<>();
    private int playSelected = -1;
    private String statusKey;
    private Object[] statusArgs = new Object[0];
    private String statusExtra = "";
    private int gameId = 0;

    private Engine engine;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private LinearLayout root, analyzePanel, playPanel;
    private BoardView boardView;
    private TextView titleView, pipsView, hintView, diceLabel, resultView, footerView;
    private TextView statusView, playDiceView, playHelpView;
    private Button langButton, rollButton, bestButton, applyButton, startButton, clearButton;
    private Button moveButton, addWhiteButton, addBlackButton;
    private Button playBestButton;
    private Button tabAnalyze, tabPlay, goButton, engineStartButton, randomButton, undoButton, hintButton, newGameButton;
    private Spinner pDie1, pDie2;
    private TextView playDiceLabel;
    private LinearLayout realDiceRow, realDiceButtons;
    private Button realDiceButton;
    private boolean realDice = false;
    private Spinner die1, die2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // A game in progress is kept in memory, so the screen stays in portrait
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        hebrew = prefs.getBoolean("hebrew", false);
        realDice = prefs.getBoolean("realDice", false);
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
        showAnalyze();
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

    private LinearLayout.LayoutParams weight1() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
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
        titleRow.addView(titleView, weight1());
        langButton = new Button(this);
        langButton.setOnClickListener(v -> {
            hebrew = !hebrew;
            getPreferences(MODE_PRIVATE).edit().putBoolean("hebrew", hebrew).apply();
            applyLanguage();
            refresh();
        });
        titleRow.addView(langButton);
        root.addView(titleRow);

        // Tabs
        LinearLayout tabs = row();
        tabAnalyze = new Button(this);
        tabPlay = new Button(this);
        tabAnalyze.setOnClickListener(v -> showAnalyze());
        tabPlay.setOnClickListener(v -> showPlay());
        tabs.addView(tabAnalyze, weight1());
        tabs.addView(tabPlay, weight1());
        root.addView(tabs);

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
                if (playing) {
                    handlePlayTap(idx);
                } else {
                    handleAnalyzeTap(idx);
                }
            }

            @Override
            public void onPointLongPress(int idx) {
                if (playing || idx == Board.OFF) return;
                setSelected(-1);
                if (board.remove(idx)) positionChanged();
            }
        });

        pipsView = new TextView(this);
        pipsView.setTextSize(14);
        pipsView.setTextColor(Color.DKGRAY);
        pipsView.setPadding(0, dp(6), 0, dp(6));
        root.addView(pipsView);

        buildAnalyzePanel();
        buildPlayPanel();
        root.addView(analyzePanel);
        root.addView(playPanel);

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

    private void buildAnalyzePanel() {
        analyzePanel = new LinearLayout(this);
        analyzePanel.setOrientation(LinearLayout.VERTICAL);

        // Edit mode: move checkers, or add white / black checkers
        LinearLayout modeRow = row();
        moveButton = new Button(this);
        addWhiteButton = new Button(this);
        addBlackButton = new Button(this);
        moveButton.setOnClickListener(v -> setMode(MODE_MOVE));
        addWhiteButton.setOnClickListener(v -> setMode(MODE_ADD_WHITE));
        addBlackButton.setOnClickListener(v -> setMode(MODE_ADD_BLACK));
        modeRow.addView(moveButton, weight1());
        modeRow.addView(addWhiteButton, weight1());
        modeRow.addView(addBlackButton, weight1());
        analyzePanel.addView(modeRow);

        hintView = new TextView(this);
        hintView.setTextSize(13);
        hintView.setTextColor(Color.GRAY);
        analyzePanel.addView(hintView);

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
        analyzePanel.addView(diceRow);

        // Action row
        LinearLayout actions = row();
        bestButton = new Button(this);
        bestButton.setOnClickListener(v -> askBestMove());
        applyButton = new Button(this);
        applyButton.setOnClickListener(v -> applyBestMove());
        actions.addView(bestButton, weight1());
        actions.addView(applyButton, weight1());
        analyzePanel.addView(actions);

        resultView = new TextView(this);
        resultView.setTextSize(20);
        resultView.setTypeface(Typeface.DEFAULT_BOLD);
        resultView.setTextColor(Color.parseColor("#2E6B3F"));
        resultView.setPadding(0, dp(10), 0, dp(10));
        resultView.setGravity(Gravity.CENTER);
        analyzePanel.addView(resultView);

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
        setupRow.addView(startButton, weight1());
        setupRow.addView(clearButton, weight1());
        analyzePanel.addView(setupRow);
    }

    private void buildPlayPanel() {
        playPanel = new LinearLayout(this);
        playPanel.setOrientation(LinearLayout.VERTICAL);

        playDiceView = new TextView(this);
        playDiceView.setTextSize(40);
        playDiceView.setTextColor(Color.parseColor("#3E2510"));
        playDiceView.setGravity(Gravity.CENTER);
        playPanel.addView(playDiceView);

        statusView = new TextView(this);
        statusView.setTextSize(17);
        statusView.setTypeface(Typeface.DEFAULT_BOLD);
        statusView.setTextColor(Color.parseColor("#2E6B3F"));
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(0, dp(4), 0, dp(8));
        playPanel.addView(statusView);

        // The app rolls: one big button
        randomButton = new Button(this);
        randomButton.setTextSize(20);
        randomButton.setOnClickListener(v -> rollAndPlay());
        playPanel.addView(randomButton);

        // Optional: real dice entered by hand (hidden unless "Real dice" is on)
        realDiceRow = row();
        playDiceLabel = new TextView(this);
        playDiceLabel.setTextSize(16);
        realDiceRow.addView(playDiceLabel);
        pDie1 = diceSpinner();
        pDie2 = diceSpinner();
        realDiceRow.addView(pDie1);
        realDiceRow.addView(pDie2);
        playPanel.addView(realDiceRow);

        LinearLayout r0 = row();
        realDiceButtons = r0;
        goButton = new Button(this);
        goButton.setOnClickListener(v -> onGo());
        engineStartButton = new Button(this);
        engineStartButton.setOnClickListener(v -> {
            if (phase == P_START) engineTurn(dieValue(pDie1), dieValue(pDie2));
        });
        r0.addView(goButton, weight1());
        r0.addView(engineStartButton, weight1());
        playPanel.addView(r0);

        LinearLayout r1 = row();
        undoButton = new Button(this);
        undoButton.setOnClickListener(v -> undoTurn());
        hintButton = new Button(this);
        hintButton.setOnClickListener(v -> showHint());
        r1.addView(undoButton, weight1());
        r1.addView(hintButton, weight1());
        playPanel.addView(r1);

        playBestButton = new Button(this);
        playBestButton.setOnClickListener(v -> playBestMove());
        playPanel.addView(playBestButton);

        newGameButton = new Button(this);
        newGameButton.setOnClickListener(v -> newGame());
        playPanel.addView(newGameButton);

        realDiceButton = new Button(this);
        realDiceButton.setOnClickListener(v -> {
            realDice = !realDice;
            getPreferences(MODE_PRIVATE).edit().putBoolean("realDice", realDice).apply();
            updatePlayButtons();
            renderStatus();
        });
        playPanel.addView(realDiceButton);

        playHelpView = new TextView(this);
        playHelpView.setTextSize(13);
        playHelpView.setTextColor(Color.GRAY);
        playHelpView.setPadding(0, dp(6), 0, 0);
        playPanel.addView(playHelpView);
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
        updateTabs();
        hintView.setText(t("hint"));
        diceLabel.setText(t("dice"));
        rollButton.setText(t("roll"));
        bestButton.setText(t("best"));
        applyButton.setText(t("apply"));
        startButton.setText(t("start"));
        clearButton.setText(t("clear"));
        playDiceLabel.setText(t("dice"));
        randomButton.setText(t("randomRoll"));
        engineStartButton.setText(t("engineStarts"));
        undoButton.setText(t("undo"));
        hintButton.setText(t("hintBtn"));
        playBestButton.setText(t("playBest"));
        newGameButton.setText(t("newGame"));
        playHelpView.setText(t("playHelp"));
        footerView.setText(t("footer"));
        setTitle(t("title"));
        if (statusKey != null) renderStatus();
        if (goButton != null) updatePlayButtons();
    }

    // ======================================================================
    // Tabs
    // ======================================================================

    private void updateTabs() {
        styleMode(tabAnalyze, t("tabAnalyze"), !playing);
        styleMode(tabPlay, t("tabPlay"), playing);
    }

    private void showAnalyze() {
        playing = false;
        analyzePanel.setVisibility(View.VISIBLE);
        playPanel.setVisibility(View.GONE);
        boardView.setTargets(null);
        boardView.setSelected(selected);
        updateTabs();
        clearResult();
        refresh();
    }

    private void showPlay() {
        playing = true;
        analyzePanel.setVisibility(View.GONE);
        playPanel.setVisibility(View.VISIBLE);
        updateTabs();
        boardView.setArrows(null);
        if (game == null) {
            newGame();
        } else {
            setPlaySelected(-1);
            refresh();
            updatePlayButtons();
        }
    }

    private void refresh() {
        if (playing) {
            boardView.setBoard(game);
            pipsView.setText(String.format(t("pipsPlay"), game.myPips(), game.oppPips()));
        } else {
            boardView.setBoard(board);
            pipsView.setText(String.format(t("pips"), board.myPips(), board.oppPips()));
            if (lastMove != null) showMove(lastMove);
        }
    }

    // ======================================================================
    // Analyze mode
    // ======================================================================

    private void handleAnalyzeTap(int idx) {
        if (mode == MODE_MOVE) {
            handleMoveTap(idx);
            return;
        }
        if (idx == Board.OFF) return;
        boolean mine = mode == MODE_ADD_WHITE;
        if (!board.add(idx, mine)) {
            if ((mine && board.myCount() >= Board.MAX) || (!mine && board.oppCount() >= Board.MAX)) {
                Toast.makeText(this, t("full"), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        positionChanged();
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
        if (boardView != null && !playing) boardView.setSelected(idx);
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
        if (boardView != null && !playing) boardView.setArrows(null);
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
                if (playing || !java.util.Arrays.equals(asked.pips, board.pips)) {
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
        resultView.setText(String.format(t("result"), ltr(move)));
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

    private static String ltr(String s) {
        return "\u2066" + s + "\u2069";
    }

    // ======================================================================
    // Play vs engine
    // ======================================================================

    private void newGame() {
        gameId++;
        game = Board.start();
        phase = P_START;
        setPlaySelected(-1);
        boardView.setArrows(null);
        refresh();
        phase = P_START;
        playDiceView.setText("🎲");
        setStatus(realDice ? "newGameStatusReal" : "newGameStatus", new Object[0], "");
        updatePlayButtons();
    }

    /** 🎲 Roll: the app rolls the dice and the turn is played right away. */
    private void rollAndPlay() {
        if (phase == P_START) {
            // Opening roll, step 1: your die
            openW = random.nextInt(6) + 1;
            phase = P_OPEN_ENGINE;
            playDiceView.setText(String.format(t("openingDice"), DIE_FACES[openW], "?"));
            setStatus("openingYouRolled", new Object[]{openW}, "");
            updatePlayButtons();
            return;
        }
        if (phase == P_OPEN_ENGINE) {
            // Step 2: the engine's die
            openB = random.nextInt(6) + 1;
            playDiceView.setText(String.format(t("openingDice"), DIE_FACES[openW], DIE_FACES[openB]));
            if (openW == openB) {
                phase = P_START;
                setStatus("openingTie", new Object[]{openW, openB}, "");
            } else {
                phase = P_OPEN_DONE;
                setStatus("openingDone", new Object[]{openW, openB, t(openW > openB ? "openYou" : "openEngine")}, "");
            }
            updatePlayButtons();
            return;
        }
        if (phase == P_OPEN_DONE) {
            // Step 3: the winner plays both numbers
            if (openW > openB) {
                showDice(openW, openB);
                startYourTurn(openW, openB, String.format(t("opening"), openW, openB, t("openYou")));
            } else {
                showDice(openB, openW);
                engineTurn(openB, openW);
            }
            return;
        }
        if (phase != P_ROLL && phase != P_ENGINE_DICE) return;
        int d1 = random.nextInt(6) + 1, d2 = random.nextInt(6) + 1;
        showDice(d1, d2);
        if (phase == P_ROLL) startYourTurn(d1, d2, "");
        else engineTurn(d1, d2);
    }

    /** Puts the rolled numbers into the dice pickers, so the screen shows what was rolled. */
    private void showDice(int d1, int d2) {
        pDie1.setSelection(d1 - 1);
        pDie2.setSelection(d2 - 1);
    }

    /** The main button: "I start" / "Play my roll" / "Engine plays this roll", depending on the phase. */
    private void onGo() {
        int d1 = dieValue(pDie1), d2 = dieValue(pDie2);
        if (phase == P_START || phase == P_ROLL) {
            startYourTurn(d1, d2, "");
        } else if (phase == P_ENGINE_DICE) {
            engineTurn(d1, d2);
        }
    }

    private void startYourTurn(int d1, int d2, String prefix) {
        pd1 = d1;
        pd2 = d2;
        turnStart = game.copy();
        played.clear();
        legal = Rules.legalMoves(game, d1, d2);
        setPlaySelected(-1);
        playDiceView.setText(DIE_FACES[d1] + " " + DIE_FACES[d2]);
        if (legal.isEmpty()) {
            phase = P_ENGINE_DICE;
            setStatus("youPass", new Object[]{d1, d2}, prefix);
            statusExtra = realDice ? "enterEngineDiceReal" : "enterEngineDice";
            renderStatus();
            updatePlayButtons();
            return;
        }
        phase = P_MOVE;
        setPlaySelected(-1); // shows which checkers can move
        setStatus("yourMove", new Object[]{d1, d2}, prefix);
        updatePlayButtons();
    }

    private void handlePlayTap(int idx) {
        if (phase != P_MOVE) return;
        int dest = idx == Board.OFF ? 0 : idx;
        if (playSelected < 0) {
            selectIfMovable(idx);
            return;
        }
        if (idx == playSelected) {
            setPlaySelected(-1);
            return;
        }
        List<int[]> path = Rules.findPath(legal, played, playSelected, dest);
        if (path == null) {
            if (idx >= 1 && idx <= 25 && game.pips[idx] > 0 && !targetsFrom(idx).isEmpty()) {
                setPlaySelected(idx); // pick up another checker instead
            } else {
                Toast.makeText(this, t("illegal"), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        for (int[] s : path) Rules.applyStep(game, s[0], s[1]);
        played.addAll(path);
        setPlaySelected(-1);
        refresh();
        updatePlayButtons();
        if (Rules.isComplete(legal, played)) finishYourTurn();
    }

    private void selectIfMovable(int idx) {
        if (idx < 1 || idx > 25 || game.pips[idx] <= 0) return;
        if (targetsFrom(idx).isEmpty()) {
            Toast.makeText(this, t("cantMove"), Toast.LENGTH_SHORT).show();
            return;
        }
        setPlaySelected(idx);
    }

    /** Every point the checker on 'from' can reach this turn (one or more dice in a row). */
    private List<Integer> targetsFrom(int from) {
        List<Integer> res = new ArrayList<>();
        for (List<int[]> m : legal) {
            if (m.size() <= played.size()) continue;
            boolean prefixOk = true;
            for (int i = 0; i < played.size(); i++) {
                if (m.get(i)[0] != played.get(i)[0] || m.get(i)[1] != played.get(i)[1]) {
                    prefixOk = false;
                    break;
                }
            }
            if (!prefixOk) continue;
            int pos = from;
            for (int k = played.size(); k < m.size(); k++) {
                int[] s = m.get(k);
                if (s[0] != pos) break;
                pos = s[1];
                if (!res.contains(pos)) res.add(pos);
                if (pos == 0) break;
            }
        }
        return res;
    }

    private void setPlaySelected(int idx) {
        playSelected = idx;
        if (!playing) return;
        boardView.setSelected(idx);
        if (idx < 0) {
            boardView.setTargets(null);
            boardView.setMovable(phase == P_MOVE ? movableFroms() : null);
            return;
        }
        boardView.setMovable(null);
        List<Integer> tg = targetsFrom(idx);
        int[] arr = new int[tg.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = tg.get(i) == 0 ? Board.OFF : tg.get(i);
        boardView.setTargets(arr);
    }

    /** Points holding a checker that can make the next legal step. */
    private int[] movableFroms() {
        List<int[]> next = Rules.nextSteps(legal, played);
        List<Integer> froms = new ArrayList<>();
        for (int[] s : next) if (!froms.contains(s[0])) froms.add(s[0]);
        int[] arr = new int[froms.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = froms.get(i);
        return arr;
    }

    private void undoTurn() {
        if (phase != P_MOVE || played.isEmpty()) return;
        game = turnStart.copy();
        played.clear();
        setPlaySelected(-1);
        boardView.setArrows(null);
        refresh();
        updatePlayButtons();
    }

    private void showHint() {
        if (phase != P_MOVE) return;
        undoTurn();
        final Board pos = turnStart.copy();
        final int d1 = pd1, d2 = pd2, id = gameId;
        hintButton.setEnabled(false);
        executor.submit(() -> {
            String m;
            try {
                m = engine.bestMove(PositionId.encode(pos), d1, d2);
            } catch (Exception e) {
                m = null;
            }
            final String move = m;
            main.post(() -> {
                hintButton.setEnabled(true);
                if (id != gameId || phase != P_MOVE || !played.isEmpty() || !playing) return;
                if (move == null) {
                    Toast.makeText(this, String.format(t("engineErr"), "?"), Toast.LENGTH_SHORT).show();
                    return;
                }
                boardView.setArrows(Board.parseMove(move));
                Toast.makeText(this, String.format(t("hintText"), move), Toast.LENGTH_LONG).show();
            });
        });
    }

    /** Option 1 of the user's turn: let the engine play the best move for this roll. */
    private void playBestMove() {
        if (phase != P_MOVE) return;
        undoTurn();
        final Board pos = turnStart.copy();
        final int d1 = pd1, d2 = pd2, id = gameId;
        playBestButton.setEnabled(false);
        hintButton.setEnabled(false);
        executor.submit(() -> {
            String m;
            try {
                m = engine.bestMove(PositionId.encode(pos), d1, d2);
            } catch (Exception e) {
                m = null;
            }
            final String move = m;
            main.post(() -> {
                updatePlayButtons();
                if (id != gameId || phase != P_MOVE || !played.isEmpty() || !playing) return;
                if (move == null) {
                    Toast.makeText(this, String.format(t("engineErr"), "?"), Toast.LENGTH_SHORT).show();
                    return;
                }
                // Play it through the rules, step by step, so the move is always legal
                List<int[]> steps = new ArrayList<>();
                for (int[] s : Board.parseMove(move)) {
                    List<int[]> path = Rules.findPath(legal, steps, s[0], s[1]);
                    if (path == null) {
                        Toast.makeText(this, t("illegal"), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    steps.addAll(path);
                }
                for (int[] s : steps) Rules.applyStep(game, s[0], s[1]);
                played.addAll(steps);
                setPlaySelected(-1);
                refresh();
                boardView.setArrows(null);
                Toast.makeText(this, String.format(t("youPlayedBest"), move), Toast.LENGTH_SHORT).show();
                if (Rules.isComplete(legal, played)) finishYourTurn();
            });
        });
    }

    private void finishYourTurn() {
        phase = P_ENGINE;
        setPlaySelected(-1);
        boardView.setArrows(null);
        updatePlayButtons();
        if (game.myCount() == 0) {
            gameOver(game.oppOff() == 0 ? "youWinGammon" : "youWin");
            return;
        }
        phase = P_ENGINE_DICE;
        setStatus(realDice ? "enterEngineDiceReal" : "enterEngineDice", new Object[0], "");
        updatePlayButtons();
    }

    private void engineTurn(int d1, int d2) {
        phase = P_ENGINE;
        updatePlayButtons();
        playDiceView.setText(DIE_FACES[d1] + " " + DIE_FACES[d2]);
        setStatus("engineThinking", new Object[]{d1, d2}, "");
        final Board flipped = game.flipped();
        final int id = gameId;
        executor.submit(() -> {
            String m;
            String err = null;
            try {
                m = engine.bestMove(PositionId.encode(flipped), d1, d2);
            } catch (Exception e) {
                m = null;
                err = e.getMessage();
            }
            final String move = m;
            final String error = err;
            main.post(() -> {
                if (id != gameId) return;
                if (move == null) {
                    phase = P_OVER;
                    statusKey = null;
                    statusView.setText(String.format(t("engineErr"), error));
                    updatePlayButtons();
                    return;
                }
                flipped.applyMove(move);
                game = flipped.flipped();
                refresh();
                if (!playing) {
                    // user switched to Analyze meanwhile: keep the game, don't draw on the other board
                } else if (move.equals("pass")) {
                    boardView.setArrows(null);
                    setStatus("enginePassed", new Object[]{d1, d2}, "");
                } else {
                    boardView.setOpponentArrows(Board.parseMove(move));
                    setStatus("enginePlayed", new Object[]{d1, d2, ltr(toWhiteNumbers(move))}, "");
                }
                if (game.oppCount() == 0) {
                    gameOver(game.myOff() == 0 ? "engineWinsGammon" : "engineWins");
                    return;
                }
                phase = P_ROLL;
                statusExtra = realDice ? "tapRollReal" : "tapRoll";
                renderStatus();
                updatePlayButtons();
            });
        });
    }

    /** The engine reports black's move in black's numbering; show it with the board's numbers. */
    private static String toWhiteNumbers(String move) {
        StringBuilder sb = new StringBuilder();
        for (int[] s : Board.parseMove(move)) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(s[0] == 25 ? "bar" : String.valueOf(25 - s[0])).append('/')
              .append(s[1] == 0 ? "off" : String.valueOf(25 - s[1]));
        }
        return sb.toString();
    }

    private void gameOver(String key) {
        phase = P_OVER;
        statusExtra = key;
        renderStatus();
        updatePlayButtons();
    }

    /** Status line = optional prefix + main message + optional extra line (both translated). */
    private void setStatus(String key, Object[] args, String prefix) {
        statusKey = key;
        statusArgs = args;
        statusExtra = "";
        statusPrefix = prefix;
        renderStatus();
    }

    private String statusPrefix = "";

    private void renderStatus() {
        if (statusKey == null) return;
        StringBuilder sb = new StringBuilder();
        if (statusPrefix != null && !statusPrefix.isEmpty()) sb.append(statusPrefix).append('\n');
        sb.append(String.format(t(statusKey), statusArgs));
        if (statusExtra != null && !statusExtra.isEmpty()) sb.append('\n').append(t(statusExtra));
        statusView.setText(sb.toString());
    }

    private void updatePlayButtons() {
        boolean diceEntry = phase == P_START || phase == P_ROLL || phase == P_ENGINE_DICE;
        realDiceButton.setText(t(realDice ? "realDiceOn" : "realDiceOff"));
        randomButton.setVisibility(realDice ? View.GONE : View.VISIBLE);
        realDiceRow.setVisibility(realDice ? View.VISIBLE : View.GONE);
        realDiceButtons.setVisibility(realDice ? View.VISIBLE : View.GONE);
        goButton.setVisibility(diceEntry ? View.VISIBLE : View.GONE);
        engineStartButton.setVisibility(phase == P_START ? View.VISIBLE : View.GONE);
        if (phase == P_START) goButton.setText(t("iStart"));
        else if (phase == P_ENGINE_DICE) goButton.setText(t("enginePlays"));
        else goButton.setText(t("playMyRoll"));
        pDie1.setEnabled(diceEntry);
        pDie2.setEnabled(diceEntry);
        randomButton.setEnabled(diceEntry || phase == P_OPEN_ENGINE || phase == P_OPEN_DONE);
        randomButton.setText(t(phase == P_OPEN_DONE ? "startGame" : "randomRoll"));
        undoButton.setEnabled(phase == P_MOVE && !played.isEmpty());
        hintButton.setEnabled(phase == P_MOVE);
        playBestButton.setEnabled(phase == P_MOVE);
    }
}
