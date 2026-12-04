package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;

public class ServerListEntryLanScan implements GuiListExtended.IGuiListEntry
{
    private final Minecraft mc = Minecraft.getMinecraft();

    @Override
    public void drawEntry(
        int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected
    )
    {
        int textY = y + slotHeight / 2 - this.mc.fontRendererObj.FONT_HEIGHT / 2;
        this.mc
        .fontRendererObj
        .drawString(
            I18n.format("lanServer.scanning"),
            this.mc.currentScreen.width / 2 - this.mc.fontRendererObj.getStringWidth(I18n.format("lanServer.scanning")) / 2,
            textY,
            16777215
        );
        String text;

        switch ((int)(Minecraft.getSystemTime() / 300L % 4L))
        {
            case 0:
            default:
                text = "O o o";
                break;

            case 1:
            case 3:
                text = "o O o";
                break;

            case 2:
                text = "o o O";
        }

        this.mc
        .fontRendererObj
        .drawString(
            text,
            this.mc.currentScreen.width / 2 - this.mc.fontRendererObj.getStringWidth(text) / 2,
            textY + this.mc.fontRendererObj.FONT_HEIGHT,
            8421504
        );
    }

    @Override
    public void setSelected(int slotIndex, int slotLeft, int slotTop)
    {
    }

    @Override
    public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY)
    {
        return false;
    }

    @Override
    public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY)
    {
    }
}
