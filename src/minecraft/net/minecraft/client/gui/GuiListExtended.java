package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;

public abstract class GuiListExtended extends GuiSlot
{
    public GuiListExtended(Minecraft mcIn, int widthIn, int heightIn, int topIn, int bottomIn, int slotHeightIn)
    {
        super(mcIn, widthIn, heightIn, topIn, bottomIn, slotHeightIn);
    }

    @Override
    protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY)
    {
    }

    @Override
    protected boolean isSelected(int slotIndex)
    {
        return false;
    }

    @Override
    protected void drawBackground()
    {
    }

    @Override
    protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
    {
        this.getListEntry(entryID)
        .drawEntry(
            entryID,
            slotLeft,
            slotTop,
            this.getListWidth(),
            slotInnerHeight,
            mouseXIn,
            mouseYIn,
            this.getSlotIndexFromScreenCoords(mouseXIn, mouseYIn) == entryID
        );
    }

    @Override

    /**
     * Called for a list slot scrolled outside the visible area, with its index, the list's inner left x and the slot's
     * y.
     */
    protected void updateItemPos(int slotIndex, int slotLeft, int slotTop)
    {
        this.getListEntry(slotIndex).setSelected(slotIndex, slotLeft, slotTop);
    }

    public boolean mouseClicked(int mouseX, int mouseY, int mouseEvent)
    {
        if (this.isMouseYWithinSlotBounds(mouseY))
        {
            int slotIndex = this.getSlotIndexFromScreenCoords(mouseX, mouseY);

            if (slotIndex >= 0)
            {
                int entryLeft = this.left + this.width / 2 - this.getListWidth() / 2 + 2;
                int entryTop = this.top + 4 - this.getAmountScrolled() + slotIndex * this.slotHeight + this.headerPadding;
                int relativeX = mouseX - entryLeft;
                int relativeY = mouseY - entryTop;

                if (this.getListEntry(slotIndex).mousePressed(slotIndex, mouseX, mouseY, mouseEvent, relativeX, relativeY))
                {
                    this.setEnabled(false);
                    return true;
                }
            }
        }

        return false;
    }

    public boolean mouseReleased(int x, int y, int mouseEvent)
    {
        for (int index = 0; index < this.getSize(); index++)
        {
            int entryLeft = this.left + this.width / 2 - this.getListWidth() / 2 + 2;
            int entryTop = this.top + 4 - this.getAmountScrolled() + index * this.slotHeight + this.headerPadding;
            int relativeX = x - entryLeft;
            int relativeY = y - entryTop;
            this.getListEntry(index).mouseReleased(index, x, y, mouseEvent, relativeX, relativeY);
        }

        this.setEnabled(true);
        return false;
    }

    public abstract GuiListExtended.IGuiListEntry getListEntry(int index);

    public interface IGuiListEntry
    {
        void setSelected(int slotIndex, int slotLeft, int slotTop);

        void drawEntry(int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected);

        boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY);

        void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY);
    }
}
