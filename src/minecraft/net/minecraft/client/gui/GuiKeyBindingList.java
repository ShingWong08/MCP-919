package net.minecraft.client.gui;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.EnumChatFormatting;
import org.apache.commons.lang3.ArrayUtils;

public class GuiKeyBindingList extends GuiListExtended
{
    private final GuiControls controlsScreen;
    private final Minecraft mc;
    private final GuiListExtended.IGuiListEntry[] listEntries;
    private int maxListLabelWidth = 0;

    public GuiKeyBindingList(GuiControls controls, Minecraft mcIn)
    {
        super(mcIn, controls.width, controls.height, 63, controls.height - 32, 20);
        this.controlsScreen = controls;
        this.mc = mcIn;
        KeyBinding[] keyBindings = ArrayUtils.clone(mcIn.gameSettings.keyBindings);
        this.listEntries = new GuiListExtended.IGuiListEntry[keyBindings.length + KeyBinding.getKeybinds().size()];
        Arrays.sort(keyBindings);
        int entryIndex = 0;
        String string = null;

        for (KeyBinding keyBinding : keyBindings)
        {
            String keyCategory = keyBinding.getKeyCategory();

            if (!keyCategory.equals(string))
            {
                string = keyCategory;
                this.listEntries[entryIndex++] = new GuiKeyBindingList.CategoryEntry(keyCategory);
            }

            int stringWidth = mcIn.fontRendererObj.getStringWidth(I18n.format(keyBinding.getKeyDescription()));

            if (stringWidth > this.maxListLabelWidth)
            {
                this.maxListLabelWidth = stringWidth;
            }

            this.listEntries[entryIndex++] = new GuiKeyBindingList.KeyEntry(keyBinding);
        }
    }

    @Override
    protected int getSize()
    {
        return this.listEntries.length;
    }

    @Override
    public GuiListExtended.IGuiListEntry getListEntry(int index)
    {
        return this.listEntries[index];
    }

    @Override
    protected int getScrollBarX()
    {
        return super.getScrollBarX() + 15;
    }

    @Override
    public int getListWidth()
    {
        return super.getListWidth() + 32;
    }

    public class CategoryEntry implements GuiListExtended.IGuiListEntry
    {
        private final String labelText;
        private final int labelWidth;

        public CategoryEntry(String name)
        {
            this.labelText = I18n.format(name);
            this.labelWidth = GuiKeyBindingList.this.mc.fontRendererObj.getStringWidth(this.labelText);
        }

        @Override
        public void drawEntry(
            int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected
        )
        {
            GuiKeyBindingList.this.mc
            .fontRendererObj
            .drawString(
                this.labelText,
                GuiKeyBindingList.this.mc.currentScreen.width / 2 - this.labelWidth / 2,
                y + slotHeight - GuiKeyBindingList.this.mc.fontRendererObj.FONT_HEIGHT - 1,
                16777215
            );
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

        @Override
        public void setSelected(int slotIndex, int slotLeft, int slotTop)
        {
        }
    }

    public class KeyEntry implements GuiListExtended.IGuiListEntry
    {
        private final KeyBinding keybinding;
        private final String keyDesc;
        private final GuiButton btnChangeKeyBinding;
        private final GuiButton btnReset;

        private KeyEntry(KeyBinding name)
        {
            this.keybinding = name;
            this.keyDesc = I18n.format(name.getKeyDescription());
            this.btnChangeKeyBinding = new GuiButton(0, 0, 0, 75, 20, I18n.format(name.getKeyDescription()));
            this.btnReset = new GuiButton(0, 0, 0, 50, 20, I18n.format("controls.reset"));
        }

        @Override
        public void drawEntry(
            int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected
        )
        {
            boolean isBeingEdited = GuiKeyBindingList.this.controlsScreen.buttonId == this.keybinding;
            GuiKeyBindingList.this.mc
            .fontRendererObj
            .drawString(
                this.keyDesc,
                x + 90 - GuiKeyBindingList.this.maxListLabelWidth,
                y + slotHeight / 2 - GuiKeyBindingList.this.mc.fontRendererObj.FONT_HEIGHT / 2,
                16777215
            );
            this.btnReset.xPosition = x + 190;
            this.btnReset.yPosition = y;
            this.btnReset.enabled = this.keybinding.getKeyCode() != this.keybinding.getKeyCodeDefault();
            this.btnReset.drawButton(GuiKeyBindingList.this.mc, mouseX, mouseY);
            this.btnChangeKeyBinding.xPosition = x + 105;
            this.btnChangeKeyBinding.yPosition = y;
            this.btnChangeKeyBinding.displayString = GameSettings.getKeyDisplayString(this.keybinding.getKeyCode());
            boolean hasConflict = false;

            if (this.keybinding.getKeyCode() != 0)
            {
                for (KeyBinding keyBinding : GuiKeyBindingList.this.mc.gameSettings.keyBindings)
                {
                    if (keyBinding != this.keybinding && keyBinding.getKeyCode() == this.keybinding.getKeyCode())
                    {
                        hasConflict = true;
                        break;
                    }
                }
            }

            if (isBeingEdited)
            {
                this.btnChangeKeyBinding.displayString = EnumChatFormatting.WHITE
                                                     + "> "
                                                     + EnumChatFormatting.YELLOW
                                                     + this.btnChangeKeyBinding.displayString
                                                     + EnumChatFormatting.WHITE
                                                     + " <";
            }
            else if (hasConflict)
            {
                this.btnChangeKeyBinding.displayString = EnumChatFormatting.RED + this.btnChangeKeyBinding.displayString;
            }

            this.btnChangeKeyBinding.drawButton(GuiKeyBindingList.this.mc, mouseX, mouseY);
        }

        @Override
        public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY)
        {
            if (this.btnChangeKeyBinding.mousePressed(GuiKeyBindingList.this.mc, mouseX, mouseY))
            {
                GuiKeyBindingList.this.controlsScreen.buttonId = this.keybinding;
                return true;
            }
            else if (this.btnReset.mousePressed(GuiKeyBindingList.this.mc, mouseX, mouseY))
            {
                GuiKeyBindingList.this.mc.gameSettings.setOptionKeyBinding(this.keybinding, this.keybinding.getKeyCodeDefault());
                KeyBinding.resetKeyBindingArrayAndHash();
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
            this.btnChangeKeyBinding.mouseReleased(x, y);
            this.btnReset.mouseReleased(x, y);
        }

        @Override
        public void setSelected(int slotIndex, int slotLeft, int slotTop)
        {
        }
    }
}
