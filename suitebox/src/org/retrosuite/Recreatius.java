package org.retrosuite;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.function.Supplier;

/** Recreatius: clàssics del Linux reescrits en blanc i negre. */
public class Recreatius extends Activity {
    private static final String[] NAMES = {"Serp", "Mines", "Sudoku", "Fusta", "Escacs", "Dames", "Go"};      // claus dels rècords
    private static final int[] TITLES = {R.string.snake, R.string.mines, R.string.sudoku, R.string.wood, R.string.chess, R.string.checkers, 0};      // 0: «Go» és igual a tot arreu
    private final Handler clock = new Handler(Looper.getMainLooper());
    private LinearLayout body;
    private Game game;
    private int which;
    private TextView status;
    private Board board;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (game == null || game.delay() == 0 || game.over) return;
            if (game.step()) update();
            clock.postDelayed(this, game.delay());
        }
    };

    private String language;

    @Override protected void attachBaseContext(Context base) {
        language = Lang.chosen(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!language.equals(Lang.chosen(this))) recreate();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Mac.mono = Typeface.createFromAsset(getAssets(), "mono.ttf");
        Mac.bold = Typeface.createFromAsset(getAssets(), "mono-bold.ttf");
        Game.res = getResources();
        FrameLayout desk = new FrameLayout(this);
        desk.setOnClickListener(v -> Mac.home(this));
        if (Build.VERSION.SDK_INT >= 30) desk.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets m = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(m.left, m.top, m.right, m.bottom);
            return WindowInsets.CONSUMED;
        });
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout window = Mac.window(this, getString(R.string.games), () -> Mac.home(this), body);
        Mac.suite(window, this);
        body.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1));
        window.setClickable(true);
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -1);
        wp.setMargins(dp(18), dp(18), dp(12), dp(12));
        desk.addView(window, wp);
        setContentView(desk);
        menu();
    }

    private int dp(float v) { return Mac.dp(this, v); }

    private int best(int i) { return getSharedPreferences("recreatius", MODE_PRIVATE).getInt(NAMES[i], 0); }

    private String name(int i) { return TITLES[i] == 0 ? NAMES[i] : getString(TITLES[i]); }

    private void menu() {
        clock.removeCallbacks(tick);
        game = null;
        body.removeAllViews();
        LinearLayout games = new LinearLayout(this);
        games.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(Mac.ruled(games));
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        for (int i = 0; i < NAMES.length; i++) {
            final int n = i;
            TextView t = Mac.text(this, name(i), 20, true);
            t.setPadding(dp(8), dp(14), dp(8), dp(4));
            TextView r = Mac.text(this, best(i) > 0 ? getString(R.string.best, best(i)) : " ", 12, false);
            r.setPadding(dp(8), 0, 0, dp(10));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.addView(t);
            row.addView(r);
            row.setOnClickListener(v -> start(n));
            games.addView(row);
        }
    }

    private void start(int n) {
        which = n;
        Supplier<Game> make = n == 0 ? Game.Snake::new : n == 1 ? Game.Mines::new : n == 2 ? Game.Sudoku::new : n == 3 ? Game.Wood::new : n == 4 ? Chess::new : n == 5 ? Checkers::new : Go::new;
        game = make.get();
        body.removeAllViews();
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(Mac.text(this, name(n), 18, true), new LinearLayout.LayoutParams(0, -2, 1));
        h.addView(Mac.button(this, "‹", this::menu));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = dp(6);
        h.addView(Mac.button(this, "↻", () -> start(which)), gap);
        body.addView(h);
        status = Mac.text(this, "", 14, true);
        status.setPadding(0, dp(8), 0, dp(8));
        body.addView(status);
        board = new Board(this);
        body.addView(board, game instanceof Go ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(-1, 0, 1));
        TextView help = Mac.text(this, game.help(), 16, false);
        help.setPadding(0, dp(8), 0, 0);
        if (game instanceof Go) {                         // centrat entre el tauler i «Passa»
            help.setPadding(0, 0, 0, 0);
            help.setGravity(Gravity.CENTER_VERTICAL);
            body.addView(help, new LinearLayout.LayoutParams(-1, 0, 1));
        } else body.addView(help);
        if (!(game instanceof Go)) help.setPadding(0, dp(8), 0, 2 * help.getLineHeight());      // dues línies per sota
        if (game instanceof Game.Wood) {
            LinearLayout w = new LinearLayout(this);
            w.setPadding(0, dp(8), 0, 0);
            w.addView(Mac.button(this, getString(R.string.turn), () -> { ((Game.Wood) game).turn(false); update(); }), new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
            q.leftMargin = dp(6);
            w.addView(Mac.button(this, getString(R.string.flip), () -> { ((Game.Wood) game).turn(true); update(); }), q);
            body.addView(w);
        }
        if (game instanceof Go) body.addView(Mac.button(this, getString(R.string.pass), () -> { ((Go) game).pass(); update(); }));
        update();
        resume();
    }

    private void update() {
        if (game.score > best(which)) getSharedPreferences("recreatius", MODE_PRIVATE).edit().putInt(NAMES[which], game.score).apply();
        String s = game.status();
        if (game.over && !game.won) s = getString(R.string.game_over) + "  " + s;
        status.setText(s);
        board.invalidate();
    }

    private void resume() {
        clock.removeCallbacks(tick);
        if (game != null && game.delay() > 0) clock.postDelayed(tick, 400);
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) resume(); else clock.removeCallbacks(tick);       // en pausa si no es veu
    }

    @Override public void onBackPressed() { if (game != null) menu(); else Mac.home(this); }

    private final class Board extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float s, left, x0, y0;
        private boolean swiped, held;
        private final Runnable longPress = () -> { held = true; at(true); performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); };

        Board(Context c) { super(c); p.setTypeface(Mac.bold); }

        @Override protected void onMeasure(int w, int h) {
            if (!(game instanceof Go)) { super.onMeasure(w, h); return; }
            int width = MeasureSpec.getSize(w);           // al Go, just l'alçada del tauler
            setMeasuredDimension(width, (width - 4) / game.cols * game.rows + 4);
        }

        @Override protected void onDraw(Canvas g) {
            s = (float) Math.floor(Math.min((getWidth() - 4f) / game.cols, (getHeight() - 4f) / game.rows));
            left = (float) Math.floor((getWidth() - s * game.cols) / 2);
            Game.box(g, p, left - 2, 0, s * game.cols + 4, s * game.rows + 4, Color.BLACK);
            Game.box(g, p, left, 2, s * game.cols, s * game.rows, Color.WHITE);
            g.translate(left, 2);
            game.draw(g, p, s);
        }

        private void at(boolean hold) {
            int c = (int) Math.floor((x0 - left) / s), r = (int) Math.floor((y0 - 2) / s);
            if (c < 0 || r < 0 || c >= game.cols || r >= game.rows) return;
            if (hold) game.hold(c, r); else game.tap(c, r);
            update();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (game.drags()) {
                if (s > 0) game.touch(e.getActionMasked(), (e.getX() - left) / s, (e.getY() - 2) / s);
                update();
                return true;
            }
            float dx = e.getX() - x0, dy = e.getY() - y0;
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    x0 = e.getX(); y0 = e.getY(); swiped = held = false;
                    if (game instanceof Game.Mines) postDelayed(longPress, 400);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (!swiped && Math.max(Math.abs(dx), Math.abs(dy)) > dp(22)) {
                        swiped = true;
                        removeCallbacks(longPress);
                        if (Math.abs(dx) > Math.abs(dy)) game.swipe(dx > 0 ? 1 : -1, 0); else game.swipe(0, dy > 0 ? 1 : -1);
                        update();
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    removeCallbacks(longPress);
                    if (!swiped && !held) at(false);
                    break;
                default:
                    removeCallbacks(longPress);
            }
            return true;
        }
    }
}
