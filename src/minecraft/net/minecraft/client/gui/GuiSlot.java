package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.platform.Mouse;
import org.lwjgl.opengl.GL11;

public abstract class GuiSlot
{
    /** 26.3 darkens the band a list scrolls in, and draws a thin light and dark line above and below it. */
    private static final ResourceLocation LIST_BACKGROUND = new ResourceLocation("textures/gui/menu_list_background.png");
    private static final ResourceLocation INWORLD_LIST_BACKGROUND = new ResourceLocation("textures/gui/inworld_menu_list_background.png");
    private static final ResourceLocation HEADER_SEPARATOR = new ResourceLocation("textures/gui/header_separator.png");
    private static final ResourceLocation FOOTER_SEPARATOR = new ResourceLocation("textures/gui/footer_separator.png");
    private static final ResourceLocation INWORLD_HEADER_SEPARATOR = new ResourceLocation("textures/gui/inworld_header_separator.png");
    private static final ResourceLocation INWORLD_FOOTER_SEPARATOR = new ResourceLocation("textures/gui/inworld_footer_separator.png");
    private static final ResourceLocation SCROLLER = new ResourceLocation("textures/gui/sprites/widget/scroller.png");
    private static final ResourceLocation SCROLLER_BACKGROUND = new ResourceLocation("textures/gui/sprites/widget/scroller_background.png");
    /** 26.3 frames the chosen entry in white, around a black fill. */
    private static final int SELECTION_OUTLINE_COLOR = 0xFFFFFFFF;
    private static final int SELECTION_FILL_COLOR = 0xFF000000;
    protected final Minecraft mc;
    protected int width;
    protected int height;
    protected int top;
    protected int bottom;
    protected int right;
    protected int left;
    protected final int slotHeight;
    private int scrollUpButtonID;
    private int scrollDownButtonID;
    protected int mouseX;
    protected int mouseY;
    protected boolean centerListVertically = true;
    protected int initialClickY = -2;
    protected float scrollMultiplier;
    protected float amountScrolled;
    protected int selectedElement = -1;
    protected long lastClicked;
    protected boolean visible = true;
    protected boolean showSelectionBox = true;
    protected boolean hasListHeader;
    protected int headerPadding;
    private boolean enabled = true;

    public GuiSlot(Minecraft mcIn, int width, int height, int topIn, int bottomIn, int slotHeightIn)
    {
        this.mc = mcIn;
        this.width = width;
        this.height = height;
        this.top = topIn;
        this.bottom = bottomIn;
        this.slotHeight = slotHeightIn;
        this.left = 0;
        this.right = width;
    }

    public void setDimensions(int widthIn, int heightIn, int topIn, int bottomIn)
    {
        this.width = widthIn;
        this.height = heightIn;
        this.top = topIn;
        this.bottom = bottomIn;
        this.left = 0;
        this.right = widthIn;
    }

    public void setShowSelectionBox(boolean showSelectionBoxIn)
    {
        this.showSelectionBox = showSelectionBoxIn;
    }

    protected void setHasListHeader(boolean hasListHeaderIn, int headerPaddingIn)
    {
        this.hasListHeader = hasListHeaderIn;
        this.headerPadding = headerPaddingIn;

        if (!hasListHeaderIn)
        {
            this.headerPadding = 0;
        }
    }

    protected abstract int getSize();

    protected abstract void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY);

    protected abstract boolean isSelected(int slotIndex);

    protected int getContentHeight()
    {
        return this.getSize() * this.slotHeight + this.headerPadding;
    }

    protected abstract void drawBackground();

    /**
     * Called for a list slot scrolled outside the visible area, with its index, the list's inner left x and the slot's
     * y.
     */
    protected void updateItemPos(int slotIndex, int slotLeft, int slotTop)
    {
    }

    protected abstract void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn);

    protected void drawListHeader(int insideLeft, int insideTop, Tessellator tessellatorIn)
    {
    }

    protected void clickedHeader(int relativeMouseX, int relativeMouseY)
    {
    }

    protected void renderDecorations(int mouseXIn, int mouseYIn)
    {
    }

    public int getSlotIndexFromScreenCoords(int posX, int posY)
    {
        int listLeft = this.left + this.width / 2 - this.getListWidth() / 2;
        int listRight = this.left + this.width / 2 + this.getListWidth() / 2;
        int contentY = posY - this.top - this.headerPadding + (int)this.amountScrolled - 4;
        int slotIndex = contentY / this.slotHeight;
        return posX < this.getScrollBarX() && posX >= listLeft && posX <= listRight && slotIndex >= 0 && contentY >= 0 && slotIndex < this.getSize() ? slotIndex : -1;
    }

    public void registerScrollButtons(int scrollUpButtonIDIn, int scrollDownButtonIDIn)
    {
        this.scrollUpButtonID = scrollUpButtonIDIn;
        this.scrollDownButtonID = scrollDownButtonIDIn;
    }

    protected void bindAmountScrolled()
    {
        this.amountScrolled = MathHelper.clamp_float(this.amountScrolled, 0.0F, this.getMaxScroll());
    }

    public int getMaxScroll()
    {
        return Math.max(0, this.getContentHeight() - (this.bottom - this.top - 4));
    }

    public int getAmountScrolled()
    {
        return (int)this.amountScrolled;
    }

    public boolean isMouseYWithinSlotBounds(int mouseYIn)
    {
        return mouseYIn >= this.top
               && mouseYIn <= this.bottom
               && this.mouseX >= this.left
               && this.mouseX <= this.right;
    }

    public void scrollBy(int amount)
    {
        this.amountScrolled += amount;
        this.bindAmountScrolled();
        this.initialClickY = -2;
    }

    public void actionPerformed(GuiButton button)
    {
        if (button.enabled)
        {
            if (button.id == this.scrollUpButtonID)
            {
                this.amountScrolled = this.amountScrolled - this.slotHeight * 2 / 3;
                this.initialClickY = -2;
                this.bindAmountScrolled();
            }
            else if (button.id == this.scrollDownButtonID)
            {
                this.amountScrolled = this.amountScrolled + this.slotHeight * 2 / 3;
                this.initialClickY = -2;
                this.bindAmountScrolled();
            }
        }
    }

    /**
     * Draw the list the way 26.3 does: the screen background, a darker band for the list, the entries clipped to
     * the band, a separator line above and below it, and the scroll bar sprites.
     *
     * Parameters:
     *     Mandatory:
     *         - mouseXIn (int): Mouse x in GUI pixels.
     *         - mouseYIn (int): Mouse y in GUI pixels.
     *         - partialTicks (float): Part of a tick since the last one.
     */
    public void drawScreen(int mouseXIn, int mouseYIn, float partialTicks)
    {
        if (!this.visible)
        {
            return;
        }

        this.mouseX = mouseXIn;
        this.mouseY = mouseYIn;
        this.drawBackground();
        this.bindAmountScrolled();
        boolean isInWorld = this.mc.theWorld != null;
        int listWidth = this.right - this.left;
        Gui.drawTexture(
            isInWorld ? INWORLD_LIST_BACKGROUND : LIST_BACKGROUND,
            this.left,
            this.top,
            this.right,
            this.bottom + (int)this.amountScrolled,
            listWidth,
            this.bottom - this.top,
            32,
            32
        );
        int insideLeft = this.left + this.width / 2 - this.getListWidth() / 2 + 2;
        int insideTop = this.top + 4 - (int)this.amountScrolled;
        int scale = new ScaledResolution(this.mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(this.left * scale, this.mc.displayHeight - this.bottom * scale, listWidth * scale, (this.bottom - this.top) * scale);

        if (this.hasListHeader)
        {
            this.drawListHeader(insideLeft, insideTop, Tessellator.getInstance());
        }

        this.drawSelectionBox(insideLeft, insideTop, mouseXIn, mouseYIn);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GlStateManager.disableDepth();
        Gui.drawTexture(isInWorld ? INWORLD_HEADER_SEPARATOR : HEADER_SEPARATOR, this.left, this.top - 2, 0, 0, listWidth, 2, 32, 2);
        Gui.drawTexture(isInWorld ? INWORLD_FOOTER_SEPARATOR : FOOTER_SEPARATOR, this.left, this.bottom, 0, 0, listWidth, 2, 32, 2);
        int maxScroll = this.getMaxScroll();

        if (maxScroll > 0)
        {
            int listHeight = this.bottom - this.top;
            int scrollerHeight = MathHelper.clamp_int(listHeight * listHeight / this.getContentHeight(), 32, listHeight - 8);
            int scrollerY = Math.max(this.top, (int)this.amountScrolled * (listHeight - scrollerHeight) / maxScroll + this.top);
            this.drawScrollBarSprite(SCROLLER_BACKGROUND, this.top, listHeight);
            this.drawScrollBarSprite(SCROLLER, scrollerY, scrollerHeight);
        }

        this.renderDecorations(mouseXIn, mouseYIn);
    }

    /**
     * Draw a 6 by 32 scroll bar sprite at any height the way 26.3's nine-slice with a 1 pixel border does: the top
     * and bottom rows stay as they are and the rows between stretch.
     *
     * Parameters:
     *     Mandatory:
     *         - sprite (ResourceLocation): SCROLLER or SCROLLER_BACKGROUND.
     *         - y (int): Top edge on the screen.
     *         - height (int): Height on the screen.
     */
    private void drawScrollBarSprite(ResourceLocation sprite, int y, int height)
    {
        int x = this.getScrollBarX();
        this.mc.getTextureManager().bindTexture(sprite);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 6, 1, 6, 32);
        Gui.drawScaledCustomSizeModalRect(x, y + 1, 0, 1, 6, 30, 6, height - 2, 6, 32);
        Gui.drawModalRectWithCustomSizedTexture(x, y + height - 1, 0, 31, 6, 1, 6, 32);
    }

    public void handleMouseInput()
    {
        if (this.isMouseYWithinSlotBounds(this.mouseY))
        {
            if (Mouse.getEventButton() == 0
                    && Mouse.getEventButtonState()
                    && this.mouseY >= this.top
                    && this.mouseY <= this.bottom)
            {
                int listLeft = (this.width - this.getListWidth()) / 2;
                int listRight = (this.width + this.getListWidth()) / 2;
                int contentY = this.mouseY - this.top - this.headerPadding + (int)this.amountScrolled - 4;
                int slotIndex = contentY / this.slotHeight;

                if (slotIndex < this.getSize() && this.mouseX >= listLeft && this.mouseX <= listRight && slotIndex >= 0 && contentY >= 0)
                {
                    this.elementClicked(slotIndex, false, this.mouseX, this.mouseY);
                    this.selectedElement = slotIndex;
                }
                else if (this.mouseX >= listLeft && this.mouseX <= listRight && contentY < 0)
                {
                    this.clickedHeader(this.mouseX - listLeft, this.mouseY - this.top + (int)this.amountScrolled - 4);
                }
            }

            if (!Mouse.isButtonDown(0) || !this.getEnabled())
            {
                this.initialClickY = -1;
            }
            else if (this.initialClickY == -1)
            {
                boolean shouldTrackDrag = true;

                if (this.mouseY >= this.top && this.mouseY <= this.bottom)
                {
                    int pressListLeft = (this.width - this.getListWidth()) / 2;
                    int pressListRight = (this.width + this.getListWidth()) / 2;
                    int pressContentY = this.mouseY - this.top - this.headerPadding + (int)this.amountScrolled - 4;
                    int pressedSlotIndex = pressContentY / this.slotHeight;

                    if (pressedSlotIndex < this.getSize() && this.mouseX >= pressListLeft && this.mouseX <= pressListRight && pressedSlotIndex >= 0 && pressContentY >= 0)
                    {
                        boolean isDoubleClick = pressedSlotIndex == this.selectedElement && Minecraft.getSystemTime() - this.lastClicked < 250L;
                        this.elementClicked(pressedSlotIndex, isDoubleClick, this.mouseX, this.mouseY);
                        this.selectedElement = pressedSlotIndex;
                        this.lastClicked = Minecraft.getSystemTime();
                    }
                    else if (this.mouseX >= pressListLeft && this.mouseX <= pressListRight && pressContentY < 0)
                    {
                        this.clickedHeader(this.mouseX - pressListLeft, this.mouseY - this.top + (int)this.amountScrolled - 4);
                        shouldTrackDrag = false;
                    }

                    int scrollBarX = this.getScrollBarX();
                    int scrollBarRight = scrollBarX + 6;

                    if (this.mouseX >= scrollBarX && this.mouseX <= scrollBarRight)
                    {
                        this.scrollMultiplier = -1.0F;
                        int maxScroll = this.getMaxScroll();

                        if (maxScroll < 1)
                        {
                            maxScroll = 1;
                        }

                        int scrollBarHeight = (int)((float)((this.bottom - this.top) * (this.bottom - this.top)) / this.getContentHeight());
                        scrollBarHeight = MathHelper.clamp_int(scrollBarHeight, 32, this.bottom - this.top - 8);
                        this.scrollMultiplier = this.scrollMultiplier / ((float)(this.bottom - this.top - scrollBarHeight) / maxScroll);
                    }
                    else
                    {
                        this.scrollMultiplier = 1.0F;
                    }

                    if (shouldTrackDrag)
                    {
                        this.initialClickY = this.mouseY;
                    }
                    else
                    {
                        this.initialClickY = -2;
                    }
                }
                else
                {
                    this.initialClickY = -2;
                }
            }
            else if (this.initialClickY >= 0)
            {
                this.amountScrolled = this.amountScrolled - (this.mouseY - this.initialClickY) * this.scrollMultiplier;
                this.initialClickY = this.mouseY;
            }

            int eventDWheel = Mouse.getEventDWheel();

            if (eventDWheel != 0)
            {
                if (eventDWheel > 0)
                {
                    eventDWheel = -1;
                }
                else if (eventDWheel < 0)
                {
                    eventDWheel = 1;
                }

                this.amountScrolled = this.amountScrolled + eventDWheel * this.slotHeight / 2;
            }
        }
    }

    public void setEnabled(boolean enabledIn)
    {
        this.enabled = enabledIn;
    }

    public boolean getEnabled()
    {
        return this.enabled;
    }

    public int getListWidth()
    {
        return 220;
    }

    protected void drawSelectionBox(int insideLeft, int insideTop, int mouseXIn, int mouseYIn)
    {
        int size = this.getSize();

        for (int index = 0; index < size; index++)
        {
            int slotTop = insideTop + index * this.slotHeight + this.headerPadding;
            int slotInnerHeight = this.slotHeight - 4;

            if (slotTop > this.bottom || slotTop + slotInnerHeight < this.top)
            {
                this.updateItemPos(index, insideLeft, slotTop);
            }

            if (this.showSelectionBox && this.isSelected(index))
            {
                int boxLeft = this.left + this.width / 2 - this.getListWidth() / 2;
                int boxRight = this.left + this.width / 2 + this.getListWidth() / 2;
                Gui.drawRect(boxLeft, slotTop - 2, boxRight, slotTop + slotInnerHeight + 2, SELECTION_OUTLINE_COLOR);
                Gui.drawRect(boxLeft + 1, slotTop - 1, boxRight - 1, slotTop + slotInnerHeight + 1, SELECTION_FILL_COLOR);
            }

            this.drawSlot(index, insideLeft, slotTop, slotInnerHeight, mouseXIn, mouseYIn);
        }
    }

    protected int getScrollBarX()
    {
        return this.width / 2 + 124;
    }

    public void setSlotXBoundsFromLeft(int leftIn)
    {
        this.left = leftIn;
        this.right = leftIn + this.width;
    }

    public int getSlotHeight()
    {
        return this.slotHeight;
    }
}
