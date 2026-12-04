package net.minecraft.client.gui;

import com.google.common.base.MoreObjects;
import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.IntHashMap;

public class GuiPageButtonList extends GuiListExtended
{
    private final List<GuiPageButtonList.GuiEntry> entries = Lists.newArrayList();
    private final IntHashMap<Gui> componentMap = new IntHashMap<>();
    private final List<GuiTextField> editBoxes = Lists.newArrayList();
    private final GuiPageButtonList.GuiListEntry[][] pages;
    private int page;
    private GuiPageButtonList.GuiResponder responder;
    private Gui focusedControl;

    public GuiPageButtonList(
        Minecraft mcIn,
        int widthIn,
        int heightIn,
        int topIn,
        int bottomIn,
        int slotHeightIn,
        GuiPageButtonList.GuiResponder guiResponder,
        GuiPageButtonList.GuiListEntry[]... guiListEntriesArray
    )
    {
        super(mcIn, widthIn, heightIn, topIn, bottomIn, slotHeightIn);
        this.responder = guiResponder;
        this.pages = guiListEntriesArray;
        this.centerListVertically = false;
        this.populateComponents();
        this.populateEntries();
    }

    private void populateComponents()
    {
        for (GuiPageButtonList.GuiListEntry[] aguipagebuttonlist$guilistentry : this.pages)
        {
            for (int index = 0; index < aguipagebuttonlist$guilistentry.length; index += 2)
            {
                GuiPageButtonList.GuiListEntry guipagebuttonlist$guilistentry = aguipagebuttonlist$guilistentry[index];
                GuiPageButtonList.GuiListEntry guipagebuttonlist$guilistentry1 = index < aguipagebuttonlist$guilistentry.length - 1
                    ? aguipagebuttonlist$guilistentry[index + 1]
                    : null;
                Gui gui = this.createEntry(guipagebuttonlist$guilistentry, 0, guipagebuttonlist$guilistentry1 == null);
                Gui rightComponent = this.createEntry(guipagebuttonlist$guilistentry1, 160, guipagebuttonlist$guilistentry == null);
                GuiPageButtonList.GuiEntry guipagebuttonlist$guientry = new GuiPageButtonList.GuiEntry(gui, rightComponent);
                this.entries.add(guipagebuttonlist$guientry);

                if (guipagebuttonlist$guilistentry != null && gui != null)
                {
                    this.componentMap.addKey(guipagebuttonlist$guilistentry.getId(), gui);

                    if (gui instanceof GuiTextField)
                    {
                        this.editBoxes.add((GuiTextField)gui);
                    }
                }

                if (guipagebuttonlist$guilistentry1 != null && rightComponent != null)
                {
                    this.componentMap.addKey(guipagebuttonlist$guilistentry1.getId(), rightComponent);

                    if (rightComponent instanceof GuiTextField)
                    {
                        this.editBoxes.add((GuiTextField)rightComponent);
                    }
                }
            }
        }
    }

    private void populateEntries()
    {
        this.entries.clear();

        for (int index = 0; index < this.pages[this.page].length; index += 2)
        {
            GuiPageButtonList.GuiListEntry guipagebuttonlist$guilistentry = this.pages[this.page][index];
            GuiPageButtonList.GuiListEntry guipagebuttonlist$guilistentry1 = index < this.pages[this.page].length - 1
                ? this.pages[this.page][index + 1]
                : null;
            Gui gui = this.componentMap.lookup(guipagebuttonlist$guilistentry.getId());
            Gui rightComponent = guipagebuttonlist$guilistentry1 != null ? this.componentMap.lookup(guipagebuttonlist$guilistentry1.getId()) : null;
            GuiPageButtonList.GuiEntry guipagebuttonlist$guientry = new GuiPageButtonList.GuiEntry(gui, rightComponent);
            this.entries.add(guipagebuttonlist$guientry);
        }
    }

    public void setPage(int page)
    {
        if (page != this.page)
        {
            int oldPage = this.page;
            this.page = page;
            this.populateEntries();
            this.markVisibility(oldPage, page);
            this.amountScrolled = 0.0F;
        }
    }

    public int getPage()
    {
        return this.page;
    }

    public int getPageCount()
    {
        return this.pages.length;
    }

    public Gui getFocusedControl()
    {
        return this.focusedControl;
    }

    public void previousPage()
    {
        if (this.page > 0)
        {
            this.setPage(this.page - 1);
        }
    }

    public void nextPage()
    {
        if (this.page < this.pages.length - 1)
        {
            this.setPage(this.page + 1);
        }
    }

    public Gui getComponent(int hashEntry)
    {
        return this.componentMap.lookup(hashEntry);
    }

    private void markVisibility(int oldPage, int newPage)
    {
        for (GuiPageButtonList.GuiListEntry guipagebuttonlist$guilistentry : this.pages[oldPage])
        {
            if (guipagebuttonlist$guilistentry != null)
            {
                this.setComponentVisibility(this.componentMap.lookup(guipagebuttonlist$guilistentry.getId()), false);
            }
        }

        for (GuiPageButtonList.GuiListEntry guipagebuttonlist$guilistentry1 : this.pages[newPage])
        {
            if (guipagebuttonlist$guilistentry1 != null)
            {
                this.setComponentVisibility(this.componentMap.lookup(guipagebuttonlist$guilistentry1.getId()), true);
            }
        }
    }

    private void setComponentVisibility(Gui gui, boolean visible)
    {
        if (gui instanceof GuiButton)
        {
            ((GuiButton)gui).visible = visible;
        }
        else if (gui instanceof GuiTextField)
        {
            ((GuiTextField)gui).setVisible(visible);
        }
        else if (gui instanceof GuiLabel)
        {
            ((GuiLabel)gui).visible = visible;
        }
    }

    private Gui createEntry(GuiPageButtonList.GuiListEntry guiListEntry, int offsetX, boolean isFullWidth)
    {
        if (guiListEntry instanceof GuiPageButtonList.GuiSlideEntry)
        {
            return this.createSlider(this.width / 2 - 155 + offsetX, 0, (GuiPageButtonList.GuiSlideEntry)guiListEntry);
        }
        else if (guiListEntry instanceof GuiPageButtonList.GuiButtonEntry)
        {
            return this.createButton(this.width / 2 - 155 + offsetX, 0, (GuiPageButtonList.GuiButtonEntry)guiListEntry);
        }
        else if (guiListEntry instanceof GuiPageButtonList.EditBoxEntry)
        {
            return this.createTextField(this.width / 2 - 155 + offsetX, 0, (GuiPageButtonList.EditBoxEntry)guiListEntry);
        }
        else
        {
            return guiListEntry instanceof GuiPageButtonList.GuiLabelEntry
                   ? this.createLabel(this.width / 2 - 155 + offsetX, 0, (GuiPageButtonList.GuiLabelEntry)guiListEntry, isFullWidth)
                   : null;
        }
    }

    public void setActive(boolean enabled)
    {
        for (GuiPageButtonList.GuiEntry guipagebuttonlist$guientry : this.entries)
        {
            if (guipagebuttonlist$guientry.component1 instanceof GuiButton)
            {
                ((GuiButton)guipagebuttonlist$guientry.component1).enabled = enabled;
            }

            if (guipagebuttonlist$guientry.component2 instanceof GuiButton)
            {
                ((GuiButton)guipagebuttonlist$guientry.component2).enabled = enabled;
            }
        }
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int mouseEvent)
    {
        boolean isHandled = super.mouseClicked(mouseX, mouseY, mouseEvent);
        int slotIndex = this.getSlotIndexFromScreenCoords(mouseX, mouseY);

        if (slotIndex >= 0)
        {
            GuiPageButtonList.GuiEntry guipagebuttonlist$guientry = this.getListEntry(slotIndex);

            if (this.focusedControl != guipagebuttonlist$guientry.focusedControl && this.focusedControl != null && this.focusedControl instanceof GuiTextField)
            {
                ((GuiTextField)this.focusedControl).setFocused(false);
            }

            this.focusedControl = guipagebuttonlist$guientry.focusedControl;
        }

        return isHandled;
    }

    private GuiSlider createSlider(int x, int y, GuiPageButtonList.GuiSlideEntry guiSlideEntry)
    {
        GuiSlider guiSlider = new GuiSlider(
            this.responder,
            guiSlideEntry.getId(),
            x,
            y,
            guiSlideEntry.getCaption(),
            guiSlideEntry.getMinValue(),
            guiSlideEntry.getMaxValue(),
            guiSlideEntry.getInitalValue(),
            guiSlideEntry.getFormatter()
        );
        guiSlider.visible = guiSlideEntry.shouldStartVisible();
        return guiSlider;
    }

    private GuiListButton createButton(int x, int y, GuiPageButtonList.GuiButtonEntry guiButtonEntry)
    {
        GuiListButton guiListButton = new GuiListButton(
            this.responder, guiButtonEntry.getId(), x, y, guiButtonEntry.getCaption(), guiButtonEntry.getInitialValue()
        );
        guiListButton.visible = guiButtonEntry.shouldStartVisible();
        return guiListButton;
    }

    private GuiTextField createTextField(int x, int y, GuiPageButtonList.EditBoxEntry editBoxEntry)
    {
        GuiTextField guiTextField = new GuiTextField(editBoxEntry.getId(), this.mc.fontRendererObj, x, y, 150, 20);
        guiTextField.setText(editBoxEntry.getCaption());
        guiTextField.setGuiResponder(this.responder);
        guiTextField.setVisible(editBoxEntry.shouldStartVisible());
        guiTextField.setValidator(editBoxEntry.getFilter());
        return guiTextField;
    }

    private GuiLabel createLabel(int xIn, int yIn, GuiPageButtonList.GuiLabelEntry guiLabelEntry, boolean isFullWidth)
    {
        GuiLabel guiLabel;

        if (isFullWidth)
        {
            guiLabel = new GuiLabel(
                this.mc.fontRendererObj, guiLabelEntry.getId(), xIn, yIn, this.width - xIn * 2, 20, -1
            );
        }
        else
        {
            guiLabel = new GuiLabel(this.mc.fontRendererObj, guiLabelEntry.getId(), xIn, yIn, 150, 20, -1);
        }

        guiLabel.visible = guiLabelEntry.shouldStartVisible();
        guiLabel.addLine(guiLabelEntry.getCaption());
        guiLabel.setCentered();
        return guiLabel;
    }

    public void onKeyPressed(char typedChar, int keyID)
    {
        if (this.focusedControl instanceof GuiTextField)
        {
            GuiTextField guiTextField = (GuiTextField)this.focusedControl;

            if (!GuiScreen.isKeyComboCtrlV(keyID))
            {
                if (keyID == 15)
                {
                    guiTextField.setFocused(false);
                    int focusedIndex = this.editBoxes.indexOf(this.focusedControl);

                    if (GuiScreen.isShiftKeyDown())
                    {
                        if (focusedIndex == 0)
                        {
                            focusedIndex = this.editBoxes.size() - 1;
                        }
                        else
                        {
                            focusedIndex--;
                        }
                    }
                    else if (focusedIndex == this.editBoxes.size() - 1)
                    {
                        focusedIndex = 0;
                    }
                    else
                    {
                        focusedIndex++;
                    }

                    this.focusedControl = this.editBoxes.get(focusedIndex);
                    guiTextField = (GuiTextField)this.focusedControl;
                    guiTextField.setFocused(true);
                    int boxBottom = guiTextField.yPosition + this.slotHeight;
                    int yPosition = guiTextField.yPosition;

                    if (boxBottom > this.bottom)
                    {
                        this.amountScrolled = this.amountScrolled + (boxBottom - this.bottom);
                    }
                    else if (yPosition < this.top)
                    {
                        this.amountScrolled = yPosition;
                    }
                }
                else
                {
                    guiTextField.textboxKeyTyped(typedChar, keyID);
                }
            }
            else
            {
                String clipboardString = GuiScreen.getClipboardString();
                String[] strings = clipboardString.split(";");
                int startIndex = this.editBoxes.indexOf(this.focusedControl);
                int pasteIndex = startIndex;

                for (String textIn : strings)
                {
                    this.editBoxes.get(pasteIndex).setText(textIn);

                    if (pasteIndex == this.editBoxes.size() - 1)
                    {
                        pasteIndex = 0;
                    }
                    else
                    {
                        pasteIndex++;
                    }

                    if (pasteIndex == startIndex)
                    {
                        break;
                    }
                }
            }
        }
    }

    public GuiPageButtonList.GuiEntry getListEntry(int index)
    {
        return this.entries.get(index);
    }

    @Override
    public int getSize()
    {
        return this.entries.size();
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

    public static class EditBoxEntry extends GuiPageButtonList.GuiListEntry
    {
        private final Predicate<String> filter;

        public EditBoxEntry(int id, String string, boolean startVisible, Predicate<String> predicate)
        {
            super(id, string, startVisible);
            this.filter = MoreObjects.firstNonNull(predicate, Predicates.alwaysTrue());
        }

        public Predicate<String> getFilter()
        {
            return this.filter;
        }
    }

    public static class GuiButtonEntry extends GuiPageButtonList.GuiListEntry
    {
        private final boolean initialValue;

        public GuiButtonEntry(int id, String string, boolean startVisible, boolean initialValue)
        {
            super(id, string, startVisible);
            this.initialValue = initialValue;
        }

        public boolean getInitialValue()
        {
            return this.initialValue;
        }
    }

    public static class GuiEntry implements GuiListExtended.IGuiListEntry
    {
        private final Minecraft client = Minecraft.getMinecraft();
        private final Gui component1;
        private final Gui component2;
        private Gui focusedControl;

        public GuiEntry(Gui gui, Gui secondComponent)
        {
            this.component1 = gui;
            this.component2 = secondComponent;
        }

        public Gui getComponent1()
        {
            return this.component1;
        }

        public Gui getComponent2()
        {
            return this.component2;
        }

        @Override
        public void drawEntry(
            int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected
        )
        {
            this.renderComponent(this.component1, y, mouseX, mouseY, false);
            this.renderComponent(this.component2, y, mouseX, mouseY, false);
        }

        private void renderComponent(Gui gui, int yPosition, int mouseX, int mouseY, boolean positionOnly)
        {
            if (gui != null)
            {
                if (gui instanceof GuiButton)
                {
                    this.renderButton((GuiButton)gui, yPosition, mouseX, mouseY, positionOnly);
                }
                else if (gui instanceof GuiTextField)
                {
                    this.renderTextField((GuiTextField)gui, yPosition, positionOnly);
                }
                else if (gui instanceof GuiLabel)
                {
                    this.renderLabel((GuiLabel)gui, yPosition, mouseX, mouseY, positionOnly);
                }
            }
        }

        private void renderButton(GuiButton guiButton, int yPosition, int mouseX, int mouseY, boolean positionOnly)
        {
            guiButton.yPosition = yPosition;

            if (!positionOnly)
            {
                guiButton.drawButton(this.client, mouseX, mouseY);
            }
        }

        private void renderTextField(GuiTextField guiTextField, int yPosition, boolean positionOnly)
        {
            guiTextField.yPosition = yPosition;

            if (!positionOnly)
            {
                guiTextField.drawTextBox();
            }
        }

        private void renderLabel(GuiLabel guiLabel, int y, int mouseX, int mouseY, boolean positionOnly)
        {
            guiLabel.y = y;

            if (!positionOnly)
            {
                guiLabel.drawLabel(this.client, mouseX, mouseY);
            }
        }

        @Override
        public void setSelected(int slotIndex, int slotLeft, int slotTop)
        {
            this.renderComponent(this.component1, slotTop, 0, 0, true);
            this.renderComponent(this.component2, slotTop, 0, 0, true);
        }

        @Override
        public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY)
        {
            boolean firstComponentClicked = this.clickComponent(this.component1, mouseX, mouseY, mouseEvent);
            boolean secondComponentClicked = this.clickComponent(this.component2, mouseX, mouseY, mouseEvent);
            return firstComponentClicked || secondComponentClicked;
        }

        private boolean clickComponent(Gui gui, int mouseX, int mouseY, int mouseButton)
        {
            if (gui == null)
            {
                return false;
            }

            if (gui instanceof GuiButton)
            {
                return this.clickButton((GuiButton)gui, mouseX, mouseY, mouseButton);
            }

            if (gui instanceof GuiTextField)
            {
                this.clickTextField((GuiTextField)gui, mouseX, mouseY, mouseButton);
            }

            return false;
        }

        private boolean clickButton(GuiButton guiButton, int mouseX, int mouseY, int mouseButton)
        {
            boolean isPressed = guiButton.mousePressed(this.client, mouseX, mouseY);

            if (isPressed)
            {
                this.focusedControl = guiButton;
            }

            return isPressed;
        }

        private void clickTextField(GuiTextField guiTextField, int mouseX, int mouseY, int mouseButton)
        {
            guiTextField.mouseClicked(mouseX, mouseY, mouseButton);

            if (guiTextField.isFocused())
            {
                this.focusedControl = guiTextField;
            }
        }

        @Override
        public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY)
        {
            this.releaseComponent(this.component1, x, y, mouseEvent);
            this.releaseComponent(this.component2, x, y, mouseEvent);
        }

        private void releaseComponent(Gui gui, int mouseX, int mouseY, int mouseEvent)
        {
            if (gui != null)
            {
                if (gui instanceof GuiButton)
                {
                    this.releaseButton((GuiButton)gui, mouseX, mouseY, mouseEvent);
                }
            }
        }

        private void releaseButton(GuiButton guiButton, int mouseX, int mouseY, int mouseEvent)
        {
            guiButton.mouseReleased(mouseX, mouseY);
        }
    }

    public static class GuiLabelEntry extends GuiPageButtonList.GuiListEntry
    {
        public GuiLabelEntry(int id, String string, boolean startVisible)
        {
            super(id, string, startVisible);
        }
    }

    public static class GuiListEntry
    {
        private final int id;
        private final String caption;
        private final boolean startVisible;

        public GuiListEntry(int id, String caption, boolean startVisible)
        {
            this.id = id;
            this.caption = caption;
            this.startVisible = startVisible;
        }

        public int getId()
        {
            return this.id;
        }

        public String getCaption()
        {
            return this.caption;
        }

        public boolean shouldStartVisible()
        {
            return this.startVisible;
        }
    }

    public interface GuiResponder
    {
        void onToggle(int id, boolean value);

        void onTick(int id, float value);

        void onTextChanged(int id, String value);
    }

    public static class GuiSlideEntry extends GuiPageButtonList.GuiListEntry
    {
        private final GuiSlider.FormatHelper formatter;
        private final float minValue;
        private final float maxValue;
        private final float initialValue;

        public GuiSlideEntry(
            int id, String string, boolean startVisible, GuiSlider.FormatHelper formatHelper, float minValue, float maxValue, float initialValue
        )
        {
            super(id, string, startVisible);
            this.formatter = formatHelper;
            this.minValue = minValue;
            this.maxValue = maxValue;
            this.initialValue = initialValue;
        }

        public GuiSlider.FormatHelper getFormatter()
        {
            return this.formatter;
        }

        public float getMinValue()
        {
            return this.minValue;
        }

        public float getMaxValue()
        {
            return this.maxValue;
        }

        public float getInitalValue()
        {
            return this.initialValue;
        }
    }
}
