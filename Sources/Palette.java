package flasks;

/** Индекс цвета в данных → RGB (task.md, раздел 10). */
public class Palette {
    public static final int[] RGB = {
        0x000000, 0xE53935, 0xFB8C00, 0xFDD835, 0x43A047,
        0x26C6DA, 0x3D5AFE, 0xAB47BC, 0xCFD8DC
    };

    private Palette() {
    }

    public static int get(int index) {
        if (index < 0 || index >= RGB.length) return RGB[8];
        return RGB[index];
    }
}
