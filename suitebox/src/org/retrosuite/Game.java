package org.retrosuite;

import android.graphics.*;
import java.util.*;

/** Un joc de graella en blanc i negre. */
abstract class Game {
    static android.content.res.Resources res;      // els textos, en l'idioma triat
    boolean won;
    final int cols, rows;
    final Random random = new Random();
    int score;
    boolean over;
    Game(int cols, int rows) { this.cols = cols; this.rows = rows; }
    abstract void draw(Canvas g, Paint p, float s);
    void tap(int c, int r) { }
    void hold(int c, int r) { }
    void swipe(int dx, int dy) { }
    boolean step() { return false; }          // rellotge; torna cert si cal repintar
    boolean drags() { return false; }        // cert: rep el dit tal qual, en caselles
    void touch(int action, float x, float y) { }
    int delay() { return 0; }                 // 0: sense rellotge
    abstract String status();
    abstract String help();

    static void box(Canvas g, Paint p, float x, float y, float w, float h, int color) {
        p.setColor(color);
        g.drawRect(x, y, x + w, y + h, p);
    }

    static void letter(Canvas g, Paint p, String t, float cx, float cy, float size, int color) {
        p.setColor(color);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        g.drawText(t, cx, cy - (p.ascent() + p.descent()) / 2, p);
    }

    /** El trencaclosques de fusta: encaixar els 12 pentòminos en un rectangle de 10 per 6. */
    static final class Wood extends Game {
        private static final String[] SHAPES = {".XX/XX./.X.", "XXXXX", "XXXX/X...", "XX../.XXX", "XXX/XX.", "XXX/.X./.X.",
                "X.X/XXX", "X../X../XXX", "X../XX./.XX", ".X./XXX/.X.", "XXXX/.X..", "XX./.X./.XX"};
        private final int[][][] shape = new int[12][5][2];
        private final int[][] place = new int[12][];       // on és al tauler; null: a la safata
        private int selected = -1, held = -1;
        private int[] before;
        private float offx, offy, fx, fy, downx, downy;
        private boolean moved;

        Wood() {
            super(10, 14);
            for (int i = 0; i < 12; i++) {
                String[] lines = SHAPES[i].split("/");
                int n = 0;
                for (int y = 0; y < lines.length; y++)
                    for (int x = 0; x < lines[y].length(); x++)
                        if (lines[y].charAt(x) == 'X') shape[i][n++] = new int[]{x, y};
            }
        }
        private void normalize(int[][] s) {
            int mx = 9, my = 9;
            for (int[] c : s) { mx = Math.min(mx, c[0]); my = Math.min(my, c[1]); }
            for (int[] c : s) { c[0] -= mx; c[1] -= my; }
        }
        private static int size(int[][] s, int axis) {
            int m = 0;
            for (int[] c : s) m = Math.max(m, c[axis] + 1);
            return m;
        }
        void turn(boolean flip) {
            if (selected < 0 || place[selected] != null) return;
            for (int[] c : shape[selected]) {
                if (flip) c[0] = -c[0];
                else { int x = c[0]; c[0] = -c[1]; c[1] = x; }
            }
            normalize(shape[selected]);
        }
        private int on(int x, int y) {                       // quina peça hi ha en aquesta casella
            for (int i = 0; i < 12; i++)
                if (place[i] != null)
                    for (int[] c : shape[i]) if (place[i][0] + c[0] == x && place[i][1] + c[1] == y) return i;
            return -1;
        }
        private boolean fits(int i, int x, int y) {
            for (int[] c : shape[i]) {
                int a = x + c[0], b = y + c[1];
                if (a < 0 || b < 0 || a >= 10 || b >= 6 || on(a, b) >= 0) return false;
            }
            return true;
        }
        @Override boolean drags() { return true; }
        @Override void touch(int action, float x, float y) {
            fx = x; fy = y;
            if (action == 0) {
                held = -1; moved = false; downx = x; downy = y;
                if (over) return;
                int cx = (int) Math.floor(x), cy = (int) Math.floor(y);
                if (cy < 6 && on(cx, cy) >= 0) {
                    held = on(cx, cy);
                    before = place[held];
                    offx = x - before[0]; offy = y - before[1];
                } else if (y >= 6.5f) {
                    int i = (int) ((y - 6.5f) / 2.5f) * 4 + (int) (x / 2.5f);
                    if (i >= 0 && i < 12 && place[i] == null) {
                        held = i; before = null;
                        offx = size(shape[i], 0) / 2f; offy = size(shape[i], 1) + .8f;     // per damunt del dit
                    }
                }
            } else if (held < 0) return;
            else if (action == 2) {
                if (!moved && Math.hypot(x - downx, y - downy) > .35f) { moved = true; place[held] = null; selected = held; }
            } else {
                if (action == 1 && moved) {
                    int a = Math.round(x - offx), b = Math.round(y - offy);
                    if (fits(held, a, b)) place[held] = new int[]{a, b};
                } else if (action == 1) {
                    if (before != null) { place[held] = null; selected = held; }          // torna a la safata
                    else if (selected == held) turn(false);
                    else selected = held;
                } else if (moved) place[held] = before;
                held = -1;
                score = 0;
                for (int[] q : place) if (q != null) score++;
                over = won = score == 12;
            }
        }
        /** Una peça: vetes de fusta i la vora gruixuda per fora. */
        private void piece(Canvas g, Paint p, int i, float x, float y, float s, boolean dark) {
            int ink = dark ? Color.WHITE : Color.BLACK;
            float edge = Math.max(3, s * .08f);
            for (int[] c : shape[i]) {
                float a = x + c[0] * s, b = y + c[1] * s;
                box(g, p, a, b, s, s, dark ? Color.BLACK : Color.WHITE);
                for (int k = 1; k < 4; k++) {
                    float o = k * s / 4 + ((i + k) % 3 - 1) * s * .04f;
                    if (i % 2 == 0) box(g, p, a, b + o, s, 1.5f, ink); else box(g, p, a + o, b, 1.5f, s, ink);
                }
            }
            for (int[] c : shape[i]) {
                float a = x + c[0] * s, b = y + c[1] * s;
                boolean l = false, r = false, u = false, d = false;
                for (int[] o : shape[i]) {
                    l |= o[0] == c[0] - 1 && o[1] == c[1]; r |= o[0] == c[0] + 1 && o[1] == c[1];
                    u |= o[1] == c[1] - 1 && o[0] == c[0]; d |= o[1] == c[1] + 1 && o[0] == c[0];
                }
                if (!l) box(g, p, a, b, edge, s, Color.BLACK);
                if (!r) box(g, p, a + s - edge, b, edge, s, Color.BLACK);
                if (!u) box(g, p, a, b, s, edge, Color.BLACK);
                if (!d) box(g, p, a, b + s - edge, s, edge, Color.BLACK);
            }
        }
        @Override void draw(Canvas g, Paint p, float s) {
            box(g, p, 0, 6 * s, 10 * s, 8 * s, Color.WHITE);
            box(g, p, -4, 6 * s, 10 * s + 8, 4, Color.BLACK);
            for (int x = 1; x < 10; x++) for (int y = 1; y < 6; y++) box(g, p, x * s - 2, y * s - 2, 4, 4, Color.BLACK);
            for (int i = 0; i < 12; i++) {
                if (place[i] != null) piece(g, p, i, place[i][0] * s, place[i][1] * s, s, false);
                else if (!(i == held && moved)) {
                    float m = s * .44f, cx = (i % 4 * 2.5f + 1.25f) * s, cy = (6.5f + i / 4 * 2.5f + 1.25f) * s;
                    piece(g, p, i, cx - size(shape[i], 0) * m / 2, cy - size(shape[i], 1) * m / 2, m, i == selected);
                }
            }
            if (held >= 0 && moved) piece(g, p, held, (fx - offx) * s, (fy - offy) * s, s, false);
        }
        @Override String status() { return over ? res.getString(R.string.all_fit) : res.getString(R.string.pieces, score, 12); }
        @Override String help() { return res.getString(R.string.help_wood); }
    }

    static final class Snake extends Game {
        private final ArrayDeque<Integer> body = new ArrayDeque<>();
        private int dx = 1, dy, nx = 1, ny, food;
        private boolean moving;
        Snake() {
            super(15, 19);
            for (int i = 3; i >= 0; i--) body.addLast(9 * cols + 3 + i);
            feed();
        }
        private void feed() {
            do food = random.nextInt(cols * rows); while (body.contains(food));
        }
        @Override void swipe(int x, int y) {
            if (x != -dx || y != -dy) { nx = x; ny = y; moving = true; }
        }
        @Override int delay() { return Math.max(90, 190 - score * 3); }
        @Override boolean step() {
            if (!moving || over) return false;
            dx = nx; dy = ny;
            int head = body.peekFirst(), c = head % cols + dx, r = head / cols + dy;
            if (c < 0 || r < 0 || c >= cols || r >= rows) { over = true; return true; }
            int next = r * cols + c;
            if (next != food) body.removeLast();
            if (body.contains(next)) { over = true; return true; }
            body.addFirst(next);
            if (next == food) { score++; feed(); }
            return true;
        }
        @Override void draw(Canvas g, Paint p, float s) {
            for (int i : body) box(g, p, i % cols * s + 1, i / cols * s + 1, s - 2, s - 2, Color.BLACK);
            float x = food % cols * s, y = food / cols * s;
            box(g, p, x + s * .2f, y + s * .2f, s * .6f, s * .6f, Color.BLACK);
            box(g, p, x + s * .38f, y + s * .38f, s * .24f, s * .24f, Color.WHITE);
        }
        @Override String status() { return res.getString(R.string.score, score); }
        @Override String help() { return res.getString(R.string.help_snake); }
    }

    static final class Mines extends Game {
        private static final int N = 15;
        private final boolean[] mine, open, flag;
        private boolean laid;
        private int flags, opened;
        Mines() {
            super(9, 12);
            mine = new boolean[108]; open = new boolean[108]; flag = new boolean[108];
        }
        private List<Integer> around(int i) {
            List<Integer> l = new ArrayList<>();
            for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
                int c = i % cols + x, r = i / cols + y;
                if ((x != 0 || y != 0) && c >= 0 && r >= 0 && c < cols && r < rows) l.add(r * cols + c);
            }
            return l;
        }
        private int near(int i) {
            int n = 0;
            for (int j : around(i)) if (mine[j]) n++;
            return n;
        }
        @Override void tap(int c, int r) {
            int first = r * cols + c;
            if (over || flag[first]) return;
            if (!laid) {                      // la primera casella i les veïnes sempre netes
                List<Integer> free = new ArrayList<>();
                for (int i = 0; i < mine.length; i++) if (i != first && !around(first).contains(i)) free.add(i);
                Collections.shuffle(free, random);
                for (int i = 0; i < N; i++) mine[free.get(i)] = true;
                laid = true;
            }
            ArrayDeque<Integer> todo = new ArrayDeque<>();
            todo.add(first);
            while (!todo.isEmpty()) {
                int i = todo.pop();
                if (open[i] || flag[i]) continue;
                open[i] = true;
                if (mine[i]) { over = true; return; }
                opened++;
                if (near(i) == 0) todo.addAll(around(i));
            }
            if (opened == mine.length - N) { over = won = true; }
        }
        @Override void hold(int c, int r) {
            int i = r * cols + c;
            if (over || open[i]) return;
            flag[i] = !flag[i];
            flags += flag[i] ? 1 : -1;
        }
        @Override void draw(Canvas g, Paint p, float s) {
            for (int i = 0; i < mine.length; i++) {
                float x = i % cols * s, y = i / cols * s;
                boolean shown = open[i] || over && mine[i];
                box(g, p, x, y, s, s, Color.BLACK);
                box(g, p, x + 1, y + 1, s - 2, s - 2, Color.WHITE);
                if (!shown) {
                    for (float a = 4; a < s - 3; a += 6) for (float b = 4; b < s - 3; b += 6) box(g, p, x + a, y + b, 3, 3, Color.BLACK);
                    if (flag[i]) { box(g, p, x + s * .22f, y + s * .22f, s * .56f, s * .56f, Color.WHITE); letter(g, p, "▶", x + s / 2, y + s / 2, s * .55f, Color.BLACK); }
                } else if (mine[i]) letter(g, p, "●", x + s / 2, y + s / 2, s * .75f, Color.BLACK);
                else if (near(i) > 0) letter(g, p, "" + near(i), x + s / 2, y + s / 2, s * .65f, Color.BLACK);
            }
        }
        @Override String status() { return won ? res.getString(R.string.won) : res.getString(R.string.mines_left, N - flags); }
        @Override String help() { return res.getString(R.string.help_mines); }
    }

    static final class Sudoku extends Game {
        private final int[] grid = new int[81];
        private final boolean[] given = new boolean[81];
        private int selected = -1;

        Sudoku() {
            super(9, 11);                       // el tauler, una fila d'aire i la fila dels números
            solve(grid, 1, true);
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i <= 40; i++) order.add(i);
            Collections.shuffle(order, random);
            int clues = 81;
            for (int i : order) {               // es treuen per parelles mentre la solució continuï sent única
                if (clues <= 34) break;
                int j = 80 - i, a = grid[i], b = grid[j];
                grid[i] = grid[j] = 0;
                if (solve(grid.clone(), 2, false) != 1) { grid[i] = a; grid[j] = b; } else clues -= i == j ? 1 : 2;
            }
            for (int i = 0; i < 81; i++) given[i] = grid[i] != 0;
        }

        private static boolean fits(int[] g, int i, int v) {
            int r = i / 9, c = i % 9;
            for (int k = 0; k < 9; k++) {
                int a = r * 9 + k, b = k * 9 + c, d = (r / 3 * 3 + k / 3) * 9 + c / 3 * 3 + k % 3;
                if (a != i && g[a] == v || b != i && g[b] == v || d != i && g[d] == v) return false;
            }
            return true;
        }

        /** Compta solucions fins a «most»; amb «keep» deixa la primera escrita a la graella. */
        private int solve(int[] g, int most, boolean keep) {
            int best = -1, count = 10;
            for (int i = 0; i < 81 && count > 1; i++) {
                if (g[i] != 0) continue;
                int n = 0;
                for (int v = 1; v <= 9; v++) if (fits(g, i, v)) n++;
                if (n < count) { count = n; best = i; }
            }
            if (best < 0) return 1;
            List<Integer> values = new ArrayList<>(Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9));
            if (keep) Collections.shuffle(values, random);
            int found = 0;
            for (int v : values) {
                if (!fits(g, best, v)) continue;
                g[best] = v;
                found += solve(g, most - found, keep);
                if (keep && found > 0) return found;
                g[best] = 0;
                if (found >= most) break;
            }
            return found;
        }

        private int empty() { int n = 0; for (int v : grid) if (v == 0) n++; return n; }

        @Override void tap(int c, int r) {
            if (over) return;
            if (r < 9) { selected = r * 9 + c; return; }
            if (r != 10 || selected < 0 || given[selected]) return;
            grid[selected] = grid[selected] == c + 1 ? 0 : c + 1;
            if (empty() > 0) return;
            for (int i = 0; i < 81; i++) if (!fits(grid, i, grid[i])) return;
            over = won = true;
            selected = -1;
        }

        @Override void draw(Canvas g, Paint p, float s) {
            for (int i = 0; i < 81; i++) {
                float x = i % 9 * s, y = i / 9 * s;
                box(g, p, x, y, s, s, Color.BLACK);
                box(g, p, x + 1, y + 1, s - 1, s - 1, i == selected ? Color.BLACK : given[i] ? 0xffd4d4d4 : Color.WHITE);
                if (grid[i] == 0) continue;
                int ink = i == selected ? Color.WHITE : Color.BLACK;
                if (!fits(grid, i, grid[i])) {               // repetit: emmarcat
                    float m = s * .1f, w = s * .08f;
                    box(g, p, x + m, y + m, s - 2 * m, w, ink); box(g, p, x + m, y + s - m - w, s - 2 * m, w, ink);
                    box(g, p, x + m, y + m, w, s - 2 * m, ink); box(g, p, x + s - m - w, y + m, w, s - 2 * m, ink);
                }
                letter(g, p, "" + grid[i], x + s / 2, y + s / 2, s * .65f, ink);
            }
            for (int k = 0; k <= 9; k += 3) { box(g, p, k * s - 2, 0, 4, 9 * s, Color.BLACK); box(g, p, 0, k * s - 2, 9 * s, 4, Color.BLACK); }
            box(g, p, -2, 9 * s + 2, 9 * s + 4, 2 * s + 2, Color.WHITE);        // el marc només envolta el tauler
            for (int c = 0; c < 9; c++) {
                box(g, p, c * s + 2, 10 * s, s - 4, s - 2, Color.BLACK);
                box(g, p, c * s + 4, 10 * s + 2, s - 8, s - 6, Color.WHITE);
                letter(g, p, "" + (c + 1), c * s + s / 2, 10 * s + s / 2, s * .65f, Color.BLACK);
            }
        }
        @Override String status() { return won ? res.getString(R.string.won) : res.getString(R.string.su_left, empty()); }
        @Override String help() { return res.getString(R.string.help_sudoku); }
    }
}
