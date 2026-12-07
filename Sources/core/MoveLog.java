package flasks.core;

import java.util.Vector;

/** Журнал переливов: один заряд отмены = одна запись. */
public class MoveLog {
    private static final int MAX_MOVES = 1024;
    private final Vector moves = new Vector();

    public void push(int src, int dst, int amount) {
        int[] m = new int[3];
        m[0] = src;
        m[1] = dst;
        m[2] = amount;
        if (moves.size() >= MAX_MOVES) moves.removeElementAt(0);
        moves.addElement(m);
    }

    /** Возвращает {src, dst, amount} или null, если журнал пуст. */
    public int[] pop() {
        int n = moves.size();
        if (n == 0) return null;
        int[] m = (int[]) moves.elementAt(n - 1);
        moves.removeElementAt(n - 1);
        return m;
    }

    public int size() {
        return moves.size();
    }

    public void clear() {
        moves.removeAllElements();
    }

    public int[][] snapshot() {
        int[][] out = new int[moves.size()][3];
        for (int i = 0; i < moves.size(); i++) {
            int[] move = (int[]) moves.elementAt(i);
            System.arraycopy(move, 0, out[i], 0, 3);
        }
        return out;
    }

    public void restore(int[][] data) {
        clear();
        if (data == null) return;
        for (int i = 0; i < data.length; i++) push(data[i][0], data[i][1], data[i][2]);
    }
}
