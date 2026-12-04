package net.minecraft.client.gui.inventory;

import com.google.common.collect.Sets;
import java.io.IOException;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.platform.Keyboard;

public abstract class GuiContainer extends GuiScreen
{
    protected static final ResourceLocation inventoryBackground = new ResourceLocation("textures/gui/container/inventory.png");
    protected int xSize = 176;
    protected int ySize = 166;
    public Container inventorySlots;
    protected int guiLeft;
    protected int guiTop;
    private Slot theSlot;
    private Slot clickedSlot;
    private boolean isRightMouseClick;
    private ItemStack draggedStack;
    private int touchUpX;
    private int touchUpY;
    private Slot returningStackDestSlot;
    private long returningStackTime;
    private ItemStack returningStack;
    private Slot currentDragTargetSlot;
    private long dragItemDropDelay;
    protected final Set<Slot> dragSplittingSlots = Sets.newHashSet();
    protected boolean dragSplitting;
    private int dragSplittingLimit;
    private int dragSplittingButton;
    private boolean ignoreMouseUp;
    private int dragSplittingRemnant;
    private long lastClickTime;
    private Slot lastClickSlot;
    private int lastClickButton;
    private boolean doubleClick;
    private ItemStack shiftClickedSlot;

    public GuiContainer(Container inventorySlotsIn)
    {
        this.inventorySlots = inventorySlotsIn;
        this.ignoreMouseUp = true;
    }

    @Override
    public void initGui()
    {
        super.initGui();
        this.mc.thePlayer.openContainer = this.inventorySlots;
        this.guiLeft = (this.width - this.xSize) / 2;
        this.guiTop = (this.height - this.ySize) / 2;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawTransparentBackground();
        int guiLeft = this.guiLeft;
        int guiTop = this.guiTop;
        this.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        super.drawScreen(mouseX, mouseY, partialTicks);
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(guiLeft, guiTop, 0.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        this.theSlot = null;
        int lightmapU = 240;
        int lightmapV = 240;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightmapU / 1.0F, lightmapV / 1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        for (int index = 0; index < this.inventorySlots.inventorySlots.size(); index++)
        {
            Slot slot = this.inventorySlots.inventorySlots.get(index);
            this.drawSlot(slot);

            if (this.isMouseOverSlot(slot, mouseX, mouseY) && slot.canBeHovered())
            {
                this.theSlot = slot;
                GlStateManager.disableLighting();
                GlStateManager.disableDepth();
                int xDisplayPosition = slot.xDisplayPosition;
                int yDisplayPosition = slot.yDisplayPosition;
                GlStateManager.colorMask(true, true, true, false);
                this.drawGradientRect(xDisplayPosition, yDisplayPosition, xDisplayPosition + 16, yDisplayPosition + 16, -2130706433, -2130706433);
                GlStateManager.colorMask(true, true, true, true);
                GlStateManager.enableLighting();
                GlStateManager.enableDepth();
            }
        }

        RenderHelper.disableStandardItemLighting();
        this.drawGuiContainerForegroundLayer(mouseX, mouseY);
        RenderHelper.enableGUIStandardItemLighting();
        InventoryPlayer inventory = this.mc.thePlayer.inventory;
        ItemStack itemStack = this.draggedStack == null ? inventory.getItemStack() : this.draggedStack;

        if (itemStack != null)
        {
            int stackOffsetX = 8;
            int stackOffsetY = this.draggedStack == null ? 8 : 16;
            String altText = null;

            if (this.draggedStack != null && this.isRightMouseClick)
            {
                itemStack = itemStack.copy();
                itemStack.stackSize = MathHelper.ceiling_float_int(itemStack.stackSize / 2.0F);
            }
            else if (this.dragSplitting && this.dragSplittingSlots.size() > 1)
            {
                itemStack = itemStack.copy();
                itemStack.stackSize = this.dragSplittingRemnant;

                if (itemStack.stackSize == 0)
                {
                    altText = "" + EnumChatFormatting.YELLOW + "0";
                }
            }

            this.drawItemStack(itemStack, mouseX - guiLeft - stackOffsetX, mouseY - guiTop - stackOffsetY, altText);
        }

        if (this.returningStack != null)
        {
            float returnProgress = (float)(Minecraft.getSystemTime() - this.returningStackTime) / 100.0F;

            if (returnProgress >= 1.0F)
            {
                returnProgress = 1.0F;
                this.returningStack = null;
            }

            int returnDistanceX = this.returningStackDestSlot.xDisplayPosition - this.touchUpX;
            int returnDistanceY = this.returningStackDestSlot.yDisplayPosition - this.touchUpY;
            int x = this.touchUpX + (int)(returnDistanceX * returnProgress);
            int y = this.touchUpY + (int)(returnDistanceY * returnProgress);
            this.drawItemStack(this.returningStack, x, y, null);
        }

        GlStateManager.popMatrix();

        if (inventory.getItemStack() == null && this.theSlot != null && this.theSlot.getHasStack())
        {
            ItemStack stack = this.theSlot.getStack();
            this.renderToolTip(stack, mouseX, mouseY);
        }

        GlStateManager.enableLighting();
        GlStateManager.enableDepth();
        RenderHelper.enableStandardItemLighting();
    }

    private void drawItemStack(ItemStack stack, int x, int y, String altText)
    {
        GlStateManager.translate(0.0F, 0.0F, 32.0F);
        this.zLevel = 200.0F;
        this.itemRender.zLevel = 200.0F;
        this.itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        this.itemRender.renderItemOverlayIntoGUI(this.fontRendererObj, stack, x, y - (this.draggedStack == null ? 0 : 8), altText);
        this.zLevel = 0.0F;
        this.itemRender.zLevel = 0.0F;
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
    }

    protected abstract void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY);

    private void drawSlot(Slot slotIn)
    {
        int xDisplayPosition = slotIn.xDisplayPosition;
        int yDisplayPosition = slotIn.yDisplayPosition;
        ItemStack stack = slotIn.getStack();
        boolean isDragHighlighted = false;
        boolean skipItemRender = slotIn == this.clickedSlot && this.draggedStack != null && !this.isRightMouseClick;
        ItemStack itemStack = this.mc.thePlayer.inventory.getItemStack();
        String text = null;

        if (slotIn == this.clickedSlot && this.draggedStack != null && this.isRightMouseClick && stack != null)
        {
            stack = stack.copy();
            stack.stackSize /= 2;
        }
        else if (this.dragSplitting && this.dragSplittingSlots.contains(slotIn) && itemStack != null)
        {
            if (this.dragSplittingSlots.size() == 1)
            {
                return;
            }

            if (Container.canAddItemToSlot(slotIn, itemStack, true) && this.inventorySlots.canDragIntoSlot(slotIn))
            {
                stack = itemStack.copy();
                isDragHighlighted = true;
                Container.computeStackSize(
                    this.dragSplittingSlots, this.dragSplittingLimit, stack, slotIn.getStack() == null ? 0 : slotIn.getStack().stackSize
                );

                if (stack.stackSize > stack.getMaxStackSize())
                {
                    text = EnumChatFormatting.YELLOW + "" + stack.getMaxStackSize();
                    stack.stackSize = stack.getMaxStackSize();
                }

                if (stack.stackSize > slotIn.getItemStackLimit(stack))
                {
                    text = EnumChatFormatting.YELLOW + "" + slotIn.getItemStackLimit(stack);
                    stack.stackSize = slotIn.getItemStackLimit(stack);
                }
            }
            else
            {
                this.dragSplittingSlots.remove(slotIn);
                this.updateDragSplitting();
            }
        }

        this.zLevel = 100.0F;
        this.itemRender.zLevel = 100.0F;

        if (stack == null)
        {
            String slotTexture = slotIn.getSlotTexture();

            if (slotTexture != null)
            {
                TextureAtlasSprite atlasSprite = this.mc.getTextureMapBlocks().getAtlasSprite(slotTexture);
                GlStateManager.disableLighting();
                this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
                this.drawTexturedModalRect(xDisplayPosition, yDisplayPosition, atlasSprite, 16, 16);
                GlStateManager.enableLighting();
                skipItemRender = true;
            }
        }

        if (!skipItemRender)
        {
            if (isDragHighlighted)
            {
                drawRect(xDisplayPosition, yDisplayPosition, xDisplayPosition + 16, yDisplayPosition + 16, -2130706433);
            }

            GlStateManager.enableDepth();
            this.itemRender.renderItemAndEffectIntoGUI(stack, xDisplayPosition, yDisplayPosition);
            this.itemRender.renderItemOverlayIntoGUI(this.fontRendererObj, stack, xDisplayPosition, yDisplayPosition, text);
        }

        this.itemRender.zLevel = 0.0F;
        this.zLevel = 0.0F;
    }

    private void updateDragSplitting()
    {
        ItemStack itemStack = this.mc.thePlayer.inventory.getItemStack();

        if (itemStack != null && this.dragSplitting)
        {
            this.dragSplittingRemnant = itemStack.stackSize;

            for (Slot slot : this.dragSplittingSlots)
            {
                ItemStack slotPreviewStack = itemStack.copy();
                int slotStackSize = slot.getStack() == null ? 0 : slot.getStack().stackSize;
                Container.computeStackSize(this.dragSplittingSlots, this.dragSplittingLimit, slotPreviewStack, slotStackSize);

                if (slotPreviewStack.stackSize > slotPreviewStack.getMaxStackSize())
                {
                    slotPreviewStack.stackSize = slotPreviewStack.getMaxStackSize();
                }

                if (slotPreviewStack.stackSize > slot.getItemStackLimit(slotPreviewStack))
                {
                    slotPreviewStack.stackSize = slot.getItemStackLimit(slotPreviewStack);
                }

                this.dragSplittingRemnant = this.dragSplittingRemnant - (slotPreviewStack.stackSize - slotStackSize);
            }
        }
    }

    private Slot getSlotAtPosition(int x, int y)
    {
        for (int index = 0; index < this.inventorySlots.inventorySlots.size(); index++)
        {
            Slot slot = this.inventorySlots.inventorySlots.get(index);

            if (this.isMouseOverSlot(slot, x, y))
            {
                return slot;
            }
        }

        return null;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        boolean isPickBlockButton = mouseButton == this.mc.gameSettings.keyBindPickBlock.getKeyCode() + 100;
        Slot slotAtPosition = this.getSlotAtPosition(mouseX, mouseY);
        long systemTime = Minecraft.getSystemTime();
        this.doubleClick = this.lastClickSlot == slotAtPosition && systemTime - this.lastClickTime < 250L && this.lastClickButton == mouseButton;
        this.ignoreMouseUp = false;

        if (mouseButton == 0 || mouseButton == 1 || isPickBlockButton)
        {
            int guiLeft = this.guiLeft;
            int guiTop = this.guiTop;
            boolean isOutsideGui = mouseX < guiLeft || mouseY < guiTop || mouseX >= guiLeft + this.xSize || mouseY >= guiTop + this.ySize;
            int slotId = -1;

            if (slotAtPosition != null)
            {
                slotId = slotAtPosition.slotNumber;
            }

            if (isOutsideGui)
            {
                slotId = -999;
            }

            if (this.mc.gameSettings.touchscreen && isOutsideGui && this.mc.thePlayer.inventory.getItemStack() == null)
            {
                this.mc.displayGuiScreen(null);
                return;
            }

            if (slotId != -1)
            {
                if (this.mc.gameSettings.touchscreen)
                {
                    if (slotAtPosition != null && slotAtPosition.getHasStack())
                    {
                        this.clickedSlot = slotAtPosition;
                        this.draggedStack = null;
                        this.isRightMouseClick = mouseButton == 1;
                    }
                    else
                    {
                        this.clickedSlot = null;
                    }
                }
                else if (!this.dragSplitting)
                {
                    if (this.mc.thePlayer.inventory.getItemStack() == null)
                    {
                        if (mouseButton == this.mc.gameSettings.keyBindPickBlock.getKeyCode() + 100)
                        {
                            this.handleMouseClick(slotAtPosition, slotId, mouseButton, 3);
                        }
                        else
                        {
                            boolean isShiftClick = slotId != -999 && (Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54));
                            int clickType = 0;

                            if (isShiftClick)
                            {
                                this.shiftClickedSlot = slotAtPosition != null && slotAtPosition.getHasStack() ? slotAtPosition.getStack() : null;
                                clickType = 1;
                            }
                            else if (slotId == -999)
                            {
                                clickType = 4;
                            }

                            this.handleMouseClick(slotAtPosition, slotId, mouseButton, clickType);
                        }

                        this.ignoreMouseUp = true;
                    }
                    else
                    {
                        this.dragSplitting = true;
                        this.dragSplittingButton = mouseButton;
                        this.dragSplittingSlots.clear();

                        if (mouseButton == 0)
                        {
                            this.dragSplittingLimit = 0;
                        }
                        else if (mouseButton == 1)
                        {
                            this.dragSplittingLimit = 1;
                        }
                        else if (mouseButton == this.mc.gameSettings.keyBindPickBlock.getKeyCode() + 100)
                        {
                            this.dragSplittingLimit = 2;
                        }
                    }
                }
            }
        }

        this.lastClickSlot = slotAtPosition;
        this.lastClickTime = systemTime;
        this.lastClickButton = mouseButton;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick)
    {
        Slot slotAtPosition = this.getSlotAtPosition(mouseX, mouseY);
        ItemStack itemStack = this.mc.thePlayer.inventory.getItemStack();

        if (this.clickedSlot != null && this.mc.gameSettings.touchscreen)
        {
            if (clickedMouseButton == 0 || clickedMouseButton == 1)
            {
                if (this.draggedStack == null)
                {
                    if (slotAtPosition != this.clickedSlot && this.clickedSlot.getStack() != null)
                    {
                        this.draggedStack = this.clickedSlot.getStack().copy();
                    }
                }
                else if (this.draggedStack.stackSize > 1 && slotAtPosition != null && Container.canAddItemToSlot(slotAtPosition, this.draggedStack, false))
                {
                    long systemTime = Minecraft.getSystemTime();

                    if (this.currentDragTargetSlot == slotAtPosition)
                    {
                        if (systemTime - this.dragItemDropDelay > 500L)
                        {
                            this.handleMouseClick(this.clickedSlot, this.clickedSlot.slotNumber, 0, 0);
                            this.handleMouseClick(slotAtPosition, slotAtPosition.slotNumber, 1, 0);
                            this.handleMouseClick(this.clickedSlot, this.clickedSlot.slotNumber, 0, 0);
                            this.dragItemDropDelay = systemTime + 750L;
                            this.draggedStack.stackSize--;
                        }
                    }
                    else
                    {
                        this.currentDragTargetSlot = slotAtPosition;
                        this.dragItemDropDelay = systemTime;
                    }
                }
            }
        }
        else if (this.dragSplitting
                 && slotAtPosition != null
                 && itemStack != null
                 && itemStack.stackSize > this.dragSplittingSlots.size()
                 && Container.canAddItemToSlot(slotAtPosition, itemStack, true)
                 && slotAtPosition.isItemValid(itemStack)
                 && this.inventorySlots.canDragIntoSlot(slotAtPosition))
        {
            this.dragSplittingSlots.add(slotAtPosition);
            this.updateDragSplitting();
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state)
    {
        Slot slotAtPosition = this.getSlotAtPosition(mouseX, mouseY);
        int guiLeft = this.guiLeft;
        int guiTop = this.guiTop;
        boolean isOutsideGui = mouseX < guiLeft || mouseY < guiTop || mouseX >= guiLeft + this.xSize || mouseY >= guiTop + this.ySize;
        int slotId = -1;

        if (slotAtPosition != null)
        {
            slotId = slotAtPosition.slotNumber;
        }

        if (isOutsideGui)
        {
            slotId = -999;
        }

        if (this.doubleClick && slotAtPosition != null && state == 0 && this.inventorySlots.canMergeSlot(null, slotAtPosition))
        {
            if (isShiftKeyDown())
            {
                if (slotAtPosition != null && slotAtPosition.inventory != null && this.shiftClickedSlot != null)
                {
                    for (Slot candidateSlot : this.inventorySlots.inventorySlots)
                    {
                        if (candidateSlot != null
                                && candidateSlot.canTakeStack(this.mc.thePlayer)
                                && candidateSlot.getHasStack()
                                && candidateSlot.inventory == slotAtPosition.inventory
                                && Container.canAddItemToSlot(candidateSlot, this.shiftClickedSlot, true))
                        {
                            this.handleMouseClick(candidateSlot, candidateSlot.slotNumber, state, 1);
                        }
                    }
                }
            }
            else
            {
                this.handleMouseClick(slotAtPosition, slotId, state, 6);
            }

            this.doubleClick = false;
            this.lastClickTime = 0L;
        }
        else
        {
            if (this.dragSplitting && this.dragSplittingButton != state)
            {
                this.dragSplitting = false;
                this.dragSplittingSlots.clear();
                this.ignoreMouseUp = true;
                return;
            }

            if (this.ignoreMouseUp)
            {
                this.ignoreMouseUp = false;
                return;
            }

            if (this.clickedSlot != null && this.mc.gameSettings.touchscreen)
            {
                if (state == 0 || state == 1)
                {
                    if (this.draggedStack == null && slotAtPosition != this.clickedSlot)
                    {
                        this.draggedStack = this.clickedSlot.getStack();
                    }

                    boolean canAddItemToSlot = Container.canAddItemToSlot(slotAtPosition, this.draggedStack, false);

                    if (slotId != -1 && this.draggedStack != null && canAddItemToSlot)
                    {
                        this.handleMouseClick(this.clickedSlot, this.clickedSlot.slotNumber, state, 0);
                        this.handleMouseClick(slotAtPosition, slotId, 0, 0);

                        if (this.mc.thePlayer.inventory.getItemStack() != null)
                        {
                            this.handleMouseClick(this.clickedSlot, this.clickedSlot.slotNumber, state, 0);
                            this.touchUpX = mouseX - guiLeft;
                            this.touchUpY = mouseY - guiTop;
                            this.returningStackDestSlot = this.clickedSlot;
                            this.returningStack = this.draggedStack;
                            this.returningStackTime = Minecraft.getSystemTime();
                        }
                        else
                        {
                            this.returningStack = null;
                        }
                    }
                    else if (this.draggedStack != null)
                    {
                        this.touchUpX = mouseX - guiLeft;
                        this.touchUpY = mouseY - guiTop;
                        this.returningStackDestSlot = this.clickedSlot;
                        this.returningStack = this.draggedStack;
                        this.returningStackTime = Minecraft.getSystemTime();
                    }

                    this.draggedStack = null;
                    this.clickedSlot = null;
                }
            }
            else if (this.dragSplitting && !this.dragSplittingSlots.isEmpty())
            {
                this.handleMouseClick(null, -999, Container.getDragClickButton(0, this.dragSplittingLimit), 5);

                for (Slot dragSplitSlot : this.dragSplittingSlots)
                {
                    this.handleMouseClick(dragSplitSlot, dragSplitSlot.slotNumber, Container.getDragClickButton(1, this.dragSplittingLimit), 5);
                }

                this.handleMouseClick(null, -999, Container.getDragClickButton(2, this.dragSplittingLimit), 5);
            }
            else if (this.mc.thePlayer.inventory.getItemStack() != null)
            {
                if (state == this.mc.gameSettings.keyBindPickBlock.getKeyCode() + 100)
                {
                    this.handleMouseClick(slotAtPosition, slotId, state, 3);
                }
                else
                {
                    boolean isShiftClick = slotId != -999 && (Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54));

                    if (isShiftClick)
                    {
                        this.shiftClickedSlot = slotAtPosition != null && slotAtPosition.getHasStack() ? slotAtPosition.getStack() : null;
                    }

                    this.handleMouseClick(slotAtPosition, slotId, state, isShiftClick ? 1 : 0);
                }
            }
        }

        if (this.mc.thePlayer.inventory.getItemStack() == null)
        {
            this.lastClickTime = 0L;
        }

        this.dragSplitting = false;
    }

    private boolean isMouseOverSlot(Slot slotIn, int mouseX, int mouseY)
    {
        return this.isPointInRegion(slotIn.xDisplayPosition, slotIn.yDisplayPosition, 16, 16, mouseX, mouseY);
    }

    protected boolean isPointInRegion(int left, int top, int right, int bottom, int pointX, int pointY)
    {
        int guiLeft = this.guiLeft;
        int guiTop = this.guiTop;
        pointX -= guiLeft;
        pointY -= guiTop;
        return pointX >= left - 1
               && pointX < left + right + 1
               && pointY >= top - 1
               && pointY < top + bottom + 1;
    }

    protected void handleMouseClick(Slot slotIn, int slotId, int clickedButton, int clickType)
    {
        if (slotIn != null)
        {
            slotId = slotIn.slotNumber;
        }

        this.mc
        .playerController
        .windowClick(this.inventorySlots.windowId, slotId, clickedButton, clickType, this.mc.thePlayer);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (keyCode == 1 || keyCode == this.mc.gameSettings.keyBindInventory.getKeyCode())
        {
            this.mc.thePlayer.closeScreen();
        }

        this.checkHotbarKeys(keyCode);

        if (this.theSlot != null && this.theSlot.getHasStack())
        {
            if (keyCode == this.mc.gameSettings.keyBindPickBlock.getKeyCode())
            {
                this.handleMouseClick(this.theSlot, this.theSlot.slotNumber, 0, 3);
            }
            else if (keyCode == this.mc.gameSettings.keyBindDrop.getKeyCode())
            {
                this.handleMouseClick(this.theSlot, this.theSlot.slotNumber, isCtrlKeyDown() ? 1 : 0, 4);
            }
        }
    }

    protected boolean checkHotbarKeys(int keyCode)
    {
        if (this.mc.thePlayer.inventory.getItemStack() == null && this.theSlot != null)
        {
            for (int index = 0; index < 9; index++)
            {
                if (keyCode == this.mc.gameSettings.keyBindsHotbar[index].getKeyCode())
                {
                    this.handleMouseClick(this.theSlot, this.theSlot.slotNumber, index, 2);
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public void onGuiClosed()
    {
        if (this.mc.thePlayer != null)
        {
            this.inventorySlots.onContainerClosed(this.mc.thePlayer);
        }
    }

    @Override
    public boolean doesGuiPauseGame()
    {
        return false;
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();

        if (!this.mc.thePlayer.isEntityAlive() || this.mc.thePlayer.isDead)
        {
            this.mc.thePlayer.closeScreen();
        }
    }
}
