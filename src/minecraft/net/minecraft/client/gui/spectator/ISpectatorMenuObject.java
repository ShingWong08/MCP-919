package net.minecraft.client.gui.spectator;

import net.minecraft.util.IChatComponent;

public interface ISpectatorMenuObject
{
    /**
     * Performs this spectator menu entry's action when it is chosen in the given menu.
     */
    void selectItem(SpectatorMenu menu);

    IChatComponent getSpectatorName();

    /**
     * Draws this spectator menu entry's icon with the given brightness and alpha.
     */
    void renderIcon(float brightness, int alpha);

    /**
     * Returns whether this spectator menu entry can currently be used.
     */
    boolean isEnabled();
}
