package net.minecraft.client.gui;

import com.google.common.base.Predicate;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.FoodStats;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StringUtils;
import net.minecraft.world.border.WorldBorder;

public class GuiIngame extends Gui
{
    private static final ResourceLocation vignetteTexPath = new ResourceLocation("textures/misc/vignette.png");
    private static final ResourceLocation widgetsTexPath = new ResourceLocation("textures/gui/widgets.png");
    private static final ResourceLocation pumpkinBlurTexPath = new ResourceLocation("textures/misc/pumpkinblur.png");
    private final Random rand = new Random();
    private final Minecraft mc;
    private final RenderItem itemRenderer;
    private final GuiNewChat persistantChatGUI;
    private int updateCounter;
    private String recordPlaying = "";
    private int recordPlayingUpFor;
    private boolean recordIsPlaying;
    public float prevVignetteBrightness = 1.0F;
    private int remainingHighlightTicks;
    private ItemStack highlightingItemStack;
    private final GuiOverlayDebug overlayDebug;
    private final GuiSpectator spectatorGui;
    private final GuiPlayerTabOverlay overlayPlayerList;
    private int titlesTimer;
    private String displayedTitle = "";
    private String displayedSubTitle = "";
    private int titleFadeIn;
    private int titleDisplayTime;
    private int titleFadeOut;
    private int playerHealth = 0;
    private int lastPlayerHealth = 0;
    private long lastSystemTime = 0L;
    private long healthUpdateCounter = 0L;

    public GuiIngame(Minecraft mcIn)
    {
        this.mc = mcIn;
        this.itemRenderer = mcIn.getRenderItem();
        this.overlayDebug = new GuiOverlayDebug(mcIn);
        this.spectatorGui = new GuiSpectator(mcIn);
        this.persistantChatGUI = new GuiNewChat(mcIn);
        this.overlayPlayerList = new GuiPlayerTabOverlay(mcIn, this);
        this.setDefaultTitlesTimes();
    }

    public void setDefaultTitlesTimes()
    {
        this.titleFadeIn = 10;
        this.titleDisplayTime = 70;
        this.titleFadeOut = 20;
    }

    public void renderGameOverlay(float partialTicks)
    {
        ScaledResolution scaledResolution = new ScaledResolution(this.mc);
        int scaledWidth = scaledResolution.getScaledWidth();
        int scaledHeight = scaledResolution.getScaledHeight();
        this.mc.entityRenderer.setupOverlayRendering();
        GlStateManager.enableBlend();

        if (Minecraft.isFancyGraphicsEnabled())
        {
            this.renderVignette(this.mc.thePlayer.getBrightness(partialTicks), scaledResolution);
        }
        else
        {
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        }

        ItemStack itemStack = this.mc.thePlayer.inventory.armorItemInSlot(3);

        if (this.mc.gameSettings.thirdPersonView == 0 && itemStack != null && itemStack.getItem() == Item.getItemFromBlock(Blocks.pumpkin))
        {
            this.renderPumpkinOverlay(scaledResolution);
        }

        if (!this.mc.thePlayer.isPotionActive(Potion.confusion))
        {
            float timeInPortal = this.mc.thePlayer.prevTimeInPortal
                      + (this.mc.thePlayer.timeInPortal - this.mc.thePlayer.prevTimeInPortal) * partialTicks;

            if (timeInPortal > 0.0F)
            {
                this.renderPortal(timeInPortal, scaledResolution);
            }
        }

        if (this.mc.playerController.isSpectator())
        {
            this.spectatorGui.renderTooltip(scaledResolution, partialTicks);
        }
        else
        {
            this.renderTooltip(scaledResolution, partialTicks);
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(icons);
        GlStateManager.enableBlend();

        if (this.showCrosshair())
        {
            GlStateManager.tryBlendFuncSeparate(775, 769, 1, 0);
            GlStateManager.enableAlpha();
            this.drawTexturedModalRect(scaledWidth / 2 - 7, scaledHeight / 2 - 7, 0, 0, 16, 16);
        }

        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        this.mc.mcProfiler.startSection("bossHealth");
        this.renderBossHealth();
        this.mc.mcProfiler.endSection();

        if (this.mc.playerController.shouldDrawHUD())
        {
            this.renderPlayerStats(scaledResolution);
        }

        GlStateManager.disableBlend();

        if (this.mc.thePlayer.getSleepTimer() > 0)
        {
            this.mc.mcProfiler.startSection("sleep");
            GlStateManager.disableDepth();
            GlStateManager.disableAlpha();
            int sleepTimer = this.mc.thePlayer.getSleepTimer();
            float sleepFadeAmount = sleepTimer / 100.0F;

            if (sleepFadeAmount > 1.0F)
            {
                sleepFadeAmount = 1.0F - (sleepTimer - 100) / 10.0F;
            }

            int color = (int)(220.0F * sleepFadeAmount) << 24 | 1052704;
            drawRect(0, 0, scaledWidth, scaledHeight, color);
            GlStateManager.enableAlpha();
            GlStateManager.enableDepth();
            this.mc.mcProfiler.endSection();
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        int x = scaledWidth / 2 - 91;

        if (this.mc.thePlayer.isRidingHorse())
        {
            this.renderHorseJumpBar(scaledResolution, x);
        }
        else if (this.mc.playerController.gameIsSurvivalOrAdventure())
        {
            this.renderExpBar(scaledResolution, x);
        }

        if (this.mc.gameSettings.heldItemTooltips && !this.mc.playerController.isSpectator())
        {
            this.renderSelectedItem(scaledResolution);
        }
        else if (this.mc.thePlayer.isSpectator())
        {
            this.spectatorGui.renderSelectedItem(scaledResolution);
        }

        if (this.mc.isDemo())
        {
            this.renderDemo(scaledResolution);
        }

        if (this.mc.gameSettings.showDebugInfo)
        {
            this.overlayDebug.renderDebugInfo(scaledResolution);
        }

        if (this.recordPlayingUpFor > 0)
        {
            this.mc.mcProfiler.startSection("overlayMessage");
            float recordTicksLeft = this.recordPlayingUpFor - partialTicks;
            int recordTextAlpha = (int)(recordTicksLeft * 255.0F / 20.0F);

            if (recordTextAlpha > 255)
            {
                recordTextAlpha = 255;
            }

            if (recordTextAlpha > 8)
            {
                GlStateManager.pushMatrix();
                GlStateManager.translate(scaledWidth / 2, scaledHeight - 68, 0.0F);
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                int recordTextColor = 16777215;

                if (this.recordIsPlaying)
                {
                    recordTextColor = MathHelper.hsvToRGB(recordTicksLeft / 50.0F, 0.7F, 0.6F) & 16777215;
                }

                this.getFontRenderer().drawString(this.recordPlaying, -this.getFontRenderer().getStringWidth(this.recordPlaying) / 2, -4, recordTextColor + (recordTextAlpha << 24 & 0xFF000000));
                GlStateManager.disableBlend();
                GlStateManager.popMatrix();
            }

            this.mc.mcProfiler.endSection();
        }

        if (this.titlesTimer > 0)
        {
            this.mc.mcProfiler.startSection("titleAndSubtitle");
            float titleTicksLeft = this.titlesTimer - partialTicks;
            int titleAlpha = 255;

            if (this.titlesTimer > this.titleFadeOut + this.titleDisplayTime)
            {
                float titleElapsedTicks = this.titleFadeIn + this.titleDisplayTime + this.titleFadeOut - titleTicksLeft;
                titleAlpha = (int)(titleElapsedTicks * 255.0F / this.titleFadeIn);
            }

            if (this.titlesTimer <= this.titleFadeOut)
            {
                float fadeOutTicksLeft = titleTicksLeft;
                titleAlpha = (int)(fadeOutTicksLeft * 255.0F / this.titleFadeOut);
            }

            titleAlpha = MathHelper.clamp_int(titleAlpha, 0, 255);

            if (titleAlpha > 8)
            {
                GlStateManager.pushMatrix();
                GlStateManager.translate(scaledWidth / 2, scaledHeight / 2, 0.0F);
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                GlStateManager.pushMatrix();
                GlStateManager.scale(4.0F, 4.0F, 4.0F);
                int titleAlphaMask = titleAlpha << 24 & 0xFF000000;
                this.getFontRenderer().drawString(this.displayedTitle, -this.getFontRenderer().getStringWidth(this.displayedTitle) / 2, -10.0F, 16777215 | titleAlphaMask, true);
                GlStateManager.popMatrix();
                GlStateManager.pushMatrix();
                GlStateManager.scale(2.0F, 2.0F, 2.0F);
                this.getFontRenderer().drawString(this.displayedSubTitle, -this.getFontRenderer().getStringWidth(this.displayedSubTitle) / 2, 5.0F, 16777215 | titleAlphaMask, true);
                GlStateManager.popMatrix();
                GlStateManager.disableBlend();
                GlStateManager.popMatrix();
            }

            this.mc.mcProfiler.endSection();
        }

        Scoreboard scoreboard = this.mc.theWorld.getScoreboard();
        ScoreObjective scoreObjective = null;
        ScorePlayerTeam playersTeam = scoreboard.getPlayersTeam(this.mc.thePlayer.getName());

        if (playersTeam != null)
        {
            int colorIndex = playersTeam.getChatFormat().getColorIndex();

            if (colorIndex >= 0)
            {
                scoreObjective = scoreboard.getObjectiveInDisplaySlot(3 + colorIndex);
            }
        }

        ScoreObjective displayedObjective = scoreObjective != null ? scoreObjective : scoreboard.getObjectiveInDisplaySlot(1);

        if (displayedObjective != null)
        {
            this.renderScoreboard(displayedObjective, scaledResolution);
        }

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlpha();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, scaledHeight - 48, 0.0F);
        this.mc.mcProfiler.startSection("chat");
        this.persistantChatGUI.drawChat(this.updateCounter);
        this.mc.mcProfiler.endSection();
        GlStateManager.popMatrix();
        displayedObjective = scoreboard.getObjectiveInDisplaySlot(0);

        if (!this.mc.gameSettings.keyBindPlayerList.isKeyDown()
                || this.mc.isIntegratedServerRunning() && this.mc.thePlayer.sendQueue.getPlayerInfoMap().size() <= 1 && displayedObjective == null)
        {
            this.overlayPlayerList.updatePlayerList(false);
        }
        else
        {
            this.overlayPlayerList.updatePlayerList(true);
            this.overlayPlayerList.renderPlayerlist(scaledWidth, scoreboard, displayedObjective);
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableLighting();
        GlStateManager.enableAlpha();
    }

    protected void renderTooltip(ScaledResolution sr, float partialTicks)
    {
        if (this.mc.getRenderViewEntity() instanceof EntityPlayer)
        {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            this.mc.getTextureManager().bindTexture(widgetsTexPath);
            EntityPlayer entityPlayer = (EntityPlayer)this.mc.getRenderViewEntity();
            int screenCenterX = sr.getScaledWidth() / 2;
            float zLevel = this.zLevel;
            this.zLevel = -90.0F;
            this.drawTexturedModalRect(screenCenterX - 91, sr.getScaledHeight() - 22, 0, 0, 182, 22);
            this.drawTexturedModalRect(screenCenterX - 91 - 1 + entityPlayer.inventory.currentItem * 20, sr.getScaledHeight() - 22 - 1, 0, 22, 24, 23);
            this.zLevel = zLevel;
            GlStateManager.enableRescaleNormal();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            RenderHelper.enableGUIStandardItemLighting();

            for (int index = 0; index < 9; index++)
            {
                int xPos = sr.getScaledWidth() / 2 - 90 + index * 20 + 2;
                int yPos = sr.getScaledHeight() - 16 - 3;
                this.renderHotbarItem(index, xPos, yPos, partialTicks, entityPlayer);
            }

            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableBlend();
        }
    }

    public void renderHorseJumpBar(ScaledResolution scaledRes, int x)
    {
        this.mc.mcProfiler.startSection("jumpBar");
        this.mc.getTextureManager().bindTexture(Gui.icons);
        float horseJumpPower = this.mc.thePlayer.getHorseJumpPower();
        int width = 182;
        int filledWidth = (int)(horseJumpPower * (width + 1));
        int y = scaledRes.getScaledHeight() - 32 + 3;
        this.drawTexturedModalRect(x, y, 0, 84, width, 5);

        if (filledWidth > 0)
        {
            this.drawTexturedModalRect(x, y, 0, 89, filledWidth, 5);
        }

        this.mc.mcProfiler.endSection();
    }

    public void renderExpBar(ScaledResolution scaledRes, int x)
    {
        this.mc.mcProfiler.startSection("expBar");
        this.mc.getTextureManager().bindTexture(Gui.icons);
        int xpBarCap = this.mc.thePlayer.xpBarCap();

        if (xpBarCap > 0)
        {
            int width = 182;
            int filledWidth = (int)(this.mc.thePlayer.experience * (width + 1));
            int y = scaledRes.getScaledHeight() - 32 + 3;
            this.drawTexturedModalRect(x, y, 0, 64, width, 5);

            if (filledWidth > 0)
            {
                this.drawTexturedModalRect(x, y, 0, 69, filledWidth, 5);
            }
        }

        this.mc.mcProfiler.endSection();

        if (this.mc.thePlayer.experienceLevel > 0)
        {
            this.mc.mcProfiler.startSection("expLevel");
            int color = 8453920;
            String text = "" + this.mc.thePlayer.experienceLevel;
            int levelTextX = (scaledRes.getScaledWidth() - this.getFontRenderer().getStringWidth(text)) / 2;
            int levelTextY = scaledRes.getScaledHeight() - 31 - 4;
            int outlineColor = 0;
            this.getFontRenderer().drawString(text, levelTextX + 1, levelTextY, 0);
            this.getFontRenderer().drawString(text, levelTextX - 1, levelTextY, 0);
            this.getFontRenderer().drawString(text, levelTextX, levelTextY + 1, 0);
            this.getFontRenderer().drawString(text, levelTextX, levelTextY - 1, 0);
            this.getFontRenderer().drawString(text, levelTextX, levelTextY, color);
            this.mc.mcProfiler.endSection();
        }
    }

    public void renderSelectedItem(ScaledResolution scaledRes)
    {
        this.mc.mcProfiler.startSection("selectedItemName");

        if (this.remainingHighlightTicks > 0 && this.highlightingItemStack != null)
        {
            String displayName = this.highlightingItemStack.getDisplayName();

            if (this.highlightingItemStack.hasDisplayName())
            {
                displayName = EnumChatFormatting.ITALIC + displayName;
            }

            int x = (scaledRes.getScaledWidth() - this.getFontRenderer().getStringWidth(displayName)) / 2;
            int y = scaledRes.getScaledHeight() - 59;

            if (!this.mc.playerController.shouldDrawHUD())
            {
                y += 14;
            }

            int highlightAlpha = (int)(this.remainingHighlightTicks * 256.0F / 10.0F);

            if (highlightAlpha > 255)
            {
                highlightAlpha = 255;
            }

            if (highlightAlpha > 0)
            {
                GlStateManager.pushMatrix();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                this.getFontRenderer().drawStringWithShadow(displayName, x, y, 16777215 + (highlightAlpha << 24));
                GlStateManager.disableBlend();
                GlStateManager.popMatrix();
            }
        }

        this.mc.mcProfiler.endSection();
    }

    public void renderDemo(ScaledResolution scaledRes)
    {
        this.mc.mcProfiler.startSection("demo");
        String text = "";

        if (this.mc.theWorld.getTotalWorldTime() >= 120500L)
        {
            text = I18n.format("demo.demoExpired");
        }
        else
        {
            text = I18n.format("demo.remainingTime", StringUtils.ticksToElapsedTime((int)(120500L - this.mc.theWorld.getTotalWorldTime())));
        }

        int stringWidth = this.getFontRenderer().getStringWidth(text);
        this.getFontRenderer().drawStringWithShadow(text, scaledRes.getScaledWidth() - stringWidth - 10, 5.0F, 16777215);
        this.mc.mcProfiler.endSection();
    }

    protected boolean showCrosshair()
    {
        if (this.mc.gameSettings.showDebugInfo
                && !this.mc.thePlayer.hasReducedDebug()
                && !this.mc.gameSettings.reducedDebugInfo)
        {
            return false;
        }

        if (this.mc.playerController.isSpectator())
        {
            if (this.mc.pointedEntity != null)
            {
                return true;
            }

            if (this.mc.objectMouseOver != null && this.mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
            {
                BlockPos blockPos = this.mc.objectMouseOver.getBlockPos();

                if (this.mc.theWorld.getTileEntity(blockPos) instanceof IInventory)
                {
                    return true;
                }
            }

            return false;
        }
        else
        {
            return true;
        }
    }

    private void renderScoreboard(ScoreObjective objective, ScaledResolution scaledRes)
    {
        Scoreboard scoreboard = objective.getScoreboard();
        Collection<Score> sortedScores = scoreboard.getSortedScores(objective);
        List<Score> list = Lists.newArrayList(Iterables.filter(sortedScores, new Predicate<Score>()
        {
            public boolean apply(Score p_apply_1_)
            {
                return p_apply_1_.getPlayerName() != null && !p_apply_1_.getPlayerName().startsWith("#");
            }
        }));

        if (list.size() > 15)
        {
            sortedScores = Lists.newArrayList(Iterables.skip(list, sortedScores.size() - 15));
        }
        else
        {
            sortedScores = list;
        }

        int stringWidth = this.getFontRenderer().getStringWidth(objective.getDisplayName());

        for (Score score : sortedScores)
        {
            ScorePlayerTeam playersTeam = scoreboard.getPlayersTeam(score.getPlayerName());
            String text = ScorePlayerTeam.formatPlayerName(playersTeam, score.getPlayerName()) + ": " + EnumChatFormatting.RED + score.getScorePoints();
            stringWidth = Math.max(stringWidth, this.getFontRenderer().getStringWidth(text));
        }

        int listHeight = sortedScores.size() * this.getFontRenderer().FONT_HEIGHT;
        int bottomY = scaledRes.getScaledHeight() / 2 + listHeight / 3;
        int rightMargin = 3;
        int leftX = scaledRes.getScaledWidth() - stringWidth - rightMargin;
        int row = 0;

        for (Score rowScore : sortedScores)
        {
            row++;
            ScorePlayerTeam scoreTeam = scoreboard.getPlayersTeam(rowScore.getPlayerName());
            String playerName = ScorePlayerTeam.formatPlayerName(scoreTeam, rowScore.getPlayerName());
            String scoreText = EnumChatFormatting.RED + "" + rowScore.getScorePoints();
            int x = leftX;
            int top = bottomY - row * this.getFontRenderer().FONT_HEIGHT;
            int right = scaledRes.getScaledWidth() - rightMargin + 2;
            drawRect(x - 2, top, right, top + this.getFontRenderer().FONT_HEIGHT, 1342177280);
            this.getFontRenderer().drawString(playerName, x, top, 553648127);
            this.getFontRenderer().drawString(scoreText, right - this.getFontRenderer().getStringWidth(scoreText), top, 553648127);

            if (row == sortedScores.size())
            {
                String displayName = objective.getDisplayName();
                drawRect(x - 2, top - this.getFontRenderer().FONT_HEIGHT - 1, right, top - 1, 1610612736);
                drawRect(x - 2, top - 1, right, top, 1342177280);
                this.getFontRenderer().drawString(displayName, x + stringWidth / 2 - this.getFontRenderer().getStringWidth(displayName) / 2, top - this.getFontRenderer().FONT_HEIGHT, 553648127);
            }
        }
    }

    private void renderPlayerStats(ScaledResolution scaledRes)
    {
        if (this.mc.getRenderViewEntity() instanceof EntityPlayer)
        {
            EntityPlayer entityPlayer = (EntityPlayer)this.mc.getRenderViewEntity();
            int playerHealth = MathHelper.ceiling_float_int(entityPlayer.getHealth());
            boolean isHealthBlinking = this.healthUpdateCounter > this.updateCounter && (this.healthUpdateCounter - this.updateCounter) / 3L % 2L == 1L;

            if (playerHealth < this.playerHealth && entityPlayer.hurtResistantTime > 0)
            {
                this.lastSystemTime = Minecraft.getSystemTime();
                this.healthUpdateCounter = this.updateCounter + 20;
            }
            else if (playerHealth > this.playerHealth && entityPlayer.hurtResistantTime > 0)
            {
                this.lastSystemTime = Minecraft.getSystemTime();
                this.healthUpdateCounter = this.updateCounter + 10;
            }

            if (Minecraft.getSystemTime() - this.lastSystemTime > 1000L)
            {
                this.playerHealth = playerHealth;
                this.lastPlayerHealth = playerHealth;
                this.lastSystemTime = Minecraft.getSystemTime();
            }

            this.playerHealth = playerHealth;
            int lastPlayerHealth = this.lastPlayerHealth;
            this.rand.setSeed(this.updateCounter * 312871);
            boolean isFoodBlinking = false;
            FoodStats foodStats = entityPlayer.getFoodStats();
            int foodLevel = foodStats.getFoodLevel();
            int prevFoodLevel = foodStats.getPrevFoodLevel();
            IAttributeInstance entityAttribute = entityPlayer.getEntityAttribute(SharedMonsterAttributes.maxHealth);
            int leftX = scaledRes.getScaledWidth() / 2 - 91;
            int rightX = scaledRes.getScaledWidth() / 2 + 91;
            int statusBarY = scaledRes.getScaledHeight() - 39;
            float attributeValue = (float)entityAttribute.getAttributeValue();
            float absorptionAmount = entityPlayer.getAbsorptionAmount();
            int heartRows = MathHelper.ceiling_float_int((attributeValue + absorptionAmount) / 2.0F / 10.0F);
            int heartRowSpacing = Math.max(10 - (heartRows - 2), 3);
            int y = statusBarY - (heartRows - 1) * heartRowSpacing - 10;
            float remainingAbsorption = absorptionAmount;
            int totalArmorValue = entityPlayer.getTotalArmorValue();
            int regenHeartIndex = -1;

            if (entityPlayer.isPotionActive(Potion.regeneration))
            {
                regenHeartIndex = this.updateCounter % MathHelper.ceiling_float_int(attributeValue + 5.0F);
            }

            this.mc.mcProfiler.startSection("armor");

            for (int index = 0; index < 10; index++)
            {
                if (totalArmorValue > 0)
                {
                    int x = leftX + index * 8;

                    if (index * 2 + 1 < totalArmorValue)
                    {
                        this.drawTexturedModalRect(x, y, 34, 9, 9, 9);
                    }

                    if (index * 2 + 1 == totalArmorValue)
                    {
                        this.drawTexturedModalRect(x, y, 25, 9, 9, 9);
                    }

                    if (index * 2 + 1 > totalArmorValue)
                    {
                        this.drawTexturedModalRect(x, y, 16, 9, 9, 9);
                    }
                }
            }

            this.mc.mcProfiler.endStartSection("health");

            for (int heartIndex = MathHelper.ceiling_float_int((attributeValue + absorptionAmount) / 2.0F) - 1; heartIndex >= 0; heartIndex--)
            {
                int heartTextureU = 16;

                if (entityPlayer.isPotionActive(Potion.poison))
                {
                    heartTextureU += 36;
                }
                else if (entityPlayer.isPotionActive(Potion.wither))
                {
                    heartTextureU += 72;
                }

                int heartBackgroundOffset = 0;

                if (isHealthBlinking)
                {
                    heartBackgroundOffset = 1;
                }

                int heartRow = MathHelper.ceiling_float_int((heartIndex + 1) / 10.0F) - 1;
                int heartX = leftX + heartIndex % 10 * 8;
                int heartY = statusBarY - heartRow * heartRowSpacing;

                if (playerHealth <= 4)
                {
                    heartY += this.rand.nextInt(2);
                }

                if (heartIndex == regenHeartIndex)
                {
                    heartY -= 2;
                }

                int heartTextureRow = 0;

                if (entityPlayer.worldObj.getWorldInfo().isHardcoreModeEnabled())
                {
                    heartTextureRow = 5;
                }

                this.drawTexturedModalRect(heartX, heartY, 16 + heartBackgroundOffset * 9, 9 * heartTextureRow, 9, 9);

                if (isHealthBlinking)
                {
                    if (heartIndex * 2 + 1 < lastPlayerHealth)
                    {
                        this.drawTexturedModalRect(heartX, heartY, heartTextureU + 54, 9 * heartTextureRow, 9, 9);
                    }

                    if (heartIndex * 2 + 1 == lastPlayerHealth)
                    {
                        this.drawTexturedModalRect(heartX, heartY, heartTextureU + 63, 9 * heartTextureRow, 9, 9);
                    }
                }

                if (remainingAbsorption > 0.0F)
                {
                    if (remainingAbsorption == absorptionAmount && absorptionAmount % 2.0F == 1.0F)
                    {
                        this.drawTexturedModalRect(heartX, heartY, heartTextureU + 153, 9 * heartTextureRow, 9, 9);
                    }
                    else
                    {
                        this.drawTexturedModalRect(heartX, heartY, heartTextureU + 144, 9 * heartTextureRow, 9, 9);
                    }

                    remainingAbsorption -= 2.0F;
                }
                else
                {
                    if (heartIndex * 2 + 1 < playerHealth)
                    {
                        this.drawTexturedModalRect(heartX, heartY, heartTextureU + 36, 9 * heartTextureRow, 9, 9);
                    }

                    if (heartIndex * 2 + 1 == playerHealth)
                    {
                        this.drawTexturedModalRect(heartX, heartY, heartTextureU + 45, 9 * heartTextureRow, 9, 9);
                    }
                }
            }

            Entity ridingEntity = entityPlayer.ridingEntity;

            if (ridingEntity == null)
            {
                this.mc.mcProfiler.endStartSection("food");

                for (int foodIndex = 0; foodIndex < 10; foodIndex++)
                {
                    int foodY = statusBarY;
                    int foodTextureU = 16;
                    int foodBackgroundOffset = 0;

                    if (entityPlayer.isPotionActive(Potion.hunger))
                    {
                        foodTextureU += 36;
                        foodBackgroundOffset = 13;
                    }

                    if (entityPlayer.getFoodStats().getSaturationLevel() <= 0.0F && this.updateCounter % (foodLevel * 3 + 1) == 0)
                    {
                        foodY += this.rand.nextInt(3) - 1;
                    }

                    if (isFoodBlinking)
                    {
                        foodBackgroundOffset = 1;
                    }

                    int foodX = rightX - foodIndex * 8 - 9;
                    this.drawTexturedModalRect(foodX, foodY, 16 + foodBackgroundOffset * 9, 27, 9, 9);

                    if (isFoodBlinking)
                    {
                        if (foodIndex * 2 + 1 < prevFoodLevel)
                        {
                            this.drawTexturedModalRect(foodX, foodY, foodTextureU + 54, 27, 9, 9);
                        }

                        if (foodIndex * 2 + 1 == prevFoodLevel)
                        {
                            this.drawTexturedModalRect(foodX, foodY, foodTextureU + 63, 27, 9, 9);
                        }
                    }

                    if (foodIndex * 2 + 1 < foodLevel)
                    {
                        this.drawTexturedModalRect(foodX, foodY, foodTextureU + 36, 27, 9, 9);
                    }

                    if (foodIndex * 2 + 1 == foodLevel)
                    {
                        this.drawTexturedModalRect(foodX, foodY, foodTextureU + 45, 27, 9, 9);
                    }
                }
            }
            else if (ridingEntity instanceof EntityLivingBase)
            {
                this.mc.mcProfiler.endStartSection("mountHealth");
                EntityLivingBase entityLivingBase = (EntityLivingBase)ridingEntity;
                int mountHealth = (int)Math.ceil(entityLivingBase.getHealth());
                float maxHealth = entityLivingBase.getMaxHealth();
                int remainingMountHearts = (int)(maxHealth + 0.5F) / 2;

                if (remainingMountHearts > 30)
                {
                    remainingMountHearts = 30;
                }

                int mountHeartY = statusBarY;

                for (int rowHealthOffset = 0; remainingMountHearts > 0; rowHealthOffset += 20)
                {
                    int heartsInRow = Math.min(remainingMountHearts, 10);
                    remainingMountHearts -= heartsInRow;

                    for (int mountHeartIndex = 0; mountHeartIndex < heartsInRow; mountHeartIndex++)
                    {
                        int mountTextureU = 52;
                        int mountBackgroundOffset = 0;

                        if (isFoodBlinking)
                        {
                            mountBackgroundOffset = 1;
                        }

                        int mountHeartX = rightX - mountHeartIndex * 8 - 9;
                        this.drawTexturedModalRect(mountHeartX, mountHeartY, mountTextureU + mountBackgroundOffset * 9, 9, 9, 9);

                        if (mountHeartIndex * 2 + 1 + rowHealthOffset < mountHealth)
                        {
                            this.drawTexturedModalRect(mountHeartX, mountHeartY, mountTextureU + 36, 9, 9, 9);
                        }

                        if (mountHeartIndex * 2 + 1 + rowHealthOffset == mountHealth)
                        {
                            this.drawTexturedModalRect(mountHeartX, mountHeartY, mountTextureU + 45, 9, 9, 9);
                        }
                    }

                    mountHeartY -= 10;
                }
            }

            this.mc.mcProfiler.endStartSection("air");

            if (entityPlayer.isInsideOfMaterial(Material.water))
            {
                int air = this.mc.thePlayer.getAir();
                int fullBubbles = MathHelper.ceiling_double_int((air - 2) * 10.0 / 300.0);
                int poppingBubbles = MathHelper.ceiling_double_int(air * 10.0 / 300.0) - fullBubbles;

                for (int bubbleIndex = 0; bubbleIndex < fullBubbles + poppingBubbles; bubbleIndex++)
                {
                    if (bubbleIndex < fullBubbles)
                    {
                        this.drawTexturedModalRect(rightX - bubbleIndex * 8 - 9, y, 16, 18, 9, 9);
                    }
                    else
                    {
                        this.drawTexturedModalRect(rightX - bubbleIndex * 8 - 9, y, 25, 18, 9, 9);
                    }
                }
            }

            this.mc.mcProfiler.endSection();
        }
    }

    private void renderBossHealth()
    {
        if (BossStatus.bossName != null && BossStatus.statusBarTime > 0)
        {
            BossStatus.statusBarTime--;
            FontRenderer fontRendererObj = this.mc.fontRendererObj;
            ScaledResolution scaledResolution = new ScaledResolution(this.mc);
            int scaledWidth = scaledResolution.getScaledWidth();
            int width = 182;
            int x = scaledWidth / 2 - width / 2;
            int filledWidth = (int)(BossStatus.healthScale * (width + 1));
            int y = 12;
            this.drawTexturedModalRect(x, y, 0, 74, width, 5);
            this.drawTexturedModalRect(x, y, 0, 74, width, 5);

            if (filledWidth > 0)
            {
                this.drawTexturedModalRect(x, y, 0, 79, filledWidth, 5);
            }

            String bossName = BossStatus.bossName;
            this.getFontRenderer().drawStringWithShadow(bossName, scaledWidth / 2 - this.getFontRenderer().getStringWidth(bossName) / 2, y - 10, 16777215);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            this.mc.getTextureManager().bindTexture(icons);
        }
    }

    private void renderPumpkinOverlay(ScaledResolution scaledRes)
    {
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableAlpha();
        this.mc.getTextureManager().bindTexture(pumpkinBlurTexPath);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(0.0, scaledRes.getScaledHeight(), -90.0).tex(0.0, 1.0).endVertex();
        worldRenderer.pos(scaledRes.getScaledWidth(), scaledRes.getScaledHeight(), -90.0).tex(1.0, 1.0).endVertex();
        worldRenderer.pos(scaledRes.getScaledWidth(), 0.0, -90.0).tex(1.0, 0.0).endVertex();
        worldRenderer.pos(0.0, 0.0, -90.0).tex(0.0, 0.0).endVertex();
        instance.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderVignette(float lightLevel, ScaledResolution scaledRes)
    {
        lightLevel = 1.0F - lightLevel;
        lightLevel = MathHelper.clamp_float(lightLevel, 0.0F, 1.0F);
        WorldBorder worldBorder = this.mc.theWorld.getWorldBorder();
        float closestDistance = (float)worldBorder.getClosestDistance(this.mc.thePlayer);
        double warningMoveDistance = Math.min(
                        worldBorder.getResizeSpeed() * worldBorder.getWarningTime() * 1000.0, Math.abs(worldBorder.getTargetSize() - worldBorder.getDiameter())
                    );
        double effectiveWarningDistance = Math.max(worldBorder.getWarningDistance(), warningMoveDistance);

        if (closestDistance < effectiveWarningDistance)
        {
            closestDistance = 1.0F - (float)(closestDistance / effectiveWarningDistance);
        }
        else
        {
            closestDistance = 0.0F;
        }

        this.prevVignetteBrightness = (float)(this.prevVignetteBrightness + (lightLevel - this.prevVignetteBrightness) * 0.01);
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.tryBlendFuncSeparate(0, 769, 1, 0);

        if (closestDistance > 0.0F)
        {
            GlStateManager.color(0.0F, closestDistance, closestDistance, 1.0F);
        }
        else
        {
            GlStateManager.color(this.prevVignetteBrightness, this.prevVignetteBrightness, this.prevVignetteBrightness, 1.0F);
        }

        this.mc.getTextureManager().bindTexture(vignetteTexPath);
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(0.0, scaledRes.getScaledHeight(), -90.0).tex(0.0, 1.0).endVertex();
        worldRenderer.pos(scaledRes.getScaledWidth(), scaledRes.getScaledHeight(), -90.0).tex(1.0, 1.0).endVertex();
        worldRenderer.pos(scaledRes.getScaledWidth(), 0.0, -90.0).tex(1.0, 0.0).endVertex();
        worldRenderer.pos(0.0, 0.0, -90.0).tex(0.0, 0.0).endVertex();
        instance.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    private void renderPortal(float timeInPortal, ScaledResolution scaledRes)
    {
        if (timeInPortal < 1.0F)
        {
            timeInPortal *= timeInPortal;
            timeInPortal *= timeInPortal;
            timeInPortal = timeInPortal * 0.8F + 0.2F;
        }

        GlStateManager.disableAlpha();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, timeInPortal);
        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        TextureAtlasSprite texture = this.mc.getBlockRendererDispatcher().getBlockModelShapes().getTexture(Blocks.portal.getDefaultState());
        float minU = texture.getMinU();
        float minV = texture.getMinV();
        float maxU = texture.getMaxU();
        float maxV = texture.getMaxV();
        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(0.0, scaledRes.getScaledHeight(), -90.0).tex(minU, maxV).endVertex();
        worldRenderer.pos(scaledRes.getScaledWidth(), scaledRes.getScaledHeight(), -90.0).tex(maxU, maxV).endVertex();
        worldRenderer.pos(scaledRes.getScaledWidth(), 0.0, -90.0).tex(maxU, minV).endVertex();
        worldRenderer.pos(0.0, 0.0, -90.0).tex(minU, minV).endVertex();
        instance.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void renderHotbarItem(int index, int xPos, int yPos, float partialTicks, EntityPlayer player)
    {
        ItemStack itemStack = player.inventory.mainInventory[index];

        if (itemStack != null)
        {
            float popTicksLeft = itemStack.animationsToGo - partialTicks;

            if (popTicksLeft > 0.0F)
            {
                GlStateManager.pushMatrix();
                float popScale = 1.0F + popTicksLeft / 5.0F;
                GlStateManager.translate(xPos + 8, yPos + 12, 0.0F);
                GlStateManager.scale(1.0F / popScale, (popScale + 1.0F) / 2.0F, 1.0F);
                GlStateManager.translate(-(xPos + 8), -(yPos + 12), 0.0F);
            }

            this.itemRenderer.renderItemAndEffectIntoGUI(itemStack, xPos, yPos);

            if (popTicksLeft > 0.0F)
            {
                GlStateManager.popMatrix();
            }

            this.itemRenderer.renderItemOverlays(this.mc.fontRendererObj, itemStack, xPos, yPos);
        }
    }

    public void updateTick()
    {
        if (this.recordPlayingUpFor > 0)
        {
            this.recordPlayingUpFor--;
        }

        if (this.titlesTimer > 0)
        {
            this.titlesTimer--;

            if (this.titlesTimer <= 0)
            {
                this.displayedTitle = "";
                this.displayedSubTitle = "";
            }
        }

        this.updateCounter++;

        if (this.mc.thePlayer != null)
        {
            ItemStack currentItem = this.mc.thePlayer.inventory.getCurrentItem();

            if (currentItem == null)
            {
                this.remainingHighlightTicks = 0;
            }
            else if (this.highlightingItemStack != null
                     && currentItem.getItem() == this.highlightingItemStack.getItem()
                     && ItemStack.areItemStackTagsEqual(currentItem, this.highlightingItemStack)
                     && (currentItem.isItemStackDamageable() || currentItem.getMetadata() == this.highlightingItemStack.getMetadata()))
            {
                if (this.remainingHighlightTicks > 0)
                {
                    this.remainingHighlightTicks--;
                }
            }
            else
            {
                this.remainingHighlightTicks = 40;
            }

            this.highlightingItemStack = currentItem;
        }
    }

    public void setRecordPlayingMessage(String recordName)
    {
        this.setRecordPlaying(I18n.format("record.nowPlaying", recordName), true);
    }

    public void setRecordPlaying(String message, boolean isPlaying)
    {
        this.recordPlaying = message;
        this.recordPlayingUpFor = 60;
        this.recordIsPlaying = isPlaying;
    }

    public void displayTitle(String title, String subTitle, int timeFadeIn, int displayTime, int timeFadeOut)
    {
        if (title == null && subTitle == null && timeFadeIn < 0 && displayTime < 0 && timeFadeOut < 0)
        {
            this.displayedTitle = "";
            this.displayedSubTitle = "";
            this.titlesTimer = 0;
        }
        else if (title != null)
        {
            this.displayedTitle = title;
            this.titlesTimer = this.titleFadeIn + this.titleDisplayTime + this.titleFadeOut;
        }
        else if (subTitle != null)
        {
            this.displayedSubTitle = subTitle;
        }
        else
        {
            if (timeFadeIn >= 0)
            {
                this.titleFadeIn = timeFadeIn;
            }

            if (displayTime >= 0)
            {
                this.titleDisplayTime = displayTime;
            }

            if (timeFadeOut >= 0)
            {
                this.titleFadeOut = timeFadeOut;
            }

            if (this.titlesTimer > 0)
            {
                this.titlesTimer = this.titleFadeIn + this.titleDisplayTime + this.titleFadeOut;
            }
        }
    }

    public void setRecordPlaying(IChatComponent component, boolean isPlaying)
    {
        this.setRecordPlaying(component.getUnformattedText(), isPlaying);
    }

    public GuiNewChat getChatGUI()
    {
        return this.persistantChatGUI;
    }

    public int getUpdateCounter()
    {
        return this.updateCounter;
    }

    public FontRenderer getFontRenderer()
    {
        return this.mc.fontRendererObj;
    }

    public GuiSpectator getSpectatorGui()
    {
        return this.spectatorGui;
    }

    public GuiPlayerTabOverlay getTabList()
    {
        return this.overlayPlayerList;
    }

    public void resetPlayersOverlayFooterHeader()
    {
        this.overlayPlayerList.resetFooterHeader();
    }
}
