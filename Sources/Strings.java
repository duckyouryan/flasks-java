package flasks;

/** Все строки интерфейса: RU и EN. */
public class Strings {
    public static final int TITLE = 0;
    public static final int PLAY = 1;
    public static final int SETTINGS = 2;
    public static final int HELP = 3;
    public static final int EXIT = 4;
    public static final int BACK = 5;
    public static final int OK = 6;
    public static final int SELECT = 7;
    public static final int CANCEL = 8;
    public static final int MENU = 9;
    public static final int UNDO = 10;
    public static final int NEXT = 11;
    public static final int LIST = 12;
    public static final int CLOSE = 13;
    public static final int RESTART = 14;
    public static final int LEVEL = 15;
    public static final int LEVELS = 16;
    public static final int LOCKED = 17;
    public static final int DONE = 18;
    public static final int SOUND = 19;
    public static final int LANGUAGE = 20;
    public static final int RESET = 21;
    public static final int ON = 22;
    public static final int OFF = 23;
    public static final int YES = 24;
    public static final int NO = 25;
    public static final int HELP_TITLE = 26;
    public static final int WIN = 27;
    public static final int UNDO_TITLE = 28;
    public static final int UNDO_TEXT = 29;
    public static final int RESERVE_TITLE = 30;
    public static final int RESERVE_TEXT = 31;
    public static final int DEAD_TITLE = 32;
    public static final int DEAD_TEXT = 33;
    public static final int LEFT_SEC = 34;
    public static final int RESET_TITLE = 35;
    public static final int RESET_TEXT = 36;
    public static final int PAUSE = 37;
    public static final int CONTINUE = 38;
    public static final int PAUSE_HELP = 39;
    public static final int PAUSE_LIST = 40;
    public static final int PAUSE_EXIT = 41;
    public static final int ERROR_LEVELS = 42;
    public static final int HINT = 43;
    public static final int CHARGES = 44;
    public static final int SPEED = 45;
    public static final int LEVEL_SHORT = 46;
    public static final int DIFFICULTY = 47;
    public static final int RU = 48;
    public static final int EN = 49;
    public static final int OUT_OF = 50;
    public static final int DEAD_TEXT_FULL = 51;
    public static final int TUTORIAL = 52;
    public static final int LOADING = 53;
    public static final int COUNT = 54;

    private static final String[][] DATA = {
        {
            "Flasks", "Играть", "Настройки", "Помощь", "Выход",
            "Назад", "OK", "Играть", "Отмена", "Меню",
            "Отмена", "Дальше", "Главное меню", "Закрыть", "Рестарт",
            "Уровень", "Уровни", "Закрыт", "Пройден", "Звук",
            "Язык", "Сбросить прогресс", "Вкл", "Выкл", "Да",
            "Нет", "Помощь", "Уровень пройден!", "Отмена хода",
            "Зарядов нет. Ожидание...", "Сектор резерва", "Добавление секции...",
            "Тупик", "Ходов не осталось. Отмените ход (*), добавьте секцию резерва (#) или начните заново.",
            "Осталось:", "Сбросить прогресс?", "Весь прогресс будет удалён.",
            "Пауза", "Продолжить", "Помощь", "Главное меню", "Выйти из игры",
            "Ошибка levels.bin", "Подсказка", "Отмен:", "Скорость", "Ур.",
            "Сложность", "RU", "EN", "из",
            "Ходов не осталось. Отмените ход (*) или начните заново.",
            "Обучение", "Загрузка..."
        },
        {
            "Flasks", "Play", "Settings", "Help", "Exit",
            "Back", "OK", "Play", "Cancel", "Menu",
            "Undo", "Next", "Main menu", "Close", "Restart",
            "Level", "Levels", "Locked", "Done", "Sound",
            "Language", "Reset progress", "On", "Off", "Yes",
            "No", "Help", "Level complete!", "Undo move",
            "No charges left. Waiting...", "Reserve sector", "Adding a sector...",
            "No moves", "No moves left. Undo (*), add a reserve sector (#) or restart.",
            "Left:", "Reset progress?", "All progress will be lost.",
            "Pause", "Continue", "Help", "Main menu", "Quit game",
            "levels.bin error", "Hint", "Undo:", "Speed", "Lv",
            "Difficulty", "RU", "EN", "of",
            "No moves left. Undo (*) or restart.",
            "Tutorial", "Loading..."
        }
    };

    private static final String[][] HELP_LINES = {
        {
            "Цель: собрать 4 сегмента одного цвета в каждой колбе.",
            "Перелив: верхний блок в колбу с таким же верхом или в пустую.",
            "Клавиши 1-9: выбрать колбу и перелить.",
            "Повторное нажатие той же клавиши снимает выбор.",
            "* или левая софт: отмена хода (1 заряд = 1 шаг).",
            "#: сектор резервной колбы (по таймеру).",

            "Правая софт: меню паузы.",
            "D-pad и OK в игре не используются."
        },
        {
            "Goal: make each tube hold 4 segments of one color.",
            "Pour: move the top block onto the same color or into an empty tube.",
            "Keys 1-9: select a tube and pour.",
            "Pressing the same key again clears the selection.",
            "* or left soft: undo (1 charge = 1 step).",
            "#: add a reserve sector (after a timer).",

            "Right soft: pause menu.",
            "D-pad and OK are not used in the game."
        }
    };

    private static final String[] SPEEDS = { "×0.25", "×0.5", "×1", "×2", "×4" };

    private Strings() {
    }

    public static String speed(int value) {
        if (value < 0 || value >= SPEEDS.length) return SPEEDS[2];
        return SPEEDS[value];
    }

    public static String get(int key, int lang) {
        int l = lang == 1 ? 1 : 0;
        if (key < 0 || key >= COUNT || key >= DATA[l].length) return "";
        return DATA[l][key];
    }

    public static String[] help(int lang) {
        return HELP_LINES[lang == 1 ? 1 : 0];
    }
}
