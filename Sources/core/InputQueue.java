package flasks.core;

/** Кольцевая FIFO-очередь игрового ввода без аллокаций. 0 = пусто. */
public class InputQueue {
    public static final int MAX = 16;

    private final int[] q = new int[MAX];
    private int head;
    private int size;

    public synchronized void push(int code) {
        if (code == 0 || size >= MAX) return;
        q[(head + size) % MAX] = code;
        size++;
    }

    public synchronized int pop() {
        if (size == 0) return 0;
        int v = q[head];
        head = (head + 1) % MAX;
        size--;
        return v;
    }

    public synchronized int peek() {
        return size == 0 ? 0 : q[head];
    }

    public synchronized int size() {
        return size;
    }

    public synchronized void clear() {
        head = 0;
        size = 0;
    }
}
