package net.minecraft.client.platform;

import org.lwjgl.glfw.GLFW;

/**
 * The keyboard, with LWJGL 2's key codes and polled event queue, fed by GLFW during
 * Display.update(). The codes stay the DirectInput numbers LWJGL 2 used, so the key bindings
 * saved in options.txt keep working.
 */
public final class Keyboard
{
    /** LWJGL 2 key codes are below 256. */
    private static final int KEY_COUNT = 256;

    /** The code of "no key": unmapped keys, and characters that came without a key. */
    private static final int KEY_NONE = 0;

    /** Enough for a burst of typing between two ticks; LWJGL 2 also dropped what did not fit. */
    private static final int QUEUE_CAPACITY = 64;

    /** GLFW key token -> LWJGL 2 code; 0 for keys LWJGL 2 did not have. */
    private static final int[] LWJGL_KEYS = new int[GLFW.GLFW_KEY_LAST + 1];

    /** LWJGL 2 code -> LWJGL 2 name, e.g. 30 -> "A"; shown on the Controls screen. */
    private static final String[] KEY_NAMES = new String[KEY_COUNT];

    private static final boolean[] keysDown = new boolean[KEY_COUNT];
    private static final int[] queuedKeys = new int[QUEUE_CAPACITY];
    private static final char[] queuedCharacters = new char[QUEUE_CAPACITY];
    private static final boolean[] queuedStates = new boolean[QUEUE_CAPACITY];
    private static final boolean[] queuedRepeats = new boolean[QUEUE_CAPACITY];
    private static int queueHead;
    private static int queueSize;
    private static int eventKey;
    private static char eventCharacter;
    private static boolean eventState;
    private static boolean eventRepeat;
    private static boolean repeatEnabled;
    private static boolean awaitingCharacter;
    private static boolean skippingCharacter;

    static
    {
        mapRow("1234567890", 2);
        mapRow("QWERTYUIOP", 16);
        mapRow("ASDFGHJKL", 30);
        mapRow("ZXCVBNM", 44);
        KEY_NAMES[KEY_NONE] = "NONE";
        map(GLFW.GLFW_KEY_ESCAPE, 1, "ESCAPE");
        map(GLFW.GLFW_KEY_MINUS, 12, "MINUS");
        map(GLFW.GLFW_KEY_EQUAL, 13, "EQUALS");
        map(GLFW.GLFW_KEY_BACKSPACE, 14, "BACK");
        map(GLFW.GLFW_KEY_TAB, 15, "TAB");
        map(GLFW.GLFW_KEY_LEFT_BRACKET, 26, "LBRACKET");
        map(GLFW.GLFW_KEY_RIGHT_BRACKET, 27, "RBRACKET");
        map(GLFW.GLFW_KEY_ENTER, 28, "RETURN");
        map(GLFW.GLFW_KEY_LEFT_CONTROL, 29, "LCONTROL");
        map(GLFW.GLFW_KEY_SEMICOLON, 39, "SEMICOLON");
        map(GLFW.GLFW_KEY_APOSTROPHE, 40, "APOSTROPHE");
        map(GLFW.GLFW_KEY_GRAVE_ACCENT, 41, "GRAVE");
        map(GLFW.GLFW_KEY_LEFT_SHIFT, 42, "LSHIFT");
        map(GLFW.GLFW_KEY_BACKSLASH, 43, "BACKSLASH");
        map(GLFW.GLFW_KEY_COMMA, 51, "COMMA");
        map(GLFW.GLFW_KEY_PERIOD, 52, "PERIOD");
        map(GLFW.GLFW_KEY_SLASH, 53, "SLASH");
        map(GLFW.GLFW_KEY_RIGHT_SHIFT, 54, "RSHIFT");
        map(GLFW.GLFW_KEY_KP_MULTIPLY, 55, "MULTIPLY");
        map(GLFW.GLFW_KEY_LEFT_ALT, 56, "LMENU");
        map(GLFW.GLFW_KEY_SPACE, 57, "SPACE");
        map(GLFW.GLFW_KEY_CAPS_LOCK, 58, "CAPITAL");
        map(GLFW.GLFW_KEY_NUM_LOCK, 69, "NUMLOCK");
        map(GLFW.GLFW_KEY_SCROLL_LOCK, 70, "SCROLL");
        map(GLFW.GLFW_KEY_KP_7, 71, "NUMPAD7");
        map(GLFW.GLFW_KEY_KP_8, 72, "NUMPAD8");
        map(GLFW.GLFW_KEY_KP_9, 73, "NUMPAD9");
        map(GLFW.GLFW_KEY_KP_SUBTRACT, 74, "SUBTRACT");
        map(GLFW.GLFW_KEY_KP_4, 75, "NUMPAD4");
        map(GLFW.GLFW_KEY_KP_5, 76, "NUMPAD5");
        map(GLFW.GLFW_KEY_KP_6, 77, "NUMPAD6");
        map(GLFW.GLFW_KEY_KP_ADD, 78, "ADD");
        map(GLFW.GLFW_KEY_KP_1, 79, "NUMPAD1");
        map(GLFW.GLFW_KEY_KP_2, 80, "NUMPAD2");
        map(GLFW.GLFW_KEY_KP_3, 81, "NUMPAD3");
        map(GLFW.GLFW_KEY_KP_0, 82, "NUMPAD0");
        map(GLFW.GLFW_KEY_KP_DECIMAL, 83, "DECIMAL");
        map(GLFW.GLFW_KEY_KP_EQUAL, 141, "NUMPADEQUALS");
        map(GLFW.GLFW_KEY_KP_ENTER, 156, "NUMPADENTER");
        map(GLFW.GLFW_KEY_RIGHT_CONTROL, 157, "RCONTROL");
        map(GLFW.GLFW_KEY_KP_DIVIDE, 181, "DIVIDE");
        map(GLFW.GLFW_KEY_PRINT_SCREEN, 183, "SYSRQ");
        map(GLFW.GLFW_KEY_RIGHT_ALT, 184, "RMENU");
        map(GLFW.GLFW_KEY_PAUSE, 197, "PAUSE");
        map(GLFW.GLFW_KEY_HOME, 199, "HOME");
        map(GLFW.GLFW_KEY_UP, 200, "UP");
        map(GLFW.GLFW_KEY_PAGE_UP, 201, "PRIOR");
        map(GLFW.GLFW_KEY_LEFT, 203, "LEFT");
        map(GLFW.GLFW_KEY_RIGHT, 205, "RIGHT");
        map(GLFW.GLFW_KEY_END, 207, "END");
        map(GLFW.GLFW_KEY_DOWN, 208, "DOWN");
        map(GLFW.GLFW_KEY_PAGE_DOWN, 209, "NEXT");
        map(GLFW.GLFW_KEY_INSERT, 210, "INSERT");
        map(GLFW.GLFW_KEY_DELETE, 211, "DELETE");
        map(GLFW.GLFW_KEY_LEFT_SUPER, 219, "LMETA");
        map(GLFW.GLFW_KEY_RIGHT_SUPER, 220, "RMETA");
        map(GLFW.GLFW_KEY_MENU, 221, "APPS");

        for (int index = 0; index < 10; index++)
        {
            map(GLFW.GLFW_KEY_F1 + index, 59 + index, "F" + (index + 1));
        }

        map(GLFW.GLFW_KEY_F11, 87, "F11");
        map(GLFW.GLFW_KEY_F12, 88, "F12");

        for (int index = 0; index < 6; index++)
        {
            map(GLFW.GLFW_KEY_F13 + index, 100 + index, "F" + (index + 13));
        }

        map(GLFW.GLFW_KEY_F19, 113, "F19");
    }

    private Keyboard()
    {
    }

    /**
     * Whether the keyboard is ready: it is, once the window exists.
     *
     * Returns:
     *     boolean: true after Display.create().
     */
    public static boolean isCreated()
    {
        return Display.isCreated();
    }

    /**
     * Move to the next key event, whose key, character and state the getEvent methods then give.
     *
     * Returns:
     *     boolean: false when no event is left.
     */
    public static boolean next()
    {
        if (queueSize == 0)
        {
            return false;
        }

        eventKey = queuedKeys[queueHead];
        eventCharacter = queuedCharacters[queueHead];
        eventState = queuedStates[queueHead];
        eventRepeat = queuedRepeats[queueHead];
        queueHead = (queueHead + 1) % QUEUE_CAPACITY;
        queueSize--;
        return true;
    }

    /**
     * The key of the current event.
     *
     * Returns:
     *     int: An LWJGL 2 key code, e.g. 30 for A; 0 for a character typed without a key, e.g.
     *     from an input method.
     */
    public static int getEventKey()
    {
        return eventKey;
    }

    /**
     * The character the current event typed.
     *
     * Returns:
     *     char: e.g. 'a' or 'A'; 0 for a release, or a key that types nothing.
     */
    public static char getEventCharacter()
    {
        return eventCharacter;
    }

    /**
     * Whether the current event is a press.
     *
     * Returns:
     *     boolean: true for a press or a repeat, false for a release.
     */
    public static boolean getEventKeyState()
    {
        return eventState;
    }

    /**
     * Whether the current event comes from holding a key down.
     *
     * Returns:
     *     boolean: true for a repeat.
     */
    public static boolean isRepeatEvent()
    {
        return eventRepeat;
    }

    /**
     * Whether a key is held down now.
     *
     * Parameters:
     *     Mandatory:
     *         - key (int): An LWJGL 2 key code, e.g. 42 for left shift.
     * Returns:
     *     boolean: true while it is held; false for a code no key has.
     */
    public static boolean isKeyDown(int key)
    {
        return key > KEY_NONE && key < KEY_COUNT && keysDown[key];
    }

    /**
     * Turn repeat events, from holding a key down, on or off. Text fields turn them on so a held
     * key keeps typing.
     *
     * Parameters:
     *     Mandatory:
     *         - enable (boolean): true to queue repeats.
     */
    public static void enableRepeatEvents(boolean enable)
    {
        repeatEnabled = enable;
    }

    /**
     * Whether key repeat events are currently enabled.
     *
     * Returns:
     *     boolean: true when held keys queue repeat events.
     */
    public static boolean areRepeatEventsEnabled()
    {
        return repeatEnabled;
    }

    /**
     * The LWJGL 2 name of a key code.
     *
     * Parameters:
     *     Mandatory:
     *         - key (int): An LWJGL 2 key code, e.g. 57.
     * Returns:
     *     String: e.g. "SPACE"; null for a code no key has.
     */
    public static String getKeyName(int key)
    {
        return key >= 0 && key < KEY_COUNT ? KEY_NAMES[key] : null;
    }

    /**
     * Queue a key event from GLFW. The character it types arrives right after, in onChar().
     *
     * Parameters:
     *     Mandatory:
     *         - glfwKey (int): The GLFW key token; GLFW_KEY_UNKNOWN for keys it cannot name.
     *         - action (int): GLFW_PRESS, GLFW_REPEAT or GLFW_RELEASE.
     */
    static void onKey(int glfwKey, int action)
    {
        boolean isRepeat = action == GLFW.GLFW_REPEAT;
        int key = glfwKey < 0 ? KEY_NONE : LWJGL_KEYS[glfwKey];
        awaitingCharacter = false;
        skippingCharacter = isRepeat && !repeatEnabled;

        if (skippingCharacter || key == KEY_NONE)
        {
            return;
        }

        boolean isPressed = action != GLFW.GLFW_RELEASE;
        keysDown[key] = isPressed;
        // Releases are queued too: the game lets go of a key binding (W, Space, Shift) only on one.
        boolean isQueued = push(key, '\0', isPressed, isRepeat);
        awaitingCharacter = isPressed && isQueued;
    }

    /**
     * Give a typed character to the key event it came from or, without one, queue it on its own
     * with key 0. A character outside the Basic Multilingual Plane becomes two UTF-16 units.
     *
     * Parameters:
     *     Mandatory:
     *         - codepoint (int): The Unicode code point, e.g. 0x61 for 'a'.
     */
    static void onChar(int codepoint)
    {
        if (skippingCharacter)
        {
            skippingCharacter = false;
            return;
        }

        boolean isBmp = Character.isBmpCodePoint(codepoint);
        char firstUnit = isBmp ? (char) codepoint : Character.highSurrogate(codepoint);

        if (awaitingCharacter && queueSize > 0)
        {
            queuedCharacters[(queueHead + queueSize - 1) % QUEUE_CAPACITY] = firstUnit;
        }
        else
        {
            push(KEY_NONE, firstUnit, true, false);
        }

        awaitingCharacter = false;

        if (!isBmp)
        {
            push(KEY_NONE, Character.lowSurrogate(codepoint), true, false);
        }
    }

    /**
     * Add an event to the end of the queue, unless it is full.
     *
     * Parameters:
     *     Mandatory:
     *         - key (int): The LWJGL 2 key code.
     *         - character (char): The typed character, or 0.
     *         - state (boolean): true for a press.
     *         - isRepeat (boolean): true for a repeat.
     * Returns:
     *     boolean: false when the queue was full and the event was dropped.
     */
    private static boolean push(int key, char character, boolean state, boolean isRepeat)
    {
        if (queueSize == QUEUE_CAPACITY)
        {
            return false;
        }

        int slot = (queueHead + queueSize) % QUEUE_CAPACITY;
        queuedKeys[slot] = key;
        queuedCharacters[slot] = character;
        queuedStates[slot] = state;
        queuedRepeats[slot] = isRepeat;
        queueSize++;
        return true;
    }

    /**
     * Map one GLFW key to its LWJGL 2 code and name.
     *
     * Parameters:
     *     Mandatory:
     *         - glfwKey (int): The GLFW key token.
     *         - key (int): The LWJGL 2 code.
     *         - name (String): The LWJGL 2 name.
     */
    private static void map(int glfwKey, int key, String name)
    {
        LWJGL_KEYS[glfwKey] = key;
        KEY_NAMES[key] = name;
    }

    /**
     * Map a row of keys whose LWJGL 2 codes run in order, e.g. Q to P are 16 to 25. GLFW's tokens
     * for digits and letters are their ASCII codes.
     *
     * Parameters:
     *     Mandatory:
     *         - keys (String): The row, e.g. "QWERTYUIOP".
     *         - firstKey (int): The LWJGL 2 code of its first key.
     */
    private static void mapRow(String keys, int firstKey)
    {
        for (int index = 0; index < keys.length(); index++)
        {
            map(keys.charAt(index), firstKey + index, String.valueOf(keys.charAt(index)));
        }
    }
}
