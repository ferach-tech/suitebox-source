package org.retrosuite;

import android.graphics.*;
import java.util.*;

/** Escacs contra el telèfon (nivell senzill: mira tres jugades). Codi propi. Tu portes les blanques; la coronació és sempre dama. */
final class Chess extends Game {
    private static final int PAWN = 1, KNIGHT = 2, BISHOP = 3, ROOK = 4, QUEEN = 5, KING = 6;
    private static final int CASTLE = 64, PASSANT = 65;
    private static final int[] WORTH = {0, 100, 320, 330, 500, 900, 20000};
    private static final int[][] JUMPS = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
    private static final int[][] LINES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private int[] board = new int[66];          // 64 caselles (blanques positives), drets d'enroc i casella al pas
    private int picked = -1, last = -1;
    private boolean mine = true;
    private String end = "";

    Chess() {
        super(8, 8);
        int[] back = {ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK};
        for (int c = 0; c < 8; c++) { board[c] = -back[c]; board[8 + c] = -PAWN; board[48 + c] = PAWN; board[56 + c] = back[c]; }
        board[CASTLE] = 15;
        board[PASSANT] = -1;
    }

    private static boolean inside(int r, int c) { return r >= 0 && r < 8 && c >= 0 && c < 8; }

    private static boolean attacked(int[] b, int square, int by) {
        int r = square / 8, c = square % 8, pr = r + by;           // els peons blancs ataquen cap amunt
        for (int dc = -1; dc <= 1; dc += 2) if (inside(pr, c + dc) && b[pr * 8 + c + dc] == by * PAWN) return true;
        for (int[] j : JUMPS) if (inside(r + j[0], c + j[1]) && b[(r + j[0]) * 8 + c + j[1]] == by * KNIGHT) return true;
        for (int d = 0; d < 8; d++) for (int n = 1; n < 8; n++) {
            int y = r + LINES[d][0] * n, x = c + LINES[d][1] * n;
            if (!inside(y, x)) break;
            int v = b[y * 8 + x] * by;
            if (b[y * 8 + x] == 0) continue;
            if (v == QUEEN || v == (d < 4 ? ROOK : BISHOP) || n == 1 && v == KING) return true;
            break;
        }
        return false;
    }

    private static boolean check(int[] b, int side) {
        for (int i = 0; i < 64; i++) if (b[i] == side * KING) return attacked(b, i, -side);
        return true;
    }

    private static int[] play(int[] b, int from, int to) {
        int[] n = b.clone();
        int piece = n[from], kind = Math.abs(piece), side = Integer.signum(piece);
        if (kind == PAWN && to == n[PASSANT]) n[to + 8 * side] = 0;
        n[PASSANT] = kind == PAWN && Math.abs(to - from) == 16 ? (from + to) / 2 : -1;
        if (kind == KING && Math.abs(to - from) == 2) {
            int rook = to > from ? from + 3 : from - 4;
            n[(from + to) / 2] = n[rook];
            n[rook] = 0;
        }
        n[to] = kind == PAWN && (to < 8 || to >= 56) ? side * QUEEN : piece;
        n[from] = 0;
        for (int s : new int[]{from, to}) n[CASTLE] &= s == 60 ? ~3 : s == 63 ? ~1 : s == 56 ? ~2 : s == 4 ? ~12 : s == 7 ? ~4 : s == 0 ? ~8 : ~0;
        return n;
    }

    /** Les jugades legals d'un bàndol, codificades com origen * 64 + destí. */
    private static List<Integer> moves(int[] b, int side) {
        List<Integer> out = new ArrayList<>();
        for (int from = 0; from < 64; from++) {
            if (b[from] * side <= 0) continue;
            int kind = b[from] * side, r = from / 8, c = from % 8;
            if (kind == PAWN) {
                int y = r - side;
                if (!inside(y, c)) continue;
                if (b[y * 8 + c] == 0) {
                    out.add(from * 64 + y * 8 + c);
                    if (r == (side > 0 ? 6 : 1) && b[(y - side) * 8 + c] == 0) out.add(from * 64 + (y - side) * 8 + c);
                }
                for (int x = c - 1; x <= c + 1; x += 2)
                    if (inside(y, x) && (b[y * 8 + x] * side < 0 || y * 8 + x == b[PASSANT])) out.add(from * 64 + y * 8 + x);
            } else if (kind == KNIGHT) {
                for (int[] j : JUMPS) if (inside(r + j[0], c + j[1]) && b[(r + j[0]) * 8 + c + j[1]] * side <= 0) out.add(from * 64 + (r + j[0]) * 8 + c + j[1]);
            } else {
                for (int d = kind == BISHOP ? 4 : 0; d < (kind == ROOK ? 4 : 8); d++) for (int n = 1; n < (kind == KING ? 2 : 8); n++) {
                    int y = r + LINES[d][0] * n, x = c + LINES[d][1] * n;
                    if (!inside(y, x) || b[y * 8 + x] * side > 0) break;
                    out.add(from * 64 + y * 8 + x);
                    if (b[y * 8 + x] != 0) break;
                }
                int home = side > 0 ? 60 : 4, rights = side > 0 ? b[CASTLE] : b[CASTLE] >> 2;
                if (kind == KING && from == home && !attacked(b, home, -side)) {
                    if ((rights & 1) != 0 && b[home + 3] == side * ROOK && b[home + 1] == 0 && b[home + 2] == 0 && !attacked(b, home + 1, -side)) out.add(from * 64 + home + 2);
                    if ((rights & 2) != 0 && b[home - 4] == side * ROOK && b[home - 1] == 0 && b[home - 2] == 0 && b[home - 3] == 0 && !attacked(b, home - 1, -side)) out.add(from * 64 + home - 2);
                }
            }
        }
        out.removeIf(m -> check(play(b, m / 64, m % 64), side));
        return out;
    }

    private static int value(int[] b, int side) {
        int total = 0;
        for (int i = 0; i < 64; i++) {
            if (b[i] == 0) continue;
            int kind = Math.abs(b[i]), centre = 6 - (Math.abs(2 * (i / 8) - 7) + Math.abs(2 * (i % 8) - 7)) / 2;
            total += Integer.signum(b[i]) * (WORTH[kind] + (kind == KING ? 0 : centre * 4));
        }
        return total * side;
    }

    private static int search(int[] b, int side, int depth, int alpha, int beta) {
        if (depth == 0) return value(b, side);
        List<Integer> all = moves(b, side);
        if (all.isEmpty()) return check(b, side) ? -100000 - depth : 0;
        all.sort((x, y) -> WORTH[Math.abs(b[y % 64])] - WORTH[Math.abs(b[x % 64])]);       // primer les captures
        for (int m : all) {
            int v = -search(play(b, m / 64, m % 64), -side, depth - 1, -beta, -alpha);
            if (v >= beta) return v;
            alpha = Math.max(alpha, v);
        }
        return alpha;
    }

    private void judge(int side) {
        if (!moves(board, side).isEmpty()) return;
        over = true;
        if (!check(board, side)) { end = Game.res.getString(R.string.draw); won = true; }
        else if (side < 0) { end = Game.res.getString(R.string.checkmate_win); won = true; score = 1; }
        else end = Game.res.getString(R.string.checkmate);
    }

    @Override void tap(int c, int r) {
        if (!mine || over) return;
        int at = r * 8 + c;
        if (board[at] > 0) { picked = at; return; }
        if (picked < 0 || !moves(board, 1).contains(picked * 64 + at)) return;
        board = play(board, picked, at);
        picked = -1;
        last = at;
        mine = false;
        judge(-1);
    }

    @Override int delay() { return 350; }

    private volatile Integer answer;             // la jugada triada, quan el fil que pensa ha acabat
    private boolean thinking;

    /** El telèfon pensa en un altre fil: la pantalla no es queda aturada. */
    @Override boolean step() {
        if (mine || over) return false;
        if (!thinking) {
            thinking = true;
            int[] now = board.clone();
            new Thread(() -> answer = choose(now)).start();
        }
        Integer best = answer;
        if (best == null) return false;
        answer = null;
        thinking = false;
        if (best >= 0) { board = play(board, best / 64, best % 64); last = best % 64; }
        mine = true;
        judge(1);
        return true;
    }

    private int choose(int[] position) {
        List<Integer> all = moves(position, -1);
        Collections.shuffle(all, random);
        int best = -1, top = -1000000;
        for (int m : all) {
            int v = -search(play(position, m / 64, m % 64), 1, 2, -1000000, -top);
            if (v > top) { top = v; best = m; }
        }
        return best;
    }

    @Override void draw(Canvas g, Paint p, float s) {
        List<Integer> can = picked < 0 ? Collections.emptyList() : moves(board, 1);
        for (int i = 0; i < 64; i++) {
            float x = i % 8 * s, y = i / 8 * s;
            box(g, p, x, y, s, s, i == picked || i == last ? 0xff777777 : (i / 8 + i % 8) % 2 == 0 ? Color.WHITE : 0xffbbbbbb);
            if (board[i] != 0) {
                String piece = "♟♞♝♜♛♚".substring(Math.abs(board[i]) - 1, Math.abs(board[i])) + "\uFE0E";
                if (board[i] > 0) {                           // blanques: la silueta blanca amb vora negra
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(s * .09f);
                    letter(g, p, piece, x + s / 2, y + s / 2, s * .82f, Color.BLACK);
                    p.setStyle(Paint.Style.FILL);
                }
                letter(g, p, piece, x + s / 2, y + s / 2, s * .82f, board[i] > 0 ? Color.WHITE : Color.BLACK);
            }
            if (can.contains(picked * 64 + i)) { p.setColor(Color.BLACK); g.drawCircle(x + s / 2, y + s / 2, s * .12f, p); }
        }
    }

    @Override String status() { return over ? end : !mine ? "…" : check(board, 1) ? Game.res.getString(R.string.check) : Game.res.getString(R.string.your_turn); }
    @Override String help() { return Game.res.getString(R.string.help_chess); }
}
