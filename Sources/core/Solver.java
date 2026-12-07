package flasks.core;

/** Компактный weighted A* только для генерации уровней. */
public final class Solver {
    public static final int MAX_NODES_LEVEL = 1200;
    private static final int WEIGHT = 2;
    private static final int HASH_SCALE = 1 << 14;
    private static final int MT = Board.MAX_TUBES;

    private Solver() {}

    public static int solve(Board start, int maxNodes) {
        if (start == null || maxNodes < 2) return -1;
        if (maxNodes > MAX_NODES_LEVEL) maxNodes = MAX_NODES_LEVEL;
        int k = start.regularCount();
        if (k < 2) return -1;

        int[] nodes = new int[maxNodes * MT];
        int[] parent = new int[maxNodes];
        int[] first = new int[maxNodes];
        int[] last = new int[maxNodes];
        int[] gScore = new int[maxNodes];
        int[] heapNode = new int[maxNodes * 3];
        int[] heapF = new int[maxNodes * 3];
        int[] heapG = new int[maxNodes * 3];
        int capacity = 16;
        while (capacity < maxNodes * 2 && capacity < HASH_SCALE) capacity <<= 1;
        int[] visited = new int[capacity * MT];
        int[] visitedMark = new int[capacity];
        int generation = 0;

        int[] tmpKey = new int[MT];
        int[] childCodes = new int[MT];
        int[][] work = new int[MT][Board.CAP];
        Board current = new Board();
        Board child = new Board();
        int[] seen = new int[256];

        int nodeCount = 1;
        int heapCount = 0;
        encode(start, k, nodes, 0);
        parent[0] = -1;
        first[0] = -1;
        last[0] = -1;
        gScore[0] = 0;
        generation++;
        canonical(nodes, 0, k, tmpKey);
        if (!visitedInsert(visited, visitedMark, generation, tmpKey, k)) return -1;
        heapPush(heapNode, heapF, heapG, heapCount, 0, WEIGHT * heuristic(nodes, 0, k, seen), 0);
        heapCount++;

        int expanded = 0;
        while (heapCount > 0 && expanded < maxNodes && nodeCount < maxNodes) {
            heapCount--;
            int nodeIndex = heapNode[0];
            int nodeG = heapG[0];
            heapPop(heapNode, heapF, heapG, heapCount);
            expanded++;
            decode(nodes, nodeIndex * MT, k, work);
            current.init(k, work);
            if (current.isWon()) return first[nodeIndex];

            for (int src = 0; src < k; src++) {
                if (current.count(src) == 0 || current.complete(src)) continue;
                int top = current.topColor(src);
                boolean whole = true;
                for (int i = 0; i < current.count(src); i++) {
                    if (current.colorAt(src, i) != top) { whole = false; break; }
                }
                for (int dst = 0; dst < k; dst++) {
                    if (!current.canPour(src, dst)) continue;
                    if (whole && current.count(dst) == 0) continue;
                    if (last[nodeIndex] == ((src << 4) | dst)) continue;
                    if (nodeCount >= maxNodes || heapCount >= heapNode.length) break;
                    decode(nodes, nodeIndex * MT, k, work);
                    child.init(k, work);
                    child.pour(src, dst);
                    encode(child, k, childCodes, 0);
                    canonical(childCodes, 0, k, tmpKey);
                    if (!visitedInsert(visited, visitedMark, generation, tmpKey, k)) continue;
                    int idx = nodeCount++;
                    for (int i = 0; i < MT; i++) nodes[idx * MT + i] = childCodes[i];
                    parent[idx] = nodeIndex;
                    first[idx] = parent[nodeIndex] < 0 ? ((src << 4) | dst) : first[nodeIndex];
                    last[idx] = (src << 4) | dst;
                    gScore[idx] = nodeG + 1;
                    int h = heuristic(childCodes, 0, k, seen);
                    heapPush(heapNode, heapF, heapG, heapCount, idx,
                             gScore[idx] + WEIGHT * h, gScore[idx]);
                    heapCount++;
                }
            }
        }
        return -1;
    }

    private static void encode(Board board, int k, int[] out, int offset) {
        for (int i = 0; i < MT; i++) out[offset + i] = 0;
        for (int t = 0; t < k; t++) {
            int code = board.count(t) << 16;
            for (int i = 0; i < board.count(t); i++) {
                code |= (board.colorAt(t, i) & 0xF) << (4 * i);
            }
            out[offset + t] = code;
        }
    }

    private static void decode(int[] codes, int offset, int k, int[][] out) {
        for (int t = 0; t < MT; t++) {
            for (int i = 0; i < Board.CAP; i++) out[t][i] = 0;
        }
        for (int t = 0; t < k; t++) {
            int code = codes[offset + t];
            int count = (code >>> 16) & 0xF;
            for (int i = 0; i < count; i++) {
                out[t][i] = (code >>> (4 * i)) & 0xF;
            }
        }
    }

    private static void canonical(int[] codes, int offset, int k, int[] out) {
        for (int i = 0; i < k; i++) out[i] = codes[offset + i];
        for (int i = 1; i < k; i++) {
            int value = out[i];
            int j = i - 1;
            while (j >= 0 && out[j] > value) { out[j + 1] = out[j]; j--; }
            out[j + 1] = value;
        }
    }

    private static int hashKey(int[] key, int k) {
        int h = 0x811C9DC5;
        for (int i = 0; i < k; i++) {
            h ^= key[i];
            h *= 16777619;
        }
        return h & 0x7FFFFFFF;
    }

    private static boolean visitedInsert(int[] table, int[] marks, int generation,
                                         int[] key, int k) {
        int index = hashKey(key, k) & (marks.length - 1);
        for (;;) {
            int base = index * MT;
            if (marks[index] != generation) {
                marks[index] = generation;
                for (int i = 0; i < k; i++) table[base + i] = key[i];
                return true;
            }
            boolean equal = true;
            for (int i = 0; i < k; i++) {
                if (table[base + i] != key[i]) { equal = false; break; }
            }
            if (equal) return false;
            index = (index + 1) & (marks.length - 1);
        }
    }

    private static int heuristic(int[] codes, int offset, int k, int[] seen) {
        for (int i = 0; i < 256; i++) seen[i] = 0;
        int score = 0;
        int[] inTube = new int[Board.CAP];
        for (int t = 0; t < k; t++) {
            int code = codes[offset + t];
            int count = (code >>> 16) & 0xF;
            int distinct = 0;
            for (int i = 0; i < count; i++) {
                int c = (code >>> (4 * i)) & 0xF;
                if (i > 0 && c != ((code >>> (4 * (i - 1))) & 0xF)) score++;
                boolean known = false;
                for (int j = 0; j < distinct; j++) if (inTube[j] == c) { known = true; break; }
                if (!known) {
                    inTube[distinct++] = c;
                    seen[c]++;
                }
            }
        }
        for (int c = 1; c < 256; c++) if (seen[c] > 1) score += seen[c] - 1;
        return score;
    }

    private static boolean less(int fa, int ga, int fb, int gb) {
        return fa != fb ? fa < fb : ga < gb;
    }

    private static void heapPush(int[] nodes, int[] fs, int[] gs, int count,
                                 int node, int f, int g) {
        int i = count;
        while (i > 0) {
            int p = (i - 1) >> 1;
            if (!less(f, g, fs[p], gs[p])) break;
            nodes[i] = nodes[p];
            fs[i] = fs[p];
            gs[i] = gs[p];
            i = p;
        }
        nodes[i] = node;
        fs[i] = f;
        gs[i] = g;
    }

    private static void heapPop(int[] nodes, int[] fs, int[] gs, int count) {
        if (count <= 0) return;
        int lastNode = nodes[count];
        int lastF = fs[count];
        int lastG = gs[count];
        int i = 0;
        for (;;) {
            int left = i * 2 + 1;
            if (left >= count) break;
            int right = left + 1;
            int child = right < count && less(fs[right], gs[right], fs[left], gs[left]) ? right : left;
            if (!less(fs[child], gs[child], lastF, lastG)) break;
            nodes[i] = nodes[child];
            fs[i] = fs[child];
            gs[i] = gs[child];
            i = child;
        }
        nodes[i] = lastNode;
        fs[i] = lastF;
        gs[i] = lastG;
    }
}
