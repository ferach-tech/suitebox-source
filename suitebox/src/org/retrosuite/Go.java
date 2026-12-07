package org.retrosuite;

import android.graphics.*;
import java.util.*;

/** Go 9×9 contra el telèfon (nivell de principiant), codi propi. Tu portes les negres; el telèfon rep 7 punts de compensació. */
final class Go extends Game {
    private static final int N = 9;
    private int[] board = new int[N * N];        // 1 negres (tu), -1 blanques
    private int ko = -1, last = -1, passes;
    private boolean mine = true;
    private String end = "";

    Go() { super(N, N); }

    private static int[] near(int i) {
        int[] out = new int[4];
        int n = 0;
        if (i >= N) out[n++] = i - N;
        if (i < N * N - N) out[n++] = i + N;
        if (i % N > 0) out[n++] = i - 1;
        if (i % N < N - 1) out[n++] = i + 1;
        return Arrays.copyOf(out, n);
    }

    /** El grup d'una pedra; torna quantes llibertats té. */
    private static int group(int[] b, int start, List<Integer> stones) {
        Set<Integer> free = new HashSet<>();
        stones.add(start);
        for (int k = 0; k < stones.size(); k++)
            for (int j : near(stones.get(k))) {
                if (b[j] == 0) free.add(j);
                else if (b[j] == b[start] && !stones.contains(j)) stones.add(j);
            }
        return free.size();
    }

    /** El tauler després de jugar, o null si no es pot (ocupada, ko o suïcidi). taken rep les pedres capturades. */
    private int[] play(int at, int side, List<Integer> taken) {
        if (board[at] != 0 || at == ko) return null;
        int[] b = board.clone();
        b[at] = side;
        for (int j : near(at)) {
            if (b[j] != -side) continue;
            List<Integer> stones = new ArrayList<>();
            if (group(b, j, stones) == 0) for (int s : stones) { b[s] = 0; taken.add(s); }
        }
        return group(b, at, new ArrayList<>()) == 0 ? null : b;
    }

    private void put(int at, int[] b, List<Integer> taken) {
        List<Integer> stones = new ArrayList<>();
        ko = taken.size() == 1 && group(b, at, stones) == 1 && stones.size() == 1 ? taken.get(0) : -1;
        board = b;
        last = at;
        passes = 0;
    }

    @Override void tap(int c, int r) {
        if (!mine || over) return;
        List<Integer> taken = new ArrayList<>();
        int[] b = play(r * N + c, 1, taken);
        if (b == null) return;
        put(r * N + c, b, taken);
        mine = false;
    }

    void pass() {
        if (!mine || over) return;
        ko = -1;
        if (++passes >= 2) finish(); else mine = false;
    }

    /** Puntuació d'àrea: pedres més el buit envoltat per un sol color. */
    private int margin() {
        int total = 0;
        boolean[] seen = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            total += board[i];
            if (board[i] != 0 || seen[i]) continue;
            List<Integer> area = new ArrayList<>();
            area.add(i);
            seen[i] = true;
            boolean black = false, white = false;
            for (int k = 0; k < area.size(); k++) for (int j : near(area.get(k))) {
                if (board[j] > 0) black = true;
                else if (board[j] < 0) white = true;
                else if (!seen[j]) { seen[j] = true; area.add(j); }
            }
            if (black != white) total += black ? area.size() : -area.size();
        }
        return total - 7;
    }

    private void finish() {
        over = true;
        int m = margin();
        won = m > 0;
        end = m == 0 ? Game.res.getString(R.string.draw) : m > 0 ? Game.res.getString(R.string.you_win_by, m) : Game.res.getString(R.string.phone_wins_by, -m);
        if (m > 0) score = m;
    }

    @Override int delay() { return 400; }

    @Override boolean step() {
        if (mine || over) return false;
        int best = -1;
        float top = 0;
        int[] after = null;
        List<Integer> eaten = null;
        boolean done = passes > 0 && margin() < 0;             // has passat i va guanyant: acaba
        for (int i = 0; i < N * N && !done; i++) {
            List<Integer> taken = new ArrayList<>();
            int[] b = play(i, -1, taken);
            if (b == null) continue;
            boolean eye = true;
            for (int j : near(i)) eye &= board[j] == -1;
            if (eye) continue;
            List<Integer> own = new ArrayList<>();
            int free = group(b, i, own);
            float v = 5 + random.nextFloat() * 2 + taken.size() * 12 + Math.min(free, 4);
            if (free == 1 && taken.isEmpty()) v -= 14 + own.size() * 3;
            for (int j : near(i)) {
                if (board[j] == 0) continue;
                List<Integer> stones = new ArrayList<>();
                int before = group(board, j, stones);
                if (board[j] == -1 && before == 1 && free > 1) v += 10 + stones.size() * 3;      // salva un grup
                if (board[j] == 1) v += before == 2 ? 6 : 2;                                     // atari o contacte
            }
            int edge = Math.min(Math.min(i / N, N - 1 - i / N), Math.min(i % N, N - 1 - i % N));
            v += edge == 0 ? -4 : edge >= 2 ? 3 : 1;
            if (v > top) { top = v; best = i; after = b; eaten = taken; }
        }
        if (best >= 0) put(best, after, eaten);
        else { ko = -1; if (++passes >= 2) finish(); }
        mine = true;
        return true;
    }

    @Override void draw(Canvas g, Paint p, float s) {
        float h = s / 2;
        for (int i = 0; i < N; i++) {
            box(g, p, h, i * s + h - 1, (N - 1) * s, 2, Color.BLACK);
            box(g, p, i * s + h - 1, h, 2, (N - 1) * s, Color.BLACK);
        }
        p.setColor(Color.BLACK);
        for (int i : new int[]{20, 24, 40, 56, 60}) g.drawCircle(i % N * s + h, i / N * s + h, s * .09f, p);
        for (int i = 0; i < N * N; i++) {
            if (board[i] == 0) continue;
            float x = i % N * s + h, y = i / N * s + h;
            p.setColor(Color.BLACK);
            g.drawCircle(x, y, s * .45f, p);
            if (board[i] < 0) { p.setColor(Color.WHITE); g.drawCircle(x, y, s * .38f, p); }
            if (i == last) { p.setColor(board[i] < 0 ? Color.BLACK : Color.WHITE); g.drawCircle(x, y, s * .1f, p); }
        }
    }

    @Override String status() { return over ? end : !mine ? "…" : passes > 0 ? Game.res.getString(R.string.phone_passes) : Game.res.getString(R.string.your_turn); }
    @Override String help() { return Game.res.getString(R.string.help_go); }
}
