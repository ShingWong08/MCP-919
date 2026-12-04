package net.minecraft.client.gui.achievement;

import java.io.IOException;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiOptionButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.IProgressMeter;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.stats.Achievement;
import net.minecraft.stats.AchievementList;
import net.minecraft.stats.StatFileWriter;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.platform.Mouse;

public class GuiAchievements extends GuiScreen implements IProgressMeter
{
    /**
     * Smallest horizontal scroll position allowed, from the leftmost achievement column.
     */
    private static final int MIN_SCROLL_X = AchievementList.minDisplayColumn * 24 - 112;

    /**
     * Smallest vertical scroll position allowed, from the topmost achievement row.
     */
    private static final int MIN_SCROLL_Y = AchievementList.minDisplayRow * 24 - 112;

    /**
     * Largest horizontal scroll position allowed, from the rightmost achievement column.
     */
    private static final int MAX_SCROLL_X = AchievementList.maxDisplayColumn * 24 - 77;

    /**
     * Largest vertical scroll position allowed, from the lowest achievement row.
     */
    private static final int MAX_SCROLL_Y = AchievementList.maxDisplayRow * 24 - 77;
    private static final ResourceLocation ACHIEVEMENT_BACKGROUND = new ResourceLocation("textures/gui/achievement/achievement_background.png");
    protected GuiScreen parentScreen;

    /** Width in pixels of the achievement window background. */
    protected int imageWidth = 256;

    /** Height in pixels of the achievement window background. */
    protected int imageHeight = 202;

    /**
     * Mouse X position recorded on the previous frame while dragging the map.
     */
    protected int lastDragMouseX;

    /**
     * Mouse Y position recorded on the previous frame while dragging the map.
     */
    protected int lastDragMouseY;

    /** Zoom factor of the achievement map, from 1 (closest) to 2 (farthest). */
    protected float zoom = 1.0F;

    /**
     * Horizontal scroll position on the previous tick, used for interpolation.
     */
    protected double prevScrollX;

    /**
     * Vertical scroll position on the previous tick, used for interpolation.
     */
    protected double prevScrollY;

    /** Current horizontal scroll position of the achievement map. */
    protected double scrollX;

    /** Current vertical scroll position of the achievement map. */
    protected double scrollY;

    /** Horizontal scroll position the map is easing towards. */
    protected double targetScrollX;

    /** Vertical scroll position the map is easing towards. */
    protected double targetScrollY;

    /**
     * Mouse drag state of the achievement map: 0 when not pressed, 1 while dragging to scroll.
     */
    private int dragState;
    private StatFileWriter statFileWriter;
    private boolean loadingAchievements = true;

    public GuiAchievements(GuiScreen parentScreenIn, StatFileWriter statFileWriterIn)
    {
        this.parentScreen = parentScreenIn;
        this.statFileWriter = statFileWriterIn;
        int viewWidth = 141;
        int viewHeight = 141;
        this.prevScrollX = this.scrollX = this.targetScrollX = AchievementList.openInventory.displayColumn * 24 - viewWidth / 2 - 12;
        this.prevScrollY = this.scrollY = this.targetScrollY = AchievementList.openInventory.displayRow * 24 - viewHeight / 2;
    }

    @Override
    public void initGui()
    {
        this.mc.getNetHandler().addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.REQUEST_STATS));
        this.buttonList.clear();
        this.buttonList.add(new GuiOptionButton(1, this.width / 2 + 24, this.height / 2 + 74, 80, 20, I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (!this.loadingAchievements)
        {
            if (button.id == 1)
            {
                this.mc.displayGuiScreen(this.parentScreen);
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (keyCode == this.mc.gameSettings.keyBindInventory.getKeyCode())
        {
            this.mc.displayGuiScreen(null);
            this.mc.setIngameFocus();
        }
        else
        {
            super.keyTyped(typedChar, keyCode);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        if (this.loadingAchievements)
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
            if (Mouse.isButtonDown(0))
            {
                int guiLeft = (this.width - this.imageWidth) / 2;
                int guiTop = (this.height - this.imageHeight) / 2;
                int mapLeft = guiLeft + 8;
                int mapTop = guiTop + 17;

                if ((this.dragState == 0 || this.dragState == 1) && mouseX >= mapLeft && mouseX < mapLeft + 224 && mouseY >= mapTop && mouseY < mapTop + 155)
                {
                    if (this.dragState == 0)
                    {
                        this.dragState = 1;
                    }
                    else
                    {
                        this.scrollX = this.scrollX - (mouseX - this.lastDragMouseX) * this.zoom;
                        this.scrollY = this.scrollY - (mouseY - this.lastDragMouseY) * this.zoom;
                        this.targetScrollX = this.prevScrollX = this.scrollX;
                        this.targetScrollY = this.prevScrollY = this.scrollY;
                    }

                    this.lastDragMouseX = mouseX;
                    this.lastDragMouseY = mouseY;
                }
            }
            else
            {
                this.dragState = 0;
            }

            int dWheel = Mouse.getDWheel();
            float zoom = this.zoom;

            if (dWheel < 0)
            {
                this.zoom += 0.25F;
            }
            else if (dWheel > 0)
            {
                this.zoom -= 0.25F;
            }

            this.zoom = MathHelper.clamp_float(this.zoom, 1.0F, 2.0F);

            if (this.zoom != zoom)
            {
                float zoomChange = zoom - this.zoom;
                float oldViewWidth = zoom * this.imageWidth;
                float oldViewHeight = zoom * this.imageHeight;
                float newViewWidth = this.zoom * this.imageWidth;
                float newViewHeight = this.zoom * this.imageHeight;
                this.scrollX -= (newViewWidth - oldViewWidth) * 0.5F;
                this.scrollY -= (newViewHeight - oldViewHeight) * 0.5F;
                this.targetScrollX = this.prevScrollX = this.scrollX;
                this.targetScrollY = this.prevScrollY = this.scrollY;
            }

            if (this.targetScrollX < MIN_SCROLL_X)
            {
                this.targetScrollX = MIN_SCROLL_X;
            }

            if (this.targetScrollY < MIN_SCROLL_Y)
            {
                this.targetScrollY = MIN_SCROLL_Y;
            }

            if (this.targetScrollX >= MAX_SCROLL_X)
            {
                this.targetScrollX = MAX_SCROLL_X - 1;
            }

            if (this.targetScrollY >= MAX_SCROLL_Y)
            {
                this.targetScrollY = MAX_SCROLL_Y - 1;
            }

            this.drawDefaultBackground();
            this.drawAchievementScreen(mouseX, mouseY, partialTicks);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            this.drawTitle();
            GlStateManager.enableLighting();
            GlStateManager.enableDepth();
        }
    }

    @Override
    public void doneLoading()
    {
        if (this.loadingAchievements)
        {
            this.loadingAchievements = false;
        }
    }

    @Override
    public void updateScreen()
    {
        if (!this.loadingAchievements)
        {
            this.prevScrollX = this.scrollX;
            this.prevScrollY = this.scrollY;
            double scrollDeltaX = this.targetScrollX - this.scrollX;
            double scrollDeltaY = this.targetScrollY - this.scrollY;

            if (scrollDeltaX * scrollDeltaX + scrollDeltaY * scrollDeltaY < 4.0)
            {
                this.scrollX += scrollDeltaX;
                this.scrollY += scrollDeltaY;
            }
            else
            {
                this.scrollX += scrollDeltaX * 0.85;
                this.scrollY += scrollDeltaY * 0.85;
            }
        }
    }

    protected void drawTitle()
    {
        int guiLeft = (this.width - this.imageWidth) / 2;
        int guiTop = (this.height - this.imageHeight) / 2;
        this.fontRendererObj.drawString(I18n.format("gui.achievements"), guiLeft + 15, guiTop + 5, 4210752);
    }

    protected void drawAchievementScreen(int mouseX, int mouseY, float partialTicks)
    {
        int viewX = MathHelper.floor_double(this.prevScrollX + (this.scrollX - this.prevScrollX) * partialTicks);
        int viewY = MathHelper.floor_double(this.prevScrollY + (this.scrollY - this.prevScrollY) * partialTicks);

        if (viewX < MIN_SCROLL_X)
        {
            viewX = MIN_SCROLL_X;
        }

        if (viewY < MIN_SCROLL_Y)
        {
            viewY = MIN_SCROLL_Y;
        }

        if (viewX >= MAX_SCROLL_X)
        {
            viewX = MAX_SCROLL_X - 1;
        }

        if (viewY >= MAX_SCROLL_Y)
        {
            viewY = MAX_SCROLL_Y - 1;
        }

        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        int mapLeft = x + 16;
        int mapTop = y + 17;
        this.zLevel = 0.0F;
        GlStateManager.depthFunc(518);
        GlStateManager.pushMatrix();
        GlStateManager.translate(mapLeft, mapTop, -200.0F);
        GlStateManager.scale(1.0F / this.zoom, 1.0F / this.zoom, 0.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableColorMaterial();
        int firstTileColumn = viewX + 288 >> 4;
        int firstTileRow = viewY + 288 >> 4;
        int tileOffsetX = (viewX + 288) % 16;
        int tileOffsetY = (viewY + 288) % 16;
        int stoneDepth = 4;
        int coalDepth = 8;
        int ironDepth = 10;
        int diamondDepth = 22;
        int bedrockDepth = 37;
        Random random = new Random();
        float scaledTileHeight = 16.0F / this.zoom;
        float scaledTileWidth = 16.0F / this.zoom;

        for (int index = 0; index * scaledTileHeight - tileOffsetY < 155.0F; index++)
        {
            float colorRed = 0.6F - (firstTileRow + index) / 25.0F * 0.3F;
            GlStateManager.color(colorRed, colorRed, colorRed, 1.0F);

            for (int tileColumnIndex = 0; tileColumnIndex * scaledTileWidth - tileOffsetX < 224.0F; tileColumnIndex++)
            {
                random.setSeed(this.mc.getSession().getPlayerID().hashCode() + firstTileColumn + tileColumnIndex + (firstTileRow + index) * 16);
                int tileDepth = random.nextInt(1 + firstTileRow + index) + (firstTileRow + index) / 2;
                TextureAtlasSprite blockTexture = this.getBlockTexture(Blocks.sand);

                if (tileDepth > 37 || firstTileRow + index == 35)
                {
                    Block bedrock = Blocks.bedrock;
                    blockTexture = this.getBlockTexture(bedrock);
                }
                else if (tileDepth == 22)
                {
                    if (random.nextInt(2) == 0)
                    {
                        blockTexture = this.getBlockTexture(Blocks.diamond_ore);
                    }
                    else
                    {
                        blockTexture = this.getBlockTexture(Blocks.redstone_ore);
                    }
                }
                else if (tileDepth == 10)
                {
                    blockTexture = this.getBlockTexture(Blocks.iron_ore);
                }
                else if (tileDepth == 8)
                {
                    blockTexture = this.getBlockTexture(Blocks.coal_ore);
                }
                else if (tileDepth > 4)
                {
                    blockTexture = this.getBlockTexture(Blocks.stone);
                }
                else if (tileDepth > 0)
                {
                    blockTexture = this.getBlockTexture(Blocks.dirt);
                }

                this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
                this.drawTexturedModalRect(tileColumnIndex * 16 - tileOffsetX, index * 16 - tileOffsetY, blockTexture, 16, 16);
            }
        }

        GlStateManager.enableDepth();
        GlStateManager.depthFunc(515);
        this.mc.getTextureManager().bindTexture(ACHIEVEMENT_BACKGROUND);

        for (int lineAchievementIndex = 0; lineAchievementIndex < AchievementList.achievementList.size(); lineAchievementIndex++)
        {
            Achievement lineAchievement = AchievementList.achievementList.get(lineAchievementIndex);

            if (lineAchievement.parentAchievement != null)
            {
                int startX = lineAchievement.displayColumn * 24 - viewX + 11;
                int startY = lineAchievement.displayRow * 24 - viewY + 11;
                int endX = lineAchievement.parentAchievement.displayColumn * 24 - viewX + 11;
                int endY = lineAchievement.parentAchievement.displayRow * 24 - viewY + 11;
                boolean hasAchievementUnlocked = this.statFileWriter.hasAchievementUnlocked(lineAchievement);
                boolean canUnlockAchievement = this.statFileWriter.canUnlockAchievement(lineAchievement);
                int lineRequirementCount = this.statFileWriter.countRequirementsUntilAvailable(lineAchievement);

                if (lineRequirementCount <= 4)
                {
                    int color = -16777216;

                    if (hasAchievementUnlocked)
                    {
                        color = -6250336;
                    }
                    else if (canUnlockAchievement)
                    {
                        color = -16711936;
                    }

                    this.drawHorizontalLine(startX, endX, startY, color);
                    this.drawVerticalLine(endX, startY, endY, color);

                    if (startX > endX)
                    {
                        this.drawTexturedModalRect(startX - 11 - 7, startY - 5, 114, 234, 7, 11);
                    }
                    else if (startX < endX)
                    {
                        this.drawTexturedModalRect(startX + 11, startY - 5, 107, 234, 7, 11);
                    }
                    else if (startY > endY)
                    {
                        this.drawTexturedModalRect(startX - 5, startY - 11 - 7, 96, 234, 11, 7);
                    }
                    else if (startY < endY)
                    {
                        this.drawTexturedModalRect(startX - 5, startY + 11, 96, 241, 11, 7);
                    }
                }
            }
        }

        Achievement achievement = null;
        float scaledMouseX = (mouseX - mapLeft) * this.zoom;
        float scaledMouseY = (mouseY - mapTop) * this.zoom;
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableColorMaterial();

        for (int iconAchievementIndex = 0; iconAchievementIndex < AchievementList.achievementList.size(); iconAchievementIndex++)
        {
            Achievement iconAchievement = AchievementList.achievementList.get(iconAchievementIndex);
            int iconX = iconAchievement.displayColumn * 24 - viewX;
            int iconY = iconAchievement.displayRow * 24 - viewY;

            if (iconX >= -24 && iconY >= -24 && iconX <= 224.0F * this.zoom && iconY <= 155.0F * this.zoom)
            {
                int iconRequirementCount = this.statFileWriter.countRequirementsUntilAvailable(iconAchievement);

                if (this.statFileWriter.hasAchievementUnlocked(iconAchievement))
                {
                    float unlockedBrightness = 0.75F;
                    GlStateManager.color(unlockedBrightness, unlockedBrightness, unlockedBrightness, 1.0F);
                }
                else if (this.statFileWriter.canUnlockAchievement(iconAchievement))
                {
                    float availableBrightness = 1.0F;
                    GlStateManager.color(availableBrightness, availableBrightness, availableBrightness, 1.0F);
                }
                else if (iconRequirementCount < 3)
                {
                    float nearBrightness = 0.3F;
                    GlStateManager.color(nearBrightness, nearBrightness, nearBrightness, 1.0F);
                }
                else if (iconRequirementCount == 3)
                {
                    float farBrightness = 0.2F;
                    GlStateManager.color(farBrightness, farBrightness, farBrightness, 1.0F);
                }
                else
                {
                    if (iconRequirementCount != 4)
                    {
                        continue;
                    }

                    float farthestBrightness = 0.1F;
                    GlStateManager.color(farthestBrightness, farthestBrightness, farthestBrightness, 1.0F);
                }

                this.mc.getTextureManager().bindTexture(ACHIEVEMENT_BACKGROUND);

                if (iconAchievement.getSpecial())
                {
                    this.drawTexturedModalRect(iconX - 2, iconY - 2, 26, 202, 26, 26);
                }
                else
                {
                    this.drawTexturedModalRect(iconX - 2, iconY - 2, 0, 202, 26, 26);
                }

                if (!this.statFileWriter.canUnlockAchievement(iconAchievement))
                {
                    float lockedItemBrightness = 0.1F;
                    GlStateManager.color(lockedItemBrightness, lockedItemBrightness, lockedItemBrightness, 1.0F);
                    this.itemRender.isNotRenderingEffectsInGUI(false);
                }

                GlStateManager.enableLighting();
                GlStateManager.enableCull();
                this.itemRender.renderItemAndEffectIntoGUI(iconAchievement.theItemStack, iconX + 3, iconY + 3);
                GlStateManager.blendFunc(770, 771);
                GlStateManager.disableLighting();

                if (!this.statFileWriter.canUnlockAchievement(iconAchievement))
                {
                    this.itemRender.isNotRenderingEffectsInGUI(true);
                }

                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

                if (scaledMouseX >= iconX && scaledMouseX <= iconX + 22 && scaledMouseY >= iconY && scaledMouseY <= iconY + 22)
                {
                    achievement = iconAchievement;
                }
            }
        }

        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(ACHIEVEMENT_BACKGROUND);
        this.drawTexturedModalRect(x, y, 0, 0, this.imageWidth, this.imageHeight);
        this.zLevel = 0.0F;
        GlStateManager.depthFunc(515);
        GlStateManager.disableDepth();
        GlStateManager.enableTexture2D();
        super.drawScreen(mouseX, mouseY, partialTicks);

        if (achievement != null)
        {
            String unformattedText = achievement.getStatName().getUnformattedText();
            String description = achievement.getDescription();
            int tooltipX = mouseX + 12;
            int tooltipY = mouseY - 4;
            int hoverRequirementCount = this.statFileWriter.countRequirementsUntilAvailable(achievement);

            if (this.statFileWriter.canUnlockAchievement(achievement))
            {
                int maxLength = Math.max(this.fontRendererObj.getStringWidth(unformattedText), 120);
                int descriptionHeight = this.fontRendererObj.splitStringWidth(description, maxLength);

                if (this.statFileWriter.hasAchievementUnlocked(achievement))
                {
                    descriptionHeight += 12;
                }

                this.drawGradientRect(tooltipX - 3, tooltipY - 3, tooltipX + maxLength + 3, tooltipY + descriptionHeight + 3 + 12, -1073741824, -1073741824);
                this.fontRendererObj.drawSplitString(description, tooltipX, tooltipY + 12, maxLength, -6250336);

                if (this.statFileWriter.hasAchievementUnlocked(achievement))
                {
                    this.fontRendererObj.drawStringWithShadow(I18n.format("achievement.taken"), tooltipX, tooltipY + descriptionHeight + 4, -7302913);
                }
            }
            else if (hoverRequirementCount == 3)
            {
                unformattedText = I18n.format("achievement.unknown");
                int unknownTooltipWidth = Math.max(this.fontRendererObj.getStringWidth(unformattedText), 120);
                String unknownRequirementText = new ChatComponentTranslation("achievement.requires", achievement.parentAchievement.getStatName()).getUnformattedText();
                int unknownRequirementHeight = this.fontRendererObj.splitStringWidth(unknownRequirementText, unknownTooltipWidth);
                this.drawGradientRect(tooltipX - 3, tooltipY - 3, tooltipX + unknownTooltipWidth + 3, tooltipY + unknownRequirementHeight + 12 + 3, -1073741824, -1073741824);
                this.fontRendererObj.drawSplitString(unknownRequirementText, tooltipX, tooltipY + 12, unknownTooltipWidth, -9416624);
            }
            else if (hoverRequirementCount < 3)
            {
                int lockedTooltipWidth = Math.max(this.fontRendererObj.getStringWidth(unformattedText), 120);
                String lockedRequirementText = new ChatComponentTranslation("achievement.requires", achievement.parentAchievement.getStatName()).getUnformattedText();
                int lockedRequirementHeight = this.fontRendererObj.splitStringWidth(lockedRequirementText, lockedTooltipWidth);
                this.drawGradientRect(tooltipX - 3, tooltipY - 3, tooltipX + lockedTooltipWidth + 3, tooltipY + lockedRequirementHeight + 12 + 3, -1073741824, -1073741824);
                this.fontRendererObj.drawSplitString(lockedRequirementText, tooltipX, tooltipY + 12, lockedTooltipWidth, -9416624);
            }
            else
            {
                unformattedText = null;
            }

            if (unformattedText != null)
            {
                this.fontRendererObj
                .drawStringWithShadow(
                    unformattedText,
                    tooltipX,
                    tooltipY,
                    this.statFileWriter.canUnlockAchievement(achievement) ? (achievement.getSpecial() ? -128 : -1) : (achievement.getSpecial() ? -8355776 : -8355712)
                );
            }
        }

        GlStateManager.enableDepth();
        GlStateManager.enableLighting();
        RenderHelper.disableStandardItemLighting();
    }

    /**
     * Returns the texture sprite of the given block's default state, used to tile the map background.
     */
    private TextureAtlasSprite getBlockTexture(Block block)
    {
        return Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes().getTexture(block.getDefaultState());
    }

    @Override
    public boolean doesGuiPauseGame()
    {
        return !this.loadingAchievements;
    }
}
