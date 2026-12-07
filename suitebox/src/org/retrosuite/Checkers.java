package org.retrosuite;

import android.graphics.*;
import java.util.*;

/** Dames 8×8 contra el telèfon, codi propi: capturar és obligatori, les peces avancen en diagonal i la dama es mou una casella en totes les diagonals. */
final class Checkers extends Game {
    private int[] board = new int[64];          // teves 1 (dama 2), del telèfon -1 (-2)
    private int picked = -1, last = -1;
    private boolean mine = true;
    private String end = "";

    Checkers() {
        super(8, 8);
        for (int i = 0; i < 64; i++) if ((i / 8 + i % 8) % 2 == 1) board[i] = i < 24 ? -1 : i >= 40 ? 1 : 0;
    }

    /** Les captures senceres (amb tots els salts) que surten d'una casella; cada jugada és el camí. */
    private static void jumps(int[] b, int[] path, List<int[]> out) {
        int from = path[path.length - 1], piece = b[from], side = Integer.signum(piece);
        boolean more = false;
        for (int dr = -1; dr <= 1; dr += 2) for (int dc = -1; dc <= 1; dc += 2) {
            if (Math.abs(piece) == 1 && dr != -side) continue;
            int r = from / 8 + 2 * dr, c = from % 8 + 2 * dc;
            if (r < 0 || r > 7 || c < 0 || c > 7) continue;
            int to = r * 8 + c, mid = (from + to) / 2;
            if (b[to] != 0 || b[mid] * side >= 0) continue;
            more = true;
            int[] next = b.clone();
            next[to] = piece; next[from] = 0; next[mid] = 0;
            int[] longer = Arrays.copyOf(path, path.length + 1);
            longer[path.length] = to;
            if (Math.abs(piece) == 1 && (r == 0 || r == 7)) out.add(longer);       // en coronar s'acaba la jugada
            else jumps(next, longer, out);
        }
        if (!more && path.length > 1) out.add(path);
    }

    private static List<int[]> moves(int[] b, int side) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < 64; i++) if (b[i] * side > 0) jumps(b, new int[]{i}, out);
        if (!out.isEmpty()) return out;
        for (int i = 0; i < 64; i++) {
            if (b[i] * side <= 0) continue;
            for (int dr = -1; dr <= 1; dr += 2) for (int dc = -1; dc <= 1; dc += 2) {
                int r = i / 8 + dr, c = i % 8 + dc;
                if ((Math.abs(b[i]) == 2 || dr == -side) && r >= 0 && r < 8 && c >= 0 && c < 8 && b[r * 8 + c] == 0) out.add(new int[]{i, r * 8 + c});
            }
        }
        return out;
    }

    private static int[] play(int[] b, int[] path) {
        int[] n = b.clone();
        for (int k = 1; k < path.length; k++) {
            int from = path[k - 1], to = path[k];
            n[to] = n[from]; n[from] = 0;
            if (Math.abs(to / 8 - from / 8) == 2) n[(from + to) / 2] = 0;
        }
        int end = path[path.length - 1];
        if (end < 8 && n[end] == 1) n[end] = 2;
        if (end >= 56 && n[end] == -1) n[end] = -2;
        return n;
    }

    private static int search(int[] b, int side, int depth, int alpha, int beta) {
        List<int[]> all = moves(b, side);
        if (all.isEmpty()) return -10000 - depth;
        if (depth <= 0) {
            int total = 0;
            for (int i = 0; i < 64; i++) if (b[i] != 0) total += b[i] > 0 ? (b[i] == 2 ? 170 : 100 + (7 - i / 8) * 3) : -(b[i] == -2 ? 170 : 100 + i / 8 * 3);
            return total * side;
        }
        for (int[] m : all) {
            int v = -search(play(b, m), -side, depth - 1, -beta, -alpha);
            if (v >= beta) return v;
            alpha = Math.max(alpha, v);
        }
        return alpha;
    }

    private void judge(int side) {
        if (!moves(board, side).isEmpty()) return;
        over = true;
        won = side < 0;
        end = won ? Game.res.getString(R.string.you_win) : Game.res.getString(R.string.phone_wins);
        if (won) score = 1;
    }

    @Override void tap(int c, int r) {
        if (!mine || over) return;
        int at = r * 8 + c;
        if (board[at] > 0) { picked = at; return; }
        for (int[] m : moves(board, 1)) {
            if (m[0] != picked || m[m.length - 1] != at) continue;
            board = play(board, m);
            picked = -1;
            last = at;
            mine = false;
            judge(-1);
            return;
        }
    }

    @Override int delay() { return 400; }

    private volatile int[] answer;               // la jugada triada, quan el fil que pensa ha acabat
    private boolean thinking;

    /** El telèfon pensa en un altre fil: la pantalla no es queda aturada. */
    @Override boolean step() {
        if (mine || over) return false;
        if (!thinking) {
            thinking = true;
            int[] now = board.clone();
            new Thread(() -> answer = choose(now)).start();
        }
        int[] best = answer;
        if (best == null) return false;
        answer = null;
        thinking = false;
        board = play(board, best);
        last = best[best.length - 1];
        mine = true;
        judge(1);
        return true;
    }

    private int[] choose(int[] position) {
        List<int[]> all = moves(position, -1);
        Collections.shuffle(all, random);
        int[] best = all.get(0);
        int top = -1000000;
        for (int[] m : all) {
            int v = -search(play(position, m), 1, 5, -1000000, -top);
            if (v > top) { top = v; best = m; }
        }
        return best;
    }

    @Override void draw(Canvas g, Paint p, float s) {
        Set<Integer> can = new HashSet<>();
        for (int[] m : moves(board, 1)) if (m[0] == picked) can.add(m[m.length - 1]);
        for (int i = 0; i < 64; i++) {
            float x = i % 8 * s, y = i / 8 * s, cx = x + s / 2, cy = y + s / 2;
            box(g, p, x, y, s, s, i == picked || i == last ? 0xff777777 : (i / 8 + i % 8) % 2 == 0 ? Color.WHITE : 0xffbbbbbb);
            if (board[i] != 0) {
                p.setColor(Color.BLACK);
                g.drawCircle(cx, cy, s * .4f, p);
                if (board[i] > 0) { p.setColor(Color.WHITE); g.drawCircle(cx, cy, s * .33f, p); }
                if (Math.abs(board[i]) == 2) { p.setColor(board[i] > 0 ? Color.BLACK : Color.WHITE); g.drawCircle(cx, cy, s * .15f, p); }
            }
            if (can.contains(i)) { p.setColor(Color.BLACK); g.drawCircle(cx, cy, s * .12f, p); }
        }
    }

    @Override String status() { return over ? end : mine ? Game.res.getString(R.string.your_turn) : "…"; }
    @Override String help() { return Game.res.getString(R.string.help_checkers); }
}
