package net.minecraft.client.gui.achievement;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.IProgressMeter;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityList;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatCrafting;
import net.minecraft.stats.StatFileWriter;
import net.minecraft.stats.StatList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.platform.Mouse;

public class GuiStats extends GuiScreen implements IProgressMeter
{
    protected GuiScreen parentScreen;
    protected String screenTitle = "Select world";
    private GuiStats.StatsGeneral generalStats;
    private GuiStats.StatsItem itemStats;
    private GuiStats.StatsBlock blockStats;
    private GuiStats.StatsMobsList mobStats;
    private StatFileWriter stats;
    private GuiSlot displaySlot;
    private boolean doesGuiPauseGame = true;

    public GuiStats(GuiScreen parent, StatFileWriter manager)
    {
        this.parentScreen = parent;
        this.stats = manager;
    }

    @Override
    public void initGui()
    {
        this.screenTitle = I18n.format("gui.stats");
        this.doesGuiPauseGame = true;
        this.mc.getNetHandler().addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.REQUEST_STATS));
    }

    @Override
    public void handleMouseInput() throws IOException
    {
        super.handleMouseInput();

        if (this.displaySlot != null)
        {
            this.displaySlot.handleMouseInput();
        }
    }

    /**
     * Creates the general, block, item and mob statistics lists and registers their scroll buttons.
     */
    public void initLists()
    {
        this.generalStats = new GuiStats.StatsGeneral(this.mc);
        this.generalStats.registerScrollButtons(1, 1);
        this.itemStats = new GuiStats.StatsItem(this.mc);
        this.itemStats.registerScrollButtons(1, 1);
        this.blockStats = new GuiStats.StatsBlock(this.mc);
        this.blockStats.registerScrollButtons(1, 1);
        this.mobStats = new GuiStats.StatsMobsList(this.mc);
        this.mobStats.registerScrollButtons(1, 1);
    }

    public void createButtons()
    {
        this.buttonList.add(new GuiButton(0, this.width / 2 + 4, this.height - 28, 150, 20, I18n.format("gui.done")));
        this.buttonList.add(new GuiButton(1, this.width / 2 - 160, this.height - 52, 80, 20, I18n.format("stat.generalButton")));
        GuiButton guiButton;
        this.buttonList
        .add(guiButton = new GuiButton(2, this.width / 2 - 80, this.height - 52, 80, 20, I18n.format("stat.blocksButton")));
        GuiButton itemsButton;
        this.buttonList.add(itemsButton = new GuiButton(3, this.width / 2, this.height - 52, 80, 20, I18n.format("stat.itemsButton")));
        GuiButton mobsButton;
        this.buttonList
        .add(mobsButton = new GuiButton(4, this.width / 2 + 80, this.height - 52, 80, 20, I18n.format("stat.mobsButton")));

        if (this.blockStats.getSize() == 0)
        {
            guiButton.enabled = false;
        }

        if (this.itemStats.getSize() == 0)
        {
            itemsButton.enabled = false;
        }

        if (this.mobStats.getSize() == 0)
        {
            mobsButton.enabled = false;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.enabled)
        {
            if (button.id == 0)
            {
                this.mc.displayGuiScreen(this.parentScreen);
            }
            else if (button.id == 1)
            {
                this.displaySlot = this.generalStats;
            }
            else if (button.id == 3)
            {
                this.displaySlot = this.itemStats;
            }
            else if (button.id == 2)
            {
                this.displaySlot = this.blockStats;
            }
            else if (button.id == 4)
            {
                this.displaySlot = this.mobStats;
            }
            else
            {
                this.displaySlot.actionPerformed(button);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        if (this.doesGuiPauseGame)
        {
            this.drawDefaultBackground();
            this.drawCenteredString(this.fontRendererObj, I18n.format("multiplayer.downloadingStats"), this.width / 2, this.height / 2, 16777215);
            this.drawCenteredString(
                this.fontRendererObj,
                lanSearchStates[(int)(Minecraft.getSystemTime() / 150L % lanSearchStates.length)],
                this.width / 2,
                this.height / 2 + this.fontRendererObj.FONT_HEIGHT * 2,
                16777215
            );
        }
        else
        {
            this.displaySlot.drawScreen(mouseX, mouseY, partialTicks);
            this.drawCenteredString(this.fontRendererObj, this.screenTitle, this.width / 2, 20, 16777215);
            super.drawScreen(mouseX, mouseY, partialTicks);
        }
    }

    @Override
    public void doneLoading()
    {
        if (this.doesGuiPauseGame)
        {
            this.initLists();
            this.createButtons();
            this.displaySlot = this.generalStats;
            this.doesGuiPauseGame = false;
        }
    }

    @Override
    public boolean doesGuiPauseGame()
    {
        return !this.doesGuiPauseGame;
    }

    private void drawStatsScreen(int x, int y, Item itemIn)
    {
        this.drawButtonBackground(x + 1, y + 1);
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemIntoGUI(new ItemStack(itemIn, 1, 0), x + 2, y + 2);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
    }

    private void drawButtonBackground(int x, int y)
    {
        this.drawSprite(x, y, 0, 0);
    }

    private void drawSprite(int x, int y, int u, int v)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(statIcons);
        float textureScaleU = 0.0078125F;
        float textureScaleV = 0.0078125F;
        int spriteWidth = 18;
        int spriteHeight = 18;
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(x + 0, y + 18, this.zLevel)
        .tex((u + 0) * 0.0078125F, (v + 18) * 0.0078125F)
        .endVertex();
        worldRenderer.pos(x + 18, y + 18, this.zLevel)
        .tex((u + 18) * 0.0078125F, (v + 18) * 0.0078125F)
        .endVertex();
        worldRenderer.pos(x + 18, y + 0, this.zLevel)
        .tex((u + 18) * 0.0078125F, (v + 0) * 0.0078125F)
        .endVertex();
        worldRenderer.pos(x + 0, y + 0, this.zLevel)
        .tex((u + 0) * 0.0078125F, (v + 0) * 0.0078125F)
        .endVertex();
        instance.draw();
    }

    abstract class Stats extends GuiSlot
    {
        protected int headerPressed = -1;
        protected List<StatCrafting> statsHolder;
        protected Comparator<StatCrafting> statSorter;
        protected int sortColumn = -1;
        protected int sortOrder;

        protected Stats(Minecraft mcIn)
        {
            super(mcIn, GuiStats.this.width, GuiStats.this.height, 32, GuiStats.this.height - 64, 20);
            this.setShowSelectionBox(false);
            this.setHasListHeader(true, 20);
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
            GuiStats.this.drawDefaultBackground();
        }

        @Override
        protected void drawListHeader(int insideLeft, int insideTop, Tessellator tessellatorIn)
        {
            if (!Mouse.isButtonDown(0))
            {
                this.headerPressed = -1;
            }

            if (this.headerPressed == 0)
            {
                GuiStats.this.drawSprite(insideLeft + 115 - 18, insideTop + 1, 0, 0);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 115 - 18, insideTop + 1, 0, 18);
            }

            if (this.headerPressed == 1)
            {
                GuiStats.this.drawSprite(insideLeft + 165 - 18, insideTop + 1, 0, 0);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 165 - 18, insideTop + 1, 0, 18);
            }

            if (this.headerPressed == 2)
            {
                GuiStats.this.drawSprite(insideLeft + 215 - 18, insideTop + 1, 0, 0);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 215 - 18, insideTop + 1, 0, 18);
            }

            if (this.sortColumn != -1)
            {
                int sortIconOffsetX = 79;
                int sortIconU = 18;

                if (this.sortColumn == 1)
                {
                    sortIconOffsetX = 129;
                }
                else if (this.sortColumn == 2)
                {
                    sortIconOffsetX = 179;
                }

                if (this.sortOrder == 1)
                {
                    sortIconU = 36;
                }

                GuiStats.this.drawSprite(insideLeft + sortIconOffsetX, insideTop + 1, sortIconU, 0);
            }
        }

        @Override
        protected void clickedHeader(int relativeMouseX, int relativeMouseY)
        {
            this.headerPressed = -1;

            if (relativeMouseX >= 79 && relativeMouseX < 115)
            {
                this.headerPressed = 0;
            }
            else if (relativeMouseX >= 129 && relativeMouseX < 165)
            {
                this.headerPressed = 1;
            }
            else if (relativeMouseX >= 179 && relativeMouseX < 215)
            {
                this.headerPressed = 2;
            }

            if (this.headerPressed >= 0)
            {
                this.sortByColumn(this.headerPressed);
                this.mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
            }
        }

        @Override
        protected final int getSize()
        {
            return this.statsHolder.size();
        }

        protected final StatCrafting getSlotStat(int slotIndex)
        {
            return this.statsHolder.get(slotIndex);
        }

        protected abstract String getHeaderDescriptionId(int column);

        protected void renderStat(StatBase statBase, int rightX, int rowY, boolean isEvenRow)
        {
            if (statBase != null)
            {
                String text = statBase.format(GuiStats.this.stats.readStat(statBase));
                GuiStats.this.drawString(
                    GuiStats.this.fontRendererObj, text, rightX - GuiStats.this.fontRendererObj.getStringWidth(text), rowY + 5, isEvenRow ? 16777215 : 9474192
                );
            }
            else
            {
                String placeholderText = "-";
                GuiStats.this.drawString(
                    GuiStats.this.fontRendererObj, placeholderText, rightX - GuiStats.this.fontRendererObj.getStringWidth(placeholderText), rowY + 5, isEvenRow ? 16777215 : 9474192
                );
            }
        }

        @Override
        protected void renderDecorations(int mouseXIn, int mouseYIn)
        {
            if (mouseYIn >= this.top && mouseYIn <= this.bottom)
            {
                int slotIndex = this.getSlotIndexFromScreenCoords(mouseXIn, mouseYIn);
                int rowLeftX = this.width / 2 - 92 - 16;

                if (slotIndex >= 0)
                {
                    if (mouseXIn < rowLeftX + 40 || mouseXIn > rowLeftX + 40 + 20)
                    {
                        return;
                    }

                    StatCrafting slotStat = this.getSlotStat(slotIndex);
                    this.renderMouseHoverToolTip(slotStat, mouseXIn, mouseYIn);
                }
                else
                {
                    String translateKey = "";

                    if (mouseXIn >= rowLeftX + 115 - 18 && mouseXIn <= rowLeftX + 115)
                    {
                        translateKey = this.getHeaderDescriptionId(0);
                    }
                    else if (mouseXIn >= rowLeftX + 165 - 18 && mouseXIn <= rowLeftX + 165)
                    {
                        translateKey = this.getHeaderDescriptionId(1);
                    }
                    else
                    {
                        if (mouseXIn < rowLeftX + 215 - 18 || mouseXIn > rowLeftX + 215)
                        {
                            return;
                        }

                        translateKey = this.getHeaderDescriptionId(2);
                    }

                    translateKey = ("" + I18n.format(translateKey)).trim();

                    if (translateKey.length() > 0)
                    {
                        int x = mouseXIn + 12;
                        int y = mouseYIn - 12;
                        int stringWidth = GuiStats.this.fontRendererObj.getStringWidth(translateKey);
                        GuiStats.this.drawGradientRect(x - 3, y - 3, x + stringWidth + 3, y + 8 + 3, -1073741824, -1073741824);
                        GuiStats.this.fontRendererObj.drawStringWithShadow(translateKey, x, y, -1);
                    }
                }
            }
        }

        protected void renderMouseHoverToolTip(StatCrafting statCrafting, int hoverMouseX, int hoverMouseY)
        {
            if (statCrafting != null)
            {
                Item item = statCrafting.getItem();
                ItemStack itemStack = new ItemStack(item);
                String unlocalizedName = itemStack.getUnlocalizedName();
                String text = ("" + I18n.format(unlocalizedName + ".name")).trim();

                if (text.length() > 0)
                {
                    int x = hoverMouseX + 12;
                    int y = hoverMouseY - 12;
                    int stringWidth = GuiStats.this.fontRendererObj.getStringWidth(text);
                    GuiStats.this.drawGradientRect(x - 3, y - 3, x + stringWidth + 3, y + 8 + 3, -1073741824, -1073741824);
                    GuiStats.this.fontRendererObj.drawStringWithShadow(text, x, y, -1);
                }
            }
        }

        protected void sortByColumn(int sortColumn)
        {
            if (sortColumn != this.sortColumn)
            {
                this.sortColumn = sortColumn;
                this.sortOrder = -1;
            }
            else if (this.sortOrder == -1)
            {
                this.sortOrder = 1;
            }
            else
            {
                this.sortColumn = -1;
                this.sortOrder = 0;
            }

            Collections.sort(this.statsHolder, this.statSorter);
        }
    }

    class StatsBlock extends GuiStats.Stats
    {
        public StatsBlock(Minecraft mcIn)
        {
            super(mcIn);
            this.statsHolder = Lists.newArrayList();

            for (StatCrafting statCrafting : StatList.objectMineStats)
            {
                boolean hasAnyStat = false;
                int id = Item.getIdFromItem(statCrafting.getItem());

                if (GuiStats.this.stats.readStat(statCrafting) > 0)
                {
                    hasAnyStat = true;
                }
                else if (StatList.objectUseStats[id] != null && GuiStats.this.stats.readStat(StatList.objectUseStats[id]) > 0)
                {
                    hasAnyStat = true;
                }
                else if (StatList.objectCraftStats[id] != null && GuiStats.this.stats.readStat(StatList.objectCraftStats[id]) > 0)
                {
                    hasAnyStat = true;
                }

                if (hasAnyStat)
                {
                    this.statsHolder.add(statCrafting);
                }
            }

            this.statSorter = new Comparator<StatCrafting>()
            {
                public int compare(StatCrafting p_compare_1_, StatCrafting p_compare_2_)
                {
                    int firstItemId = Item.getIdFromItem(p_compare_1_.getItem());
                    int secondItemId = Item.getIdFromItem(p_compare_2_.getItem());
                    StatBase statBase = null;
                    StatBase secondStat = null;

                    if (StatsBlock.this.sortColumn == 2)
                    {
                        statBase = StatList.mineBlockStatArray[firstItemId];
                        secondStat = StatList.mineBlockStatArray[secondItemId];
                    }
                    else if (StatsBlock.this.sortColumn == 0)
                    {
                        statBase = StatList.objectCraftStats[firstItemId];
                        secondStat = StatList.objectCraftStats[secondItemId];
                    }
                    else if (StatsBlock.this.sortColumn == 1)
                    {
                        statBase = StatList.objectUseStats[firstItemId];
                        secondStat = StatList.objectUseStats[secondItemId];
                    }

                    if (statBase != null || secondStat != null)
                    {
                        if (statBase == null)
                        {
                            return 1;
                        }

                        if (secondStat == null)
                        {
                            return -1;
                        }

                        int firstStatValue = GuiStats.this.stats.readStat(statBase);
                        int secondStatValue = GuiStats.this.stats.readStat(secondStat);

                        if (firstStatValue != secondStatValue)
                        {
                            return (firstStatValue - secondStatValue) * StatsBlock.this.sortOrder;
                        }
                    }

                    return firstItemId - secondItemId;
                }
            };
        }

        @Override
        protected void drawListHeader(int insideLeft, int insideTop, Tessellator tessellatorIn)
        {
            super.drawListHeader(insideLeft, insideTop, tessellatorIn);

            if (this.headerPressed == 0)
            {
                GuiStats.this.drawSprite(insideLeft + 115 - 18 + 1, insideTop + 1 + 1, 18, 18);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 115 - 18, insideTop + 1, 18, 18);
            }

            if (this.headerPressed == 1)
            {
                GuiStats.this.drawSprite(insideLeft + 165 - 18 + 1, insideTop + 1 + 1, 36, 18);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 165 - 18, insideTop + 1, 36, 18);
            }

            if (this.headerPressed == 2)
            {
                GuiStats.this.drawSprite(insideLeft + 215 - 18 + 1, insideTop + 1 + 1, 54, 18);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 215 - 18, insideTop + 1, 54, 18);
            }
        }

        @Override
        protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
        {
            StatCrafting slotStat = this.getSlotStat(entryID);
            Item item = slotStat.getItem();
            GuiStats.this.drawStatsScreen(slotLeft + 40, slotTop, item);
            int id = Item.getIdFromItem(item);
            this.renderStat(StatList.objectCraftStats[id], slotLeft + 115, slotTop, entryID % 2 == 0);
            this.renderStat(StatList.objectUseStats[id], slotLeft + 165, slotTop, entryID % 2 == 0);
            this.renderStat(slotStat, slotLeft + 215, slotTop, entryID % 2 == 0);
        }

        @Override
        protected String getHeaderDescriptionId(int column)
        {
            if (column == 0)
            {
                return "stat.crafted";
            }
            else
            {
                return column == 1 ? "stat.used" : "stat.mined";
            }
        }
    }

    class StatsGeneral extends GuiSlot
    {
        public StatsGeneral(Minecraft mcIn)
        {
            super(mcIn, GuiStats.this.width, GuiStats.this.height, 32, GuiStats.this.height - 64, 10);
            this.setShowSelectionBox(false);
        }

        @Override
        protected int getSize()
        {
            return StatList.generalStats.size();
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
        protected int getContentHeight()
        {
            return this.getSize() * 10;
        }

        @Override
        protected void drawBackground()
        {
            GuiStats.this.drawDefaultBackground();
        }

        @Override
        protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
        {
            StatBase statBase = StatList.generalStats.get(entryID);
            GuiStats.this.drawString(
                GuiStats.this.fontRendererObj, statBase.getStatName().getUnformattedText(), slotLeft + 2, slotTop + 1, entryID % 2 == 0 ? 16777215 : 9474192
            );
            String text = statBase.format(GuiStats.this.stats.readStat(statBase));
            GuiStats.this.drawString(
                GuiStats.this.fontRendererObj,
                text,
                slotLeft + 2 + 213 - GuiStats.this.fontRendererObj.getStringWidth(text),
                slotTop + 1,
                entryID % 2 == 0 ? 16777215 : 9474192
            );
        }
    }

    class StatsItem extends GuiStats.Stats
    {
        public StatsItem(Minecraft mcIn)
        {
            super(mcIn);
            this.statsHolder = Lists.newArrayList();

            for (StatCrafting statCrafting : StatList.itemStats)
            {
                boolean hasAnyStat = false;
                int id = Item.getIdFromItem(statCrafting.getItem());

                if (GuiStats.this.stats.readStat(statCrafting) > 0)
                {
                    hasAnyStat = true;
                }
                else if (StatList.objectBreakStats[id] != null && GuiStats.this.stats.readStat(StatList.objectBreakStats[id]) > 0)
                {
                    hasAnyStat = true;
                }
                else if (StatList.objectCraftStats[id] != null && GuiStats.this.stats.readStat(StatList.objectCraftStats[id]) > 0)
                {
                    hasAnyStat = true;
                }

                if (hasAnyStat)
                {
                    this.statsHolder.add(statCrafting);
                }
            }

            this.statSorter = new Comparator<StatCrafting>()
            {
                public int compare(StatCrafting p_compare_1_, StatCrafting p_compare_2_)
                {
                    int firstItemId = Item.getIdFromItem(p_compare_1_.getItem());
                    int secondItemId = Item.getIdFromItem(p_compare_2_.getItem());
                    StatBase statBase = null;
                    StatBase secondStat = null;

                    if (StatsItem.this.sortColumn == 0)
                    {
                        statBase = StatList.objectBreakStats[firstItemId];
                        secondStat = StatList.objectBreakStats[secondItemId];
                    }
                    else if (StatsItem.this.sortColumn == 1)
                    {
                        statBase = StatList.objectCraftStats[firstItemId];
                        secondStat = StatList.objectCraftStats[secondItemId];
                    }
                    else if (StatsItem.this.sortColumn == 2)
                    {
                        statBase = StatList.objectUseStats[firstItemId];
                        secondStat = StatList.objectUseStats[secondItemId];
                    }

                    if (statBase != null || secondStat != null)
                    {
                        if (statBase == null)
                        {
                            return 1;
                        }

                        if (secondStat == null)
                        {
                            return -1;
                        }

                        int firstStatValue = GuiStats.this.stats.readStat(statBase);
                        int secondStatValue = GuiStats.this.stats.readStat(secondStat);

                        if (firstStatValue != secondStatValue)
                        {
                            return (firstStatValue - secondStatValue) * StatsItem.this.sortOrder;
                        }
                    }

                    return firstItemId - secondItemId;
                }
            };
        }

        @Override
        protected void drawListHeader(int insideLeft, int insideTop, Tessellator tessellatorIn)
        {
            super.drawListHeader(insideLeft, insideTop, tessellatorIn);

            if (this.headerPressed == 0)
            {
                GuiStats.this.drawSprite(insideLeft + 115 - 18 + 1, insideTop + 1 + 1, 72, 18);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 115 - 18, insideTop + 1, 72, 18);
            }

            if (this.headerPressed == 1)
            {
                GuiStats.this.drawSprite(insideLeft + 165 - 18 + 1, insideTop + 1 + 1, 18, 18);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 165 - 18, insideTop + 1, 18, 18);
            }

            if (this.headerPressed == 2)
            {
                GuiStats.this.drawSprite(insideLeft + 215 - 18 + 1, insideTop + 1 + 1, 36, 18);
            }
            else
            {
                GuiStats.this.drawSprite(insideLeft + 215 - 18, insideTop + 1, 36, 18);
            }
        }

        @Override
        protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
        {
            StatCrafting slotStat = this.getSlotStat(entryID);
            Item item = slotStat.getItem();
            GuiStats.this.drawStatsScreen(slotLeft + 40, slotTop, item);
            int id = Item.getIdFromItem(item);
            this.renderStat(StatList.objectBreakStats[id], slotLeft + 115, slotTop, entryID % 2 == 0);
            this.renderStat(StatList.objectCraftStats[id], slotLeft + 165, slotTop, entryID % 2 == 0);
            this.renderStat(slotStat, slotLeft + 215, slotTop, entryID % 2 == 0);
        }

        @Override
        protected String getHeaderDescriptionId(int column)
        {
            if (column == 1)
            {
                return "stat.crafted";
            }
            else
            {
                return column == 2 ? "stat.used" : "stat.depleted";
            }
        }
    }

    class StatsMobsList extends GuiSlot
    {
        private final List<EntityList.EntityEggInfo> mobs = Lists.newArrayList();

        public StatsMobsList(Minecraft mcIn)
        {
            super(
                mcIn,
                GuiStats.this.width,
                GuiStats.this.height,
                32,
                GuiStats.this.height - 64,
                GuiStats.this.fontRendererObj.FONT_HEIGHT * 4
            );
            this.setShowSelectionBox(false);

            for (EntityList.EntityEggInfo entitylist$entityegginfo : EntityList.entityEggs.values())
            {
                if (GuiStats.this.stats.readStat(entitylist$entityegginfo.killEntityStat) > 0
                        || GuiStats.this.stats.readStat(entitylist$entityegginfo.entityKilledByStat) > 0)
                {
                    this.mobs.add(entitylist$entityegginfo);
                }
            }
        }

        @Override
        protected int getSize()
        {
            return this.mobs.size();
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
        protected int getContentHeight()
        {
            return this.getSize() * GuiStats.this.fontRendererObj.FONT_HEIGHT * 4;
        }

        @Override
        protected void drawBackground()
        {
            GuiStats.this.drawDefaultBackground();
        }

        @Override
        protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
        {
            EntityList.EntityEggInfo entitylist$entityegginfo = this.mobs.get(entryID);
            String parameters = I18n.format("entity." + EntityList.getStringFromID(entitylist$entityegginfo.spawnedID) + ".name");
            int killCount = GuiStats.this.stats.readStat(entitylist$entityegginfo.killEntityStat);
            int killedByCount = GuiStats.this.stats.readStat(entitylist$entityegginfo.entityKilledByStat);
            String text = I18n.format("stat.entityKills", killCount, parameters);
            String killedByText = I18n.format("stat.entityKilledBy", parameters, killedByCount);

            if (killCount == 0)
            {
                text = I18n.format("stat.entityKills.none", parameters);
            }

            if (killedByCount == 0)
            {
                killedByText = I18n.format("stat.entityKilledBy.none", parameters);
            }

            GuiStats.this.drawString(GuiStats.this.fontRendererObj, parameters, slotLeft + 2 - 10, slotTop + 1, 16777215);
            GuiStats.this.drawString(
                GuiStats.this.fontRendererObj, text, slotLeft + 2, slotTop + 1 + GuiStats.this.fontRendererObj.FONT_HEIGHT, killCount == 0 ? 6316128 : 9474192
            );
            GuiStats.this.drawString(
                GuiStats.this.fontRendererObj, killedByText, slotLeft + 2, slotTop + 1 + GuiStats.this.fontRendererObj.FONT_HEIGHT * 2, killedByCount == 0 ? 6316128 : 9474192
            );
        }
    }
}
