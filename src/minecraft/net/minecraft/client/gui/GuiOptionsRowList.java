package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;

public class GuiOptionsRowList extends GuiListExtended
{
    private final List<GuiOptionsRowList.Row> options = Lists.newArrayList();

    public GuiOptionsRowList(
        Minecraft mcIn, int widthIn, int heightIn, int topIn, int bottomIn, int slotHeightIn, GameSettings.Options... optionses
    )
    {
        super(mcIn, widthIn, heightIn, topIn, bottomIn, slotHeightIn);
        this.centerListVertically = false;

        for (int index = 0; index < optionses.length; index += 2)
        {
            GameSettings.Options gamesettings$options = optionses[index];
            GameSettings.Options gamesettings$options1 = index < optionses.length - 1 ? optionses[index + 1] : null;
            GuiButton guiButton = this.createButton(mcIn, widthIn / 2 - 155, 0, gamesettings$options);
            GuiButton rightButton = this.createButton(mcIn, widthIn / 2 - 155 + 160, 0, gamesettings$options1);
            this.options.add(new GuiOptionsRowList.Row(guiButton, rightButton));
        }
    }

    private GuiButton createButton(Minecraft mcIn, int x, int y, GameSettings.Options options)
    {
        if (options == null)
        {
            return null;
        }

        int buttonId = options.returnEnumOrdinal();
        return options.getEnumFloat()
               ? new GuiOptionSlider(buttonId, x, y, options)
               : new GuiOptionButton(buttonId, x, y, options, mcIn.gameSettings.getKeyBinding(options));
    }

    public GuiOptionsRowList.Row getListEntry(int index)
    {
        return this.options.get(index);
    }

    @Override
    protected int getSize()
    {
        return this.options.size();
    }

    @Override
    public int getListWidth()
    {
        return 400;
    }

    @Override
    protected int getScrollBarX()
    {
        return super.getScrollBarX() + 32;
    }

    public static class Row implements GuiListExtended.IGuiListEntry
    {
        private final Minecraft client = Minecraft.getMinecraft();
        private final GuiButton buttonA;
        private final GuiButton buttonB;

        public Row(GuiButton buttonAIn, GuiButton buttonBIn)
        {
            this.buttonA = buttonAIn;
            this.buttonB = buttonBIn;
        }

        @Override
        public void drawEntry(
            int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected
        )
        {
            if (this.buttonA != null)
            {
                this.buttonA.yPosition = y;
                this.buttonA.drawButton(this.client, mouseX, mouseY);
            }

            if (this.buttonB != null)
            {
                this.buttonB.yPosition = y;
                this.buttonB.drawButton(this.client, mouseX, mouseY);
            }
        }

        @Override
        public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY)
        {
            if (this.buttonA.mousePressed(this.client, mouseX, mouseY))
            {
                if (this.buttonA instanceof GuiOptionButton)
                {
                    this.client.gameSettings.setOptionValue(((GuiOptionButton)this.buttonA).returnEnumOptions(), 1);
                    this.buttonA.displayString = this.client
                                                         .gameSettings
                                                         .getKeyBinding(GameSettings.Options.getEnumOptions(this.buttonA.id));
                }

                return true;
            }
            else if (this.buttonB != null && this.buttonB.mousePressed(this.client, mouseX, mouseY))
            {
                if (this.buttonB instanceof GuiOptionButton)
                {
                    this.client.gameSettings.setOptionValue(((GuiOptionButton)this.buttonB).returnEnumOptions(), 1);
                    this.buttonB.displayString = this.client
                                                         .gameSettings
                                                         .getKeyBinding(GameSettings.Options.getEnumOptions(this.buttonB.id));
                }

                return true;
            }
            else
            {
                return false;
            }
        }

        @Override
        public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY)
        {
            if (this.buttonA != null)
            {
                this.buttonA.mouseReleased(x, y);
            }

            if (this.buttonB != null)
            {
                this.buttonB.mouseReleased(x, y);
            }
        }

        @Override
        public void setSelected(int slotIndex, int slotLeft, int slotTop)
        {
        }
    }
}
