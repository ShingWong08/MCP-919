package net.minecraft.client.platform;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.time.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.Callbacks;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * The game window, on GLFW: one window with an OpenGL compatibility context, created once on the
 * render thread. Its callbacks feed Keyboard and Mouse, which the game polls once per tick.
 */
public final class Display
{
    private static final Logger LOGGER = LogManager.getLogger();

    /**
     * Sleeping is coarse; the last stretch before a frame is due is spent yielding instead, so a
     * frame limit of 60 really gives 60 frames.
     */
    private static final long SPIN_NANOS = 2_000_000L;

    private static long window;
    private static boolean focused;
    private static boolean resized;
    private static int framebufferWidth;
    private static int framebufferHeight;
    private static int windowWidth;
    private static int windowHeight;
    private static int windowedX;
    private static int windowedY;
    private static int windowedWidth;
    private static int windowedHeight;
    private static long nextFrameNanos;

    private Display()
    {
    }

    /**
     * Create the window and its OpenGL context, make the context current on this thread and show the
     * window, centred on the primary monitor.
     *
     * Parameters:
     *     Mandatory:
     *         - width (int): Window width in pixels, e.g. 854.
     *         - height (int): Window height in pixels, e.g. 480.
     *         - title (String): The window title.
     *         - fullscreen (boolean): Start fullscreen on the primary monitor.
     * Raises:
     *     IllegalStateException: GLFW could not start, or the driver gave no OpenGL context.
     */
    public static void create(int width, int height, String title, boolean fullscreen)
    {
        GLFWErrorCallback.create((error, description) ->
            LOGGER.error("GLFW error {}: {}", error, GLFWErrorCallback.getDescription(description))).set();

        if (!GLFW.glfwInit())
        {
            throw new IllegalStateException("Unable to initialize GLFW");
        }

        GLFW.glfwDefaultWindowHints();
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
        GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_TRUE);
        GLFW.glfwWindowHint(GLFW.GLFW_DEPTH_BITS, 24);
        window = GLFW.glfwCreateWindow(width, height, title, MemoryUtil.NULL, MemoryUtil.NULL);

        if (window == MemoryUtil.NULL)
        {
            throw new IllegalStateException("Could not create the game window; is the graphics driver up to date?");
        }

        GLFWVidMode desktop = GLFW.glfwGetVideoMode(GLFW.glfwGetPrimaryMonitor());

        if (desktop != null)
        {
            GLFW.glfwSetWindowPos(window, (desktop.width() - width) / 2, (desktop.height() - height) / 2);
        }

        GLFW.glfwMakeContextCurrent(window);
        GL.createCapabilities();
        GLFW.glfwSetFramebufferSizeCallback(window, (handle, newWidth, newHeight) -> resized = true);
        GLFW.glfwSetWindowSizeCallback(window, (handle, newWidth, newHeight) -> readSizes());
        GLFW.glfwSetWindowFocusCallback(window, (handle, isFocused) -> focused = isFocused);
        GLFW.glfwSetKeyCallback(window, (handle, key, scancode, action, mods) -> Keyboard.onKey(key, action));
        GLFW.glfwSetCharCallback(window, (handle, codepoint) -> Keyboard.onChar(codepoint));
        GLFW.glfwSetMouseButtonCallback(window, (handle, button, action, mods) -> Mouse.onButton(button, action));
        GLFW.glfwSetCursorPosCallback(window, (handle, cursorX, cursorY) -> Mouse.onMove(cursorX, cursorY));
        GLFW.glfwSetScrollCallback(window, (handle, offsetX, offsetY) -> Mouse.onScroll(offsetY));
        GLFW.glfwShowWindow(window);
        focused = GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
        readSizes();
        Mouse.readCursor();

        if (fullscreen)
        {
            setFullscreen(true);
        }
    }

    /**
     * Close the window and shut GLFW down. Nothing happens when there is no window.
     */
    public static void destroy()
    {
        if (window == MemoryUtil.NULL)
        {
            return;
        }

        Callbacks.glfwFreeCallbacks(window);
        GLFW.glfwDestroyWindow(window);
        window = MemoryUtil.NULL;
        GLFW.glfwTerminate();
        GLFWErrorCallback previous = GLFW.glfwSetErrorCallback(null);

        if (previous != null)
        {
            previous.free();
        }
    }

    /**
     * Whether create() has made the window and destroy() has not closed it yet.
     *
     * Returns:
     *     boolean: true while the window exists.
     */
    public static boolean isCreated()
    {
        return window != MemoryUtil.NULL;
    }

    /**
     * Whether the player asked to close the window, e.g. with its close button or Alt+F4.
     *
     * Returns:
     *     boolean: true once a close was requested.
     */
    public static boolean isCloseRequested()
    {
        return GLFW.glfwWindowShouldClose(window);
    }

    /**
     * Whether the window has the keyboard focus.
     *
     * Returns:
     *     boolean: true when the window is the active one.
     */
    public static boolean isActive()
    {
        return focused;
    }

    /**
     * Show the frame just drawn, then handle the window's pending events: input goes to the Keyboard
     * and Mouse queues, and a size change shows up in wasResized() until the next update.
     */
    public static void update()
    {
        resized = false;
        GLFW.glfwSwapBuffers(window);
        GLFW.glfwPollEvents();

        if (resized)
        {
            readSizes();
        }
    }

    /**
     * Wait until the next frame is due at the given frame rate. A frame that ran late starts the
     * schedule again from now, so the game never rushes frames to catch up.
     *
     * Parameters:
     *     Mandatory:
     *         - framesPerSecond (int): The frame limit, e.g. 60.
     */
    public static void sync(int framesPerSecond)
    {
        long frameNanos = 1_000_000_000L / Math.max(1, framesPerSecond);
        long now = System.nanoTime();

        if (now - nextFrameNanos > frameNanos)
        {
            nextFrameNanos = now;
        }

        try
        {
            for (long remaining = nextFrameNanos - now; remaining > 0; remaining = nextFrameNanos - System.nanoTime())
            {
                if (remaining > SPIN_NANOS)
                {
                    Thread.sleep(Duration.ofNanos(remaining - SPIN_NANOS));
                }
                else
                {
                    Thread.yield();
                }
            }
        }
        catch (InterruptedException interrupted)
        {
            Thread.currentThread().interrupt();
        }

        nextFrameNanos += frameNanos;
    }

    /**
     * Whether the framebuffer changed size during the last update().
     *
     * Returns:
     *     boolean: true after a resize, a maximise or a fullscreen switch.
     */
    public static boolean wasResized()
    {
        return resized;
    }

    /**
     * The framebuffer width: what OpenGL draws into, in pixels.
     *
     * Returns:
     *     int: e.g. 854.
     */
    public static int getWidth()
    {
        return framebufferWidth;
    }

    /**
     * The framebuffer height: what OpenGL draws into, in pixels.
     *
     * Returns:
     *     int: e.g. 480.
     */
    public static int getHeight()
    {
        return framebufferHeight;
    }

    /**
     * Switch between fullscreen, at the desktop resolution of the monitor the window is on, and the
     * window it was before. getWidth() and getHeight() give the new size right away.
     *
     * Parameters:
     *     Mandatory:
     *         - fullscreen (boolean): true for fullscreen.
     */
    public static void setFullscreen(boolean fullscreen)
    {
        boolean isFullscreen = GLFW.glfwGetWindowMonitor(window) != MemoryUtil.NULL;

        if (fullscreen == isFullscreen)
        {
            return;
        }

        if (fullscreen)
        {
            try (MemoryStack stack = MemoryStack.stackPush())
            {
                var xBuffer = stack.mallocInt(1);
                var yBuffer = stack.mallocInt(1);
                GLFW.glfwGetWindowPos(window, xBuffer, yBuffer);
                windowedX = xBuffer.get(0);
                windowedY = yBuffer.get(0);
            }

            windowedWidth = windowWidth;
            windowedHeight = windowHeight;
            long monitor = findCurrentMonitor();
            GLFWVidMode mode = GLFW.glfwGetVideoMode(monitor);
            GLFW.glfwSetWindowMonitor(window, monitor, 0, 0, mode.width(), mode.height(), mode.refreshRate());
        }
        else
        {
            GLFW.glfwSetWindowMonitor(window, MemoryUtil.NULL, windowedX, windowedY, windowedWidth, windowedHeight, GLFW.GLFW_DONT_CARE);
        }

        readSizes();
    }

    /**
     * Turn waiting for the monitor's vertical refresh on or off.
     *
     * Parameters:
     *     Mandatory:
     *         - enabled (boolean): true for vsync.
     */
    public static void setVSyncEnabled(boolean enabled)
    {
        GLFW.glfwSwapInterval(enabled ? 1 : 0);
    }

    /**
     * Set the window icon. The system picks the size that fits best, so pass the same picture at
     * several sizes, e.g. 16x16 and 32x32.
     *
     * Parameters:
     *     Mandatory:
     *         - icons (BufferedImage...): The icon at each size.
     */
    public static void setIcon(BufferedImage... icons)
    {
        try (MemoryStack stack = MemoryStack.stackPush())
        {
            GLFWImage.Buffer images = GLFWImage.malloc(icons.length, stack);

            for (BufferedImage eachIcon : icons)
            {
                int width = eachIcon.getWidth();
                int height = eachIcon.getHeight();
                int[] argbPixels = eachIcon.getRGB(0, 0, width, height, null, 0, width);
                ByteBuffer rgbaPixels = stack.malloc(argbPixels.length * 4);

                for (int eachPixel : argbPixels)
                {
                    rgbaPixels.putInt(eachPixel << 8 | eachPixel >>> 24);
                }

                images.get().set(width, height, rgbaPixels.flip());
            }

            GLFW.glfwSetWindowIcon(window, images.flip());
        }
    }

    /**
     * The refresh rate of the monitor the window is on.
     *
     * Returns:
     *     int: In Hz, e.g. 60; 0 when the system does not say.
     */
    public static int getRefreshRate()
    {
        GLFWVidMode mode = GLFW.glfwGetVideoMode(findCurrentMonitor());
        return mode == null ? 0 : mode.refreshRate();
    }

    /**
     * The GLFW window handle, for Keyboard and Mouse.
     *
     * Returns:
     *     long: The handle; 0 before create().
     */
    static long getWindow()
    {
        return window;
    }

    /**
     * Horizontal framebuffer pixels per window unit: 1 unless the system scales the window.
     *
     * Returns:
     *     double: e.g. 2.0 on a Retina display.
     */
    static double getScaleX()
    {
        return windowWidth == 0 ? 1.0 : (double) framebufferWidth / windowWidth;
    }

    /**
     * Vertical framebuffer pixels per window unit: 1 unless the system scales the window.
     *
     * Returns:
     *     double: e.g. 2.0 on a Retina display.
     */
    static double getScaleY()
    {
        return windowHeight == 0 ? 1.0 : (double) framebufferHeight / windowHeight;
    }

    /**
     * Read the window and framebuffer sizes from GLFW. A minimised window reports 0x0, which the
     * game treats as 1x1.
     */
    private static void readSizes()
    {
        try (MemoryStack stack = MemoryStack.stackPush())
        {
            var widthBuffer = stack.mallocInt(1);
            var heightBuffer = stack.mallocInt(1);
            GLFW.glfwGetFramebufferSize(window, widthBuffer, heightBuffer);
            framebufferWidth = widthBuffer.get(0);
            framebufferHeight = heightBuffer.get(0);
            GLFW.glfwGetWindowSize(window, widthBuffer, heightBuffer);
            windowWidth = widthBuffer.get(0);
            windowHeight = heightBuffer.get(0);
        }
    }

    /**
     * The monitor the window is on: the one holding the window's centre, or the primary monitor when
     * none does.
     *
     * Returns:
     *     long: A GLFW monitor handle.
     */
    private static long findCurrentMonitor()
    {
        long fullscreenMonitor = GLFW.glfwGetWindowMonitor(window);

        if (fullscreenMonitor != MemoryUtil.NULL)
        {
            return fullscreenMonitor;
        }

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            var xBuffer = stack.mallocInt(1);
            var yBuffer = stack.mallocInt(1);
            GLFW.glfwGetWindowPos(window, xBuffer, yBuffer);
            int centerX = xBuffer.get(0) + windowWidth / 2;
            int centerY = yBuffer.get(0) + windowHeight / 2;
            var monitors = GLFW.glfwGetMonitors();

            for (int index = 0; monitors != null && index < monitors.limit(); index++)
            {
                long eachMonitor = monitors.get(index);
                GLFWVidMode mode = GLFW.glfwGetVideoMode(eachMonitor);
                GLFW.glfwGetMonitorPos(eachMonitor, xBuffer, yBuffer);
                int left = xBuffer.get(0);
                int top = yBuffer.get(0);

                if (mode != null && centerX >= left && centerX < left + mode.width() && centerY >= top && centerY < top + mode.height())
                {
                    return eachMonitor;
                }
            }
        }

        return GLFW.glfwGetPrimaryMonitor();
    }
}
