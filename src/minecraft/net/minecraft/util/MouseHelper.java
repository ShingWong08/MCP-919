package net.minecraft.util;

import net.minecraft.client.platform.Mouse;
import net.minecraft.client.platform.Display;

public class MouseHelper
{
    public int deltaX;
    public int deltaY;

    public void grabMouseCursor()
    {
        Mouse.setGrabbed(true);
        this.deltaX = 0;
        this.deltaY = 0;
    }

    /**
     * Give the cursor back, in the middle of the window. GLFW puts a released cursor back where it
     * was grabbed, so it is centred after the release, not before.
     */
    public void ungrabMouseCursor()
    {
        Mouse.setGrabbed(false);
        Mouse.setCursorPosition(Display.getWidth() / 2, Display.getHeight() / 2);
    }

    public void mouseXYChange()
    {
        this.deltaX = Mouse.getDX();
        this.deltaY = Mouse.getDY();
    }
}
