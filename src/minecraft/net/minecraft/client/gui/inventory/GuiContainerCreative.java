package net.minecraft.client.gui.inventory;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.platform.Keyboard;
import net.minecraft.client.platform.Mouse;

public class GuiContainerCreative extends InventoryEffectRenderer
{
    private static final ResourceLocation creativeInventoryTabs = new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
    private static InventoryBasic basicInventory = new InventoryBasic("tmp", true, 45);
    private static int selectedTabIndex = CreativeTabs.tabBlock.getTabIndex();
    private float currentScroll;
    private boolean isScrolling;
    private boolean wasClicking;
    private GuiTextField searchField;
    private List<Slot> originalSlots;
    private Slot destroyItemSlot;
    private boolean clearSearch;
    private CreativeCrafting listener;

    public GuiContainerCreative(EntityPlayer player)
    {
        super(new GuiContainerCreative.ContainerCreative(player));
        player.openContainer = this.inventorySlots;
        this.allowUserInput = true;
        this.ySize = 136;
        this.xSize = 195;
    }

    @Override
    public void updateScreen()
    {
        if (!this.mc.playerController.isInCreativeMode())
        {
            this.mc.displayGuiScreen(new GuiInventory(this.mc.thePlayer));
        }

        this.updateActivePotionEffects();
    }

    @Override
    protected void handleMouseClick(Slot slotIn, int slotId, int clickedButton, int clickType)
    {
        this.clearSearch = true;
        boolean isShiftClick = clickType == 1;
        clickType = slotId == -999 && clickType == 0 ? 4 : clickType;

        if (slotIn == null && selectedTabIndex != CreativeTabs.tabInventory.getTabIndex() && clickType != 5)
        {
            InventoryPlayer inventory = this.mc.thePlayer.inventory;

            if (inventory.getItemStack() != null)
            {
                if (clickedButton == 0)
                {
                    this.mc.thePlayer.dropPlayerItemWithRandomChoice(inventory.getItemStack(), true);
                    this.mc.playerController.sendPacketDropItem(inventory.getItemStack());
                    inventory.setItemStack(null);
                }

                if (clickedButton == 1)
                {
                    ItemStack itemStack = inventory.getItemStack().splitStack(1);
                    this.mc.thePlayer.dropPlayerItemWithRandomChoice(itemStack, true);
                    this.mc.playerController.sendPacketDropItem(itemStack);

                    if (inventory.getItemStack().stackSize == 0)
                    {
                        inventory.setItemStack(null);
                    }
                }
            }
        }
        else if (slotIn == this.destroyItemSlot && isShiftClick)
        {
            for (int index = 0; index < this.mc.thePlayer.inventoryContainer.getInventory().size(); index++)
            {
                this.mc.playerController.sendSlotPacket(null, index);
            }
        }
        else if (selectedTabIndex == CreativeTabs.tabInventory.getTabIndex())
        {
            if (slotIn == this.destroyItemSlot)
            {
                this.mc.thePlayer.inventory.setItemStack(null);
            }
            else if (clickType == 4 && slotIn != null && slotIn.getHasStack())
            {
                ItemStack takenStack = slotIn.decrStackSize(clickedButton == 0 ? 1 : slotIn.getStack().getMaxStackSize());
                this.mc.thePlayer.dropPlayerItemWithRandomChoice(takenStack, true);
                this.mc.playerController.sendPacketDropItem(takenStack);
            }
            else if (clickType == 4 && this.mc.thePlayer.inventory.getItemStack() != null)
            {
                this.mc.thePlayer.dropPlayerItemWithRandomChoice(this.mc.thePlayer.inventory.getItemStack(), true);
                this.mc.playerController.sendPacketDropItem(this.mc.thePlayer.inventory.getItemStack());
                this.mc.thePlayer.inventory.setItemStack(null);
            }
            else
            {
                this.mc
                .thePlayer
                .inventoryContainer
                .slotClick(
                    slotIn == null ? slotId : ((GuiContainerCreative.CreativeSlot)slotIn).slot.slotNumber,
                    clickedButton,
                    clickType,
                    this.mc.thePlayer
                );
                this.mc.thePlayer.inventoryContainer.detectAndSendChanges();
            }
        }
        else if (clickType != 5 && slotIn.inventory == basicInventory)
        {
            InventoryPlayer playerInventory = this.mc.thePlayer.inventory;
            ItemStack heldStack = playerInventory.getItemStack();
            ItemStack stack = slotIn.getStack();

            if (clickType == 2)
            {
                if (stack != null && clickedButton >= 0 && clickedButton < 9)
                {
                    ItemStack hotbarStack = stack.copy();
                    hotbarStack.stackSize = hotbarStack.getMaxStackSize();
                    this.mc.thePlayer.inventory.setInventorySlotContents(clickedButton, hotbarStack);
                    this.mc.thePlayer.inventoryContainer.detectAndSendChanges();
                }

                return;
            }

            if (clickType == 3)
            {
                if (playerInventory.getItemStack() == null && slotIn.getHasStack())
                {
                    ItemStack pickedStack = slotIn.getStack().copy();
                    pickedStack.stackSize = pickedStack.getMaxStackSize();
                    playerInventory.setItemStack(pickedStack);
                }

                return;
            }

            if (clickType == 4)
            {
                if (stack != null)
                {
                    ItemStack droppedCopy = stack.copy();
                    droppedCopy.stackSize = clickedButton == 0 ? 1 : droppedCopy.getMaxStackSize();
                    this.mc.thePlayer.dropPlayerItemWithRandomChoice(droppedCopy, true);
                    this.mc.playerController.sendPacketDropItem(droppedCopy);
                }

                return;
            }

            if (heldStack != null && stack != null && heldStack.isItemEqual(stack))
            {
                if (clickedButton == 0)
                {
                    if (isShiftClick)
                    {
                        heldStack.stackSize = heldStack.getMaxStackSize();
                    }
                    else if (heldStack.stackSize < heldStack.getMaxStackSize())
                    {
                        heldStack.stackSize++;
                    }
                }
                else if (heldStack.stackSize <= 1)
                {
                    playerInventory.setItemStack(null);
                }
                else
                {
                    heldStack.stackSize--;
                }
            }
            else if (stack != null && heldStack == null)
            {
                playerInventory.setItemStack(ItemStack.copyItemStack(stack));
                heldStack = playerInventory.getItemStack();

                if (isShiftClick)
                {
                    heldStack.stackSize = heldStack.getMaxStackSize();
                }
            }
            else
            {
                playerInventory.setItemStack(null);
            }
        }
        else
        {
            this.inventorySlots
            .slotClick(slotIn == null ? slotId : slotIn.slotNumber, clickedButton, clickType, this.mc.thePlayer);

            if (Container.getDragEvent(clickedButton) == 2)
            {
                for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
                {
                    this.mc.playerController.sendSlotPacket(this.inventorySlots.getSlot(45 + hotbarSlot).getStack(), 36 + hotbarSlot);
                }
            }
            else if (slotIn != null)
            {
                ItemStack slotStack = this.inventorySlots.getSlot(slotIn.slotNumber).getStack();
                this.mc.playerController.sendSlotPacket(slotStack, slotIn.slotNumber - this.inventorySlots.inventorySlots.size() + 9 + 36);
            }
        }
    }

    @Override
    protected void updateActivePotionEffects()
    {
        int guiLeft = this.guiLeft;
        super.updateActivePotionEffects();

        if (this.searchField != null && this.guiLeft != guiLeft)
        {
            this.searchField.xPosition = this.guiLeft + 82;
        }
    }

    @Override
    public void initGui()
    {
        if (this.mc.playerController.isInCreativeMode())
        {
            super.initGui();
            this.buttonList.clear();
            Keyboard.enableRepeatEvents(true);
            this.searchField = new GuiTextField(
                0, this.fontRendererObj, this.guiLeft + 82, this.guiTop + 6, 89, this.fontRendererObj.FONT_HEIGHT
            );
            this.searchField.setMaxStringLength(15);
            this.searchField.setEnableBackgroundDrawing(false);
            this.searchField.setVisible(false);
            this.searchField.setTextColor(16777215);
            int previousTabIndex = selectedTabIndex;
            selectedTabIndex = -1;
            this.setCurrentCreativeTab(CreativeTabs.creativeTabArray[previousTabIndex]);
            this.listener = new CreativeCrafting(this.mc);
            this.mc.thePlayer.inventoryContainer.onCraftGuiOpened(this.listener);
        }
        else
        {
            this.mc.displayGuiScreen(new GuiInventory(this.mc.thePlayer));
        }
    }

    @Override
    public void onGuiClosed()
    {
        super.onGuiClosed();

        if (this.mc.thePlayer != null && this.mc.thePlayer.inventory != null)
        {
            this.mc.thePlayer.inventoryContainer.removeCraftingFromCrafters(this.listener);
        }

        Keyboard.enableRepeatEvents(false);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (selectedTabIndex != CreativeTabs.tabAllSearch.getTabIndex())
        {
            if (GameSettings.isKeyDown(this.mc.gameSettings.keyBindChat))
            {
                this.setCurrentCreativeTab(CreativeTabs.tabAllSearch);
            }
            else
            {
                super.keyTyped(typedChar, keyCode);
            }
        }
        else
        {
            if (this.clearSearch)
            {
                this.clearSearch = false;
                this.searchField.setText("");
            }

            if (!this.checkHotbarKeys(keyCode))
            {
                if (this.searchField.textboxKeyTyped(typedChar, keyCode))
                {
                    this.updateCreativeSearch();
                }
                else
                {
                    super.keyTyped(typedChar, keyCode);
                }
            }
        }
    }

    private void updateCreativeSearch()
    {
        GuiContainerCreative.ContainerCreative guicontainercreative$containercreative = (GuiContainerCreative.ContainerCreative)this.inventorySlots;
        guicontainercreative$containercreative.itemList.clear();

        for (Item item : Item.itemRegistry)
        {
            if (item != null && item.getCreativeTab() != null)
            {
                item.getSubItems(item, null, guicontainercreative$containercreative.itemList);
            }
        }

        for (Enchantment enchantment : Enchantment.enchantmentsBookList)
        {
            if (enchantment != null && enchantment.type != null)
            {
                Items.enchanted_book.getAll(enchantment, guicontainercreative$containercreative.itemList);
            }
        }

        Iterator<ItemStack> iterator = guicontainercreative$containercreative.itemList.iterator();
        String string = this.searchField.getText().toLowerCase();

        while (iterator.hasNext())
        {
            ItemStack itemStack = iterator.next();
            boolean matchesSearch = false;

            for (String text : itemStack.getTooltip(this.mc.thePlayer, this.mc.gameSettings.advancedItemTooltips))
            {
                if (EnumChatFormatting.getTextWithoutFormattingCodes(text).toLowerCase().contains(string))
                {
                    matchesSearch = true;
                    break;
                }
            }

            if (!matchesSearch)
            {
                iterator.remove();
            }
        }

        this.currentScroll = 0.0F;
        guicontainercreative$containercreative.scrollTo(0.0F);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        CreativeTabs creativeTabs = CreativeTabs.creativeTabArray[selectedTabIndex];

        if (creativeTabs.drawInForegroundOfTab())
        {
            GlStateManager.disableBlend();
            this.fontRendererObj.drawString(I18n.format(creativeTabs.getTranslatedTabLabel()), 8, 6, 4210752);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        if (mouseButton == 0)
        {
            int guiMouseX = mouseX - this.guiLeft;
            int guiMouseY = mouseY - this.guiTop;

            for (CreativeTabs creativeTabs : CreativeTabs.creativeTabArray)
            {
                if (this.isMouseOverTab(creativeTabs, guiMouseX, guiMouseY))
                {
                    return;
                }
            }
        }

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state)
    {
        if (state == 0)
        {
            int guiMouseX = mouseX - this.guiLeft;
            int guiMouseY = mouseY - this.guiTop;

            for (CreativeTabs creativeTabs : CreativeTabs.creativeTabArray)
            {
                if (this.isMouseOverTab(creativeTabs, guiMouseX, guiMouseY))
                {
                    this.setCurrentCreativeTab(creativeTabs);
                    return;
                }
            }
        }

        super.mouseReleased(mouseX, mouseY, state);
    }

    private boolean needsScrollBars()
    {
        return selectedTabIndex != CreativeTabs.tabInventory.getTabIndex()
               && CreativeTabs.creativeTabArray[selectedTabIndex].shouldHidePlayerInventory()
               && ((GuiContainerCreative.ContainerCreative)this.inventorySlots).canScroll();
    }

    private void setCurrentCreativeTab(CreativeTabs tab)
    {
        int previousTabIndex = selectedTabIndex;
        selectedTabIndex = tab.getTabIndex();
        GuiContainerCreative.ContainerCreative guicontainercreative$containercreative = (GuiContainerCreative.ContainerCreative)this.inventorySlots;
        this.dragSplittingSlots.clear();
        guicontainercreative$containercreative.itemList.clear();
        tab.displayAllReleventItems(guicontainercreative$containercreative.itemList);

        if (tab == CreativeTabs.tabInventory)
        {
            Container inventoryContainer = this.mc.thePlayer.inventoryContainer;

            if (this.originalSlots == null)
            {
                this.originalSlots = guicontainercreative$containercreative.inventorySlots;
            }

            guicontainercreative$containercreative.inventorySlots = Lists.newArrayList();

            for (int index = 0; index < inventoryContainer.inventorySlots.size(); index++)
            {
                Slot slot = new GuiContainerCreative.CreativeSlot(inventoryContainer.inventorySlots.get(index), index);
                guicontainercreative$containercreative.inventorySlots.add(slot);

                if (index >= 5 && index < 9)
                {
                    int armorIndex = index - 5;
                    int armorColumn = armorIndex / 2;
                    int armorRow = armorIndex % 2;
                    slot.xDisplayPosition = 9 + armorColumn * 54;
                    slot.yDisplayPosition = 6 + armorRow * 27;
                }
                else if (index >= 0 && index < 5)
                {
                    slot.yDisplayPosition = -2000;
                    slot.xDisplayPosition = -2000;
                }
                else if (index < inventoryContainer.inventorySlots.size())
                {
                    int storageIndex = index - 9;
                    int storageColumn = storageIndex % 9;
                    int storageRow = storageIndex / 9;
                    slot.xDisplayPosition = 9 + storageColumn * 18;

                    if (index >= 36)
                    {
                        slot.yDisplayPosition = 112;
                    }
                    else
                    {
                        slot.yDisplayPosition = 54 + storageRow * 18;
                    }
                }
            }

            this.destroyItemSlot = new Slot(basicInventory, 0, 173, 112);
            guicontainercreative$containercreative.inventorySlots.add(this.destroyItemSlot);
        }
        else if (previousTabIndex == CreativeTabs.tabInventory.getTabIndex())
        {
            guicontainercreative$containercreative.inventorySlots = this.originalSlots;
            this.originalSlots = null;
        }

        if (this.searchField != null)
        {
            if (tab == CreativeTabs.tabAllSearch)
            {
                this.searchField.setVisible(true);
                this.searchField.setCanLoseFocus(false);
                this.searchField.setFocused(true);
                this.searchField.setText("");
                this.updateCreativeSearch();
            }
            else
            {
                this.searchField.setVisible(false);
                this.searchField.setCanLoseFocus(true);
                this.searchField.setFocused(false);
            }
        }

        this.currentScroll = 0.0F;
        guicontainercreative$containercreative.scrollTo(0.0F);
    }

    @Override
    public void handleMouseInput() throws IOException
    {
        super.handleMouseInput();
        int eventDWheel = Mouse.getEventDWheel();

        if (eventDWheel != 0 && this.needsScrollBars())
        {
            int scrollableRows = ((GuiContainerCreative.ContainerCreative)this.inventorySlots).itemList.size() / 9 - 5;

            if (eventDWheel > 0)
            {
                eventDWheel = 1;
            }

            if (eventDWheel < 0)
            {
                eventDWheel = -1;
            }

            this.currentScroll = (float)(this.currentScroll - (double)eventDWheel / scrollableRows);
            this.currentScroll = MathHelper.clamp_float(this.currentScroll, 0.0F, 1.0F);
            ((GuiContainerCreative.ContainerCreative)this.inventorySlots).scrollTo(this.currentScroll);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        boolean isButtonDown = Mouse.isButtonDown(0);
        int guiLeft = this.guiLeft;
        int guiTop = this.guiTop;
        int scrollBarLeft = guiLeft + 175;
        int scrollBarTop = guiTop + 18;
        int scrollBarRight = scrollBarLeft + 14;
        int scrollBarBottom = scrollBarTop + 112;

        if (!this.wasClicking && isButtonDown && mouseX >= scrollBarLeft && mouseY >= scrollBarTop && mouseX < scrollBarRight && mouseY < scrollBarBottom)
        {
            this.isScrolling = this.needsScrollBars();
        }

        if (!isButtonDown)
        {
            this.isScrolling = false;
        }

        this.wasClicking = isButtonDown;

        if (this.isScrolling)
        {
            this.currentScroll = (mouseY - scrollBarTop - 7.5F) / (scrollBarBottom - scrollBarTop - 15.0F);
            this.currentScroll = MathHelper.clamp_float(this.currentScroll, 0.0F, 1.0F);
            ((GuiContainerCreative.ContainerCreative)this.inventorySlots).scrollTo(this.currentScroll);
        }

        super.drawScreen(mouseX, mouseY, partialTicks);

        for (CreativeTabs creativeTabs : CreativeTabs.creativeTabArray)
        {
            if (this.renderCreativeInventoryHoveringText(creativeTabs, mouseX, mouseY))
            {
                break;
            }
        }

        if (this.destroyItemSlot != null
                && selectedTabIndex == CreativeTabs.tabInventory.getTabIndex()
                && this.isPointInRegion(this.destroyItemSlot.xDisplayPosition, this.destroyItemSlot.yDisplayPosition, 16, 16, mouseX, mouseY))
        {
            this.drawCreativeTabHoveringText(I18n.format("inventory.binSlot"), mouseX, mouseY);
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableLighting();
    }

    @Override
    protected void renderToolTip(ItemStack stack, int x, int y)
    {
        if (selectedTabIndex == CreativeTabs.tabAllSearch.getTabIndex())
        {
            List<String> tooltip = stack.getTooltip(this.mc.thePlayer, this.mc.gameSettings.advancedItemTooltips);
            CreativeTabs creativeTab = stack.getItem().getCreativeTab();

            if (creativeTab == null && stack.getItem() == Items.enchanted_book)
            {
                Map<Integer, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);

                if (enchantments.size() == 1)
                {
                    Enchantment enchantment = Enchantment.getEnchantmentById(enchantments.keySet().iterator().next());

                    for (CreativeTabs creativeTabs : CreativeTabs.creativeTabArray)
                    {
                        if (creativeTabs.hasRelevantEnchantmentType(enchantment.type))
                        {
                            creativeTab = creativeTabs;
                            break;
                        }
                    }
                }
            }

            if (creativeTab != null)
            {
                tooltip.add(1, "" + EnumChatFormatting.BOLD + EnumChatFormatting.BLUE + I18n.format(creativeTab.getTranslatedTabLabel()));
            }

            for (int index = 0; index < tooltip.size(); index++)
            {
                if (index == 0)
                {
                    tooltip.set(index, stack.getRarity().rarityColor + tooltip.get(index));
                }
                else
                {
                    tooltip.set(index, EnumChatFormatting.GRAY + tooltip.get(index));
                }
            }

            this.drawHoveringText(tooltip, x, y);
        }
        else
        {
            super.renderToolTip(stack, x, y);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        RenderHelper.enableGUIStandardItemLighting();
        CreativeTabs creativeTabs = CreativeTabs.creativeTabArray[selectedTabIndex];

        for (CreativeTabs eachTab : CreativeTabs.creativeTabArray)
        {
            this.mc.getTextureManager().bindTexture(creativeInventoryTabs);

            if (eachTab.getTabIndex() != selectedTabIndex)
            {
                this.drawTab(eachTab);
            }
        }

        this.mc.getTextureManager().bindTexture(new ResourceLocation("textures/gui/container/creative_inventory/tab_" + creativeTabs.getBackgroundImageName()));
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
        this.searchField.drawTextBox();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        int x = this.guiLeft + 175;
        int scrollBarTop = this.guiTop + 18;
        int scrollBarBottom = scrollBarTop + 112;
        this.mc.getTextureManager().bindTexture(creativeInventoryTabs);

        if (creativeTabs.shouldHidePlayerInventory())
        {
            this.drawTexturedModalRect(x, scrollBarTop + (int)((scrollBarBottom - scrollBarTop - 17) * this.currentScroll), 232 + (this.needsScrollBars() ? 0 : 12), 0, 12, 15);
        }

        this.drawTab(creativeTabs);

        if (creativeTabs == CreativeTabs.tabInventory)
        {
            GuiInventory.drawEntityOnScreen(
                this.guiLeft + 43,
                this.guiTop + 45,
                20,
                this.guiLeft + 43 - mouseX,
                this.guiTop + 45 - 30 - mouseY,
                this.mc.thePlayer
            );
        }
    }

    /**
     * Checks if the mouse is over the given tab. Returns true if so.
     */
    protected boolean isMouseOverTab(CreativeTabs tab, int mouseX, int mouseY)
    {
        int tabColumn = tab.getTabColumn();
        int tabLeft = 28 * tabColumn;
        int tabTop = 0;

        if (tabColumn == 5)
        {
            tabLeft = this.xSize - 28 + 2;
        }
        else if (tabColumn > 0)
        {
            tabLeft += tabColumn;
        }

        if (tab.isTabInFirstRow())
        {
            tabTop -= 32;
        }
        else
        {
            tabTop += this.ySize;
        }

        return mouseX >= tabLeft && mouseX <= tabLeft + 28 && mouseY >= tabTop && mouseY <= tabTop + 32;
    }

    protected boolean renderCreativeInventoryHoveringText(CreativeTabs tab, int mouseX, int mouseY)
    {
        int tabColumn = tab.getTabColumn();
        int tabLeft = 28 * tabColumn;
        int tabTop = 0;

        if (tabColumn == 5)
        {
            tabLeft = this.xSize - 28 + 2;
        }
        else if (tabColumn > 0)
        {
            tabLeft += tabColumn;
        }

        if (tab.isTabInFirstRow())
        {
            tabTop -= 32;
        }
        else
        {
            tabTop += this.ySize;
        }

        if (this.isPointInRegion(tabLeft + 3, tabTop + 3, 23, 27, mouseX, mouseY))
        {
            this.drawCreativeTabHoveringText(I18n.format(tab.getTranslatedTabLabel()), mouseX, mouseY);
            return true;
        }
        else
        {
            return false;
        }
    }

    /**
     * Draws the given tab and its background, deciding whether to highlight the tab or not based off of the selected
     * index.
     */
    protected void drawTab(CreativeTabs tab)
    {
        boolean isSelectedTab = tab.getTabIndex() == selectedTabIndex;
        boolean isTabInFirstRow = tab.isTabInFirstRow();
        int tabColumn = tab.getTabColumn();
        int textureX = tabColumn * 28;
        int textureY = 0;
        int x = this.guiLeft + 28 * tabColumn;
        int guiTop = this.guiTop;
        int height = 32;

        if (isSelectedTab)
        {
            textureY += 32;
        }

        if (tabColumn == 5)
        {
            x = this.guiLeft + this.xSize - 28;
        }
        else if (tabColumn > 0)
        {
            x += tabColumn;
        }

        if (isTabInFirstRow)
        {
            guiTop -= 28;
        }
        else
        {
            textureY += 64;
            guiTop += this.ySize - 4;
        }

        GlStateManager.disableLighting();
        this.drawTexturedModalRect(x, guiTop, textureX, textureY, 28, height);
        this.zLevel = 100.0F;
        this.itemRender.zLevel = 100.0F;
        x += 6;
        guiTop += 8 + (isTabInFirstRow ? 1 : -1);
        GlStateManager.enableLighting();
        GlStateManager.enableRescaleNormal();
        ItemStack iconItemStack = tab.getIconItemStack();
        this.itemRender.renderItemAndEffectIntoGUI(iconItemStack, x, guiTop);
        this.itemRender.renderItemOverlays(this.fontRendererObj, iconItemStack, x, guiTop);
        GlStateManager.disableLighting();
        this.itemRender.zLevel = 0.0F;
        this.zLevel = 0.0F;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.id == 0)
        {
            this.mc.displayGuiScreen(new GuiAchievements(this, this.mc.thePlayer.getStatFileWriter()));
        }

        if (button.id == 1)
        {
            this.mc.displayGuiScreen(new GuiStats(this, this.mc.thePlayer.getStatFileWriter()));
        }
    }

    public int getSelectedTabIndex()
    {
        return selectedTabIndex;
    }

    static class ContainerCreative extends Container
    {
        public List<ItemStack> itemList = Lists.newArrayList();

        public ContainerCreative(EntityPlayer player)
        {
            InventoryPlayer inventory = player.inventory;

            for (int index = 0; index < 5; index++)
            {
                for (int column = 0; column < 9; column++)
                {
                    this.addSlotToContainer(new Slot(GuiContainerCreative.basicInventory, index * 9 + column, 9 + column * 18, 18 + index * 18));
                }
            }

            for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
            {
                this.addSlotToContainer(new Slot(inventory, hotbarSlot, 9 + hotbarSlot * 18, 112));
            }

            this.scrollTo(0.0F);
        }

        @Override
        public boolean canInteractWith(EntityPlayer playerIn)
        {
            return true;
        }

        public void scrollTo(float pos)
        {
            int scrollableRows = (this.itemList.size() + 9 - 1) / 9 - 5;
            int firstVisibleRow = (int)(pos * scrollableRows + 0.5);

            if (firstVisibleRow < 0)
            {
                firstVisibleRow = 0;
            }

            for (int index = 0; index < 5; index++)
            {
                for (int column = 0; column < 9; column++)
                {
                    int itemIndex = column + (index + firstVisibleRow) * 9;

                    if (itemIndex >= 0 && itemIndex < this.itemList.size())
                    {
                        GuiContainerCreative.basicInventory.setInventorySlotContents(column + index * 9, this.itemList.get(itemIndex));
                    }
                    else
                    {
                        GuiContainerCreative.basicInventory.setInventorySlotContents(column + index * 9, null);
                    }
                }
            }
        }

        public boolean canScroll()
        {
            return this.itemList.size() > 45;
        }

        @Override
        protected void retrySlotClick(int slotId, int clickedButton, boolean mode, EntityPlayer playerIn)
        {
        }

        @Override
        public ItemStack transferStackInSlot(EntityPlayer playerIn, int index)
        {
            if (index >= this.inventorySlots.size() - 9 && index < this.inventorySlots.size())
            {
                Slot slot = this.inventorySlots.get(index);

                if (slot != null && slot.getHasStack())
                {
                    slot.putStack(null);
                }
            }

            return null;
        }

        @Override
        public boolean canMergeSlot(ItemStack stack, Slot slotIn)
        {
            return slotIn.yDisplayPosition > 90;
        }

        @Override
        public boolean canDragIntoSlot(Slot slotIn)
        {
            return slotIn.inventory instanceof InventoryPlayer || slotIn.yDisplayPosition > 90 && slotIn.xDisplayPosition <= 162;
        }
    }

    class CreativeSlot extends Slot
    {
        private final Slot slot;

        public CreativeSlot(Slot slot, int index)
        {
            super(slot.inventory, index, 0, 0);
            this.slot = slot;
        }

        @Override
        public void onPickupFromSlot(EntityPlayer playerIn, ItemStack stack)
        {
            this.slot.onPickupFromSlot(playerIn, stack);
        }

        @Override
        public boolean isItemValid(ItemStack stack)
        {
            return this.slot.isItemValid(stack);
        }

        @Override
        public ItemStack getStack()
        {
            return this.slot.getStack();
        }

        @Override
        public boolean getHasStack()
        {
            return this.slot.getHasStack();
        }

        @Override
        public void putStack(ItemStack stack)
        {
            this.slot.putStack(stack);
        }

        @Override
        public void onSlotChanged()
        {
            this.slot.onSlotChanged();
        }

        @Override
        public int getSlotStackLimit()
        {
            return this.slot.getSlotStackLimit();
        }

        @Override
        public int getItemStackLimit(ItemStack stack)
        {
            return this.slot.getItemStackLimit(stack);
        }

        @Override
        public String getSlotTexture()
        {
            return this.slot.getSlotTexture();
        }

        @Override
        public ItemStack decrStackSize(int amount)
        {
            return this.slot.decrStackSize(amount);
        }

        @Override
        public boolean isHere(IInventory inv, int slotIn)
        {
            return this.slot.isHere(inv, slotIn);
        }
    }
}
