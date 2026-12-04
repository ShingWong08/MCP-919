package net.minecraft.client.platform;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

/**
 * The mouse, with LWJGL 2's coordinates and polled event queue, fed by GLFW during
 * Display.update(). Positions are framebuffer pixels counted from the bottom-left corner, and
 * deltas grow to the right and up, as in LWJGL 2.
 */
public final class Mouse
{
    /** GLFW reports buttons 0 to 7: left, right, middle and five extra. */
    private static final int BUTTON_COUNT = GLFW.GLFW_MOUSE_BUTTON_LAST + 1;

    /** The button of a move or wheel event. */
    private static final int NO_BUTTON = -1;

    /** One wheel notch, in the units LWJGL 2 reported on Windows; the game only looks at the sign. */
    private static final int WHEEL_NOTCH = 120;

    /** Moves merge into one event, so this only has to hold clicks and wheel turns between two ticks. */
    private static final int QUEUE_CAPACITY = 64;

    private static final boolean[] buttonsDown = new boolean[BUTTON_COUNT];
    private static final int[] queuedButtons = new int[QUEUE_CAPACITY];
    private static final boolean[] queuedStates = new boolean[QUEUE_CAPACITY];
    private static final int[] queuedWheels = new int[QUEUE_CAPACITY];
    private static final int[] queuedX = new int[QUEUE_CAPACITY];
    private static final int[] queuedY = new int[QUEUE_CAPACITY];
    private static int queueHead;
    private static int queueSize;
    private static int eventButton;
    private static boolean eventState;
    private static int eventWheel;
    private static int eventX;
    private static int eventY;
    private static double cursorX;
    private static double cursorY;
    private static double movedX;
    private static double movedY;
    private static int wheelTotal;
    private static boolean grabbed;

    private Mouse()
    {
    }

    /**
     * Whether the mouse is ready: it is, once the window exists.
     *
     * Returns:
     *     boolean: true after Display.create().
     */
    public static boolean isCreated()
    {
        return Display.isCreated();
    }

    /**
     * Move to the next mouse event, whose button, state, wheel and position the getEvent methods
     * then give.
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

        eventButton = queuedButtons[queueHead];
        eventState = queuedStates[queueHead];
        eventWheel = queuedWheels[queueHead];
        eventX = queuedX[queueHead];
        eventY = queuedY[queueHead];
        queueHead = (queueHead + 1) % QUEUE_CAPACITY;
        queueSize--;
        return true;
    }

    /**
     * The button of the current event.
     *
     * Returns:
     *     int: 0 left, 1 right, 2 middle, up to 7; -1 for a move or a wheel turn.
     */
    public static int getEventButton()
    {
        return eventButton;
    }

    /**
     * Whether the current event is a button press.
     *
     * Returns:
     *     boolean: true for a press; false for a release, a move or a wheel turn.
     */
    public static boolean getEventButtonState()
    {
        return eventState;
    }

    /**
     * The wheel turn of the current event.
     *
     * Returns:
     *     int: 120 per notch away from the player, negative towards; 0 for other events.
     */
    public static int getEventDWheel()
    {
        return eventWheel;
    }

    /**
     * Where the cursor was at the current event.
     *
     * Returns:
     *     int: Framebuffer pixels from the left edge.
     */
    public static int getEventX()
    {
        return eventX;
    }

    /**
     * Where the cursor was at the current event.
     *
     * Returns:
     *     int: Framebuffer pixels from the bottom edge.
     */
    public static int getEventY()
    {
        return eventY;
    }

    /**
     * Where the cursor is now, kept inside the window.
     *
     * Returns:
     *     int: Framebuffer pixels from the left edge.
     */
    public static int getX()
    {
        return Math.clamp((long) (cursorX * Display.getScaleX()), 0, Math.max(0, Display.getWidth() - 1));
    }

    /**
     * Where the cursor is now, kept inside the window.
     *
     * Returns:
     *     int: Framebuffer pixels from the bottom edge.
     */
    public static int getY()
    {
        int lastRow = Math.max(0, Display.getHeight() - 1);
        return lastRow - Math.clamp((long) (cursorY * Display.getScaleY()), 0, lastRow);
    }

    /**
     * How far the mouse moved right since the last call. A part pixel carries over to the next
     * call, so slow movements are not lost.
     *
     * Returns:
     *     int: Pixels; negative for a move left.
     */
    public static int getDX()
    {
        int wholePixels = (int) movedX;
        movedX -= wholePixels;
        return wholePixels;
    }

    /**
     * How far the mouse moved up since the last call. A part pixel carries over to the next call.
     *
     * Returns:
     *     int: Pixels; negative for a move down.
     */
    public static int getDY()
    {
        int wholePixels = (int) movedY;
        movedY -= wholePixels;
        return wholePixels;
    }

    /**
     * How far the wheel turned since the last call.
     *
     * Returns:
     *     int: 120 per notch away from the player, negative towards.
     */
    public static int getDWheel()
    {
        int turned = wheelTotal;
        wheelTotal = 0;
        return turned;
    }

    /**
     * Whether a button is held down now.
     *
     * Parameters:
     *     Mandatory:
     *         - button (int): 0 left, 1 right, 2 middle, up to 7.
     * Returns:
     *     boolean: true while it is held; false for a button the mouse does not have.
     */
    public static boolean isButtonDown(int button)
    {
        return button >= 0 && button < BUTTON_COUNT && buttonsDown[button];
    }

    /**
     * Hide the cursor and lock it to the window, so the mouse turns the camera, or give it back.
     * Raw mouse motion, where the system has it, skips the pointer acceleration. As in LWJGL 2,
     * a change clears the movement, the wheel and the queued events.
     *
     * Parameters:
     *     Mandatory:
     *         - grab (boolean): true to lock the cursor, false to release it.
     */
    public static void setGrabbed(boolean grab)
    {
        if (grab == grabbed)
        {
            return;
        }

        long window = Display.getWindow();
        grabbed = grab;

        if (grab && GLFW.glfwRawMouseMotionSupported())
        {
            GLFW.glfwSetInputMode(window, GLFW.GLFW_RAW_MOUSE_MOTION, GLFW.GLFW_TRUE);
        }

        GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, grab ? GLFW.GLFW_CURSOR_DISABLED : GLFW.GLFW_CURSOR_NORMAL);
        readCursor();
        movedX = 0;
        movedY = 0;
        wheelTotal = 0;
        queueSize = 0;
    }

    /**
     * Move the cursor.
     *
     * Parameters:
     *     Mandatory:
     *         - x (int): Framebuffer pixels from the left edge.
     *         - y (int): Framebuffer pixels from the bottom edge.
     */
    public static void setCursorPosition(int x, int y)
    {
        cursorX = x / Display.getScaleX();
        cursorY = (Display.getHeight() - 1 - y) / Display.getScaleY();
        GLFW.glfwSetCursorPos(Display.getWindow(), cursorX, cursorY);
    }

    /**
     * Read where GLFW has the cursor, without counting it as movement.
     */
    static void readCursor()
    {
        try (MemoryStack stack = MemoryStack.stackPush())
        {
            var xBuffer = stack.mallocDouble(1);
            var yBuffer = stack.mallocDouble(1);
            GLFW.glfwGetCursorPos(Display.getWindow(), xBuffer, yBuffer);
            cursorX = xBuffer.get(0);
            cursorY = yBuffer.get(0);
        }
    }

    /**
     * Record a cursor move from GLFW. A move right after another one updates that event instead
     * of queueing a new one.
     *
     * Parameters:
     *     Mandatory:
     *         - x (double): Window units from the left edge.
     *         - y (double): Window units from the top edge.
     */
    static void onMove(double x, double y)
    {
        movedX += (x - cursorX) * Display.getScaleX();
        movedY += (cursorY - y) * Display.getScaleY();
        cursorX = x;
        cursorY = y;
        int lastSlot = (queueHead + queueSize - 1) % QUEUE_CAPACITY;

        if (queueSize > 0 && queuedButtons[lastSlot] == NO_BUTTON && queuedWheels[lastSlot] == 0)
        {
            queuedX[lastSlot] = getX();
            queuedY[lastSlot] = getY();
        }
        else
        {
            push(NO_BUTTON, false, 0);
        }
    }

    /**
     * Record a button press or release from GLFW.
     *
     * Parameters:
     *     Mandatory:
     *         - button (int): 0 left, 1 right, 2 middle, up to 7.
     *         - action (int): GLFW_PRESS or GLFW_RELEASE.
     */
    static void onButton(int button, int action)
    {
        boolean isPressed = action == GLFW.GLFW_PRESS;
        buttonsDown[button] = isPressed;
        push(button, isPressed, 0);
    }

    /**
     * Record a wheel turn from GLFW. A touchpad sends parts of a notch; those too small to count
     * are left out.
     *
     * Parameters:
     *     Mandatory:
     *         - notches (double): Positive away from the player, e.g. 1.0 for one notch.
     */
    static void onScroll(double notches)
    {
        int turned = (int) Math.round(notches * WHEEL_NOTCH);

        if (turned == 0)
        {
            return;
        }

        wheelTotal += turned;
        push(NO_BUTTON, false, turned);
    }

    /**
     * Add an event, at the cursor's current position, to the end of the queue unless it is full.
     *
     * Parameters:
     *     Mandatory:
     *         - button (int): The button, or -1.
     *         - state (boolean): true for a press.
     *         - wheel (int): The wheel turn, or 0.
     */
    private static void push(int button, boolean state, int wheel)
    {
        if (queueSize == QUEUE_CAPACITY)
        {
            return;
        }

        int slot = (queueHead + queueSize) % QUEUE_CAPACITY;
        queuedButtons[slot] = button;
        queuedStates[slot] = state;
        queuedWheels[slot] = wheel;
        queuedX[slot] = getX();
        queuedY[slot] = getY();
        queueSize++;
    }
}
