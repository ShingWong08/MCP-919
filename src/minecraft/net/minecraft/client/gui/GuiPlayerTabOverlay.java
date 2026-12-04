package net.minecraft.client.gui;

import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Ordering;
import com.mojang.authlib.GameProfile;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

public class GuiPlayerTabOverlay extends Gui
{
    private static final Ordering<NetworkPlayerInfo> ENTRY_ORDERING = Ordering.from(new GuiPlayerTabOverlay.PlayerComparator());
    private final Minecraft mc;
    private final GuiIngame guiIngame;
    private IChatComponent footer;
    private IChatComponent header;
    private long lastTimeOpened;
    private boolean isBeingRendered;

    public GuiPlayerTabOverlay(Minecraft mcIn, GuiIngame guiIngameIn)
    {
        this.mc = mcIn;
        this.guiIngame = guiIngameIn;
    }

    public String getPlayerName(NetworkPlayerInfo networkPlayerInfoIn)
    {
        return networkPlayerInfoIn.getDisplayName() != null
               ? networkPlayerInfoIn.getDisplayName().getFormattedText()
               : ScorePlayerTeam.formatPlayerName(networkPlayerInfoIn.getPlayerTeam(), networkPlayerInfoIn.getGameProfile().name());
    }

    public void updatePlayerList(boolean willBeRendered)
    {
        if (willBeRendered && !this.isBeingRendered)
        {
            this.lastTimeOpened = Minecraft.getSystemTime();
        }

        this.isBeingRendered = willBeRendered;
    }

    public void renderPlayerlist(int width, Scoreboard scoreboardIn, ScoreObjective scoreObjectiveIn)
    {
        NetHandlerPlayClient sendQueue = this.mc.thePlayer.sendQueue;
        List<NetworkPlayerInfo> list = ENTRY_ORDERING.sortedCopy(sendQueue.getPlayerInfoMap());
        int maxNameWidth = 0;
        int maxScoreWidth = 0;

        for (NetworkPlayerInfo networkPlayerInfo : list)
        {
            int stringWidth = this.mc.fontRendererObj.getStringWidth(this.getPlayerName(networkPlayerInfo));
            maxNameWidth = Math.max(maxNameWidth, stringWidth);

            if (scoreObjectiveIn != null && scoreObjectiveIn.getRenderType() != IScoreObjectiveCriteria.EnumRenderType.HEARTS)
            {
                stringWidth = this.mc
                    .fontRendererObj
                    .getStringWidth(" " + scoreboardIn.getValueFromObjective(networkPlayerInfo.getGameProfile().name(), scoreObjectiveIn).getScorePoints());
                maxScoreWidth = Math.max(maxScoreWidth, stringWidth);
            }
        }

        list = list.subList(0, Math.min(list.size(), 80));
        int size = list.size();
        int rowsPerColumn = size;
        int columnCount;

        for (columnCount = 1; rowsPerColumn > 20; rowsPerColumn = (size + columnCount - 1) / columnCount)
        {
            columnCount++;
        }

        boolean showHeads = this.mc.isIntegratedServerRunning() || this.mc.getNetHandler().getNetworkManager().getIsencrypted();
        int scoreColumnWidth;

        if (scoreObjectiveIn != null)
        {
            if (scoreObjectiveIn.getRenderType() == IScoreObjectiveCriteria.EnumRenderType.HEARTS)
            {
                scoreColumnWidth = 90;
            }
            else
            {
                scoreColumnWidth = maxScoreWidth;
            }
        }
        else
        {
            scoreColumnWidth = 0;
        }

        int columnWidth = Math.min(columnCount * ((showHeads ? 9 : 0) + maxNameWidth + scoreColumnWidth + 13), width - 50) / columnCount;
        int listLeft = width / 2 - (columnWidth * columnCount + (columnCount - 1) * 5) / 2;
        int y = 10;
        int panelWidth = columnWidth * columnCount + (columnCount - 1) * 5;
        List<String> headerLines = null;
        List<String> footerLines = null;

        if (this.header != null)
        {
            headerLines = this.mc.fontRendererObj.listFormattedStringToWidth(this.header.getFormattedText(), width - 50);

            for (String text : headerLines)
            {
                panelWidth = Math.max(panelWidth, this.mc.fontRendererObj.getStringWidth(text));
            }
        }

        if (this.footer != null)
        {
            footerLines = this.mc.fontRendererObj.listFormattedStringToWidth(this.footer.getFormattedText(), width - 50);

            for (String measuredFooterLine : footerLines)
            {
                panelWidth = Math.max(panelWidth, this.mc.fontRendererObj.getStringWidth(measuredFooterLine));
            }
        }

        if (headerLines != null)
        {
            drawRect(
                width / 2 - panelWidth / 2 - 1,
                y - 1,
                width / 2 + panelWidth / 2 + 1,
                y + headerLines.size() * this.mc.fontRendererObj.FONT_HEIGHT,
                Integer.MIN_VALUE
            );

            for (String headerLine : headerLines)
            {
                int headerLineWidth = this.mc.fontRendererObj.getStringWidth(headerLine);
                this.mc.fontRendererObj.drawStringWithShadow(headerLine, width / 2 - headerLineWidth / 2, y, -1);
                y += this.mc.fontRendererObj.FONT_HEIGHT;
            }

            y++;
        }

        drawRect(width / 2 - panelWidth / 2 - 1, y - 1, width / 2 + panelWidth / 2 + 1, y + rowsPerColumn * 9, Integer.MIN_VALUE);

        for (int index = 0; index < size; index++)
        {
            int column = index / rowsPerColumn;
            int row = index % rowsPerColumn;
            int left = listLeft + column * columnWidth + column * 5;
            int top = y + row * 9;
            drawRect(left, top, left + columnWidth, top + 8, 553648127);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.enableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

            if (index < list.size())
            {
                NetworkPlayerInfo playerInfo = list.get(index);
                String playerName = this.getPlayerName(playerInfo);
                GameProfile gameProfile = playerInfo.getGameProfile();

                if (showHeads)
                {
                    EntityPlayer playerEntity = this.mc.theWorld.getPlayerEntityByUUID(gameProfile.id());
                    boolean isUpsideDown = playerEntity != null
                                    && playerEntity.isWearing(EnumPlayerModelParts.CAPE)
                                    && (gameProfile.name().equals("Dinnerbone") || gameProfile.name().equals("Grumm"));
                    this.mc.getTextureManager().bindTexture(playerInfo.getLocationSkin());
                    int faceTextureV = 8 + (isUpsideDown ? 8 : 0);
                    int vHeight = 8 * (isUpsideDown ? -1 : 1);
                    Gui.drawScaledCustomSizeModalRect(left, top, 8.0F, faceTextureV, 8, vHeight, 8, 8, 64.0F, 64.0F);

                    if (playerEntity != null && playerEntity.isWearing(EnumPlayerModelParts.HAT))
                    {
                        int hatTextureV = 8 + (isUpsideDown ? 8 : 0);
                        int hatTextureHeight = 8 * (isUpsideDown ? -1 : 1);
                        Gui.drawScaledCustomSizeModalRect(left, top, 40.0F, hatTextureV, 8, hatTextureHeight, 8, 8, 64.0F, 64.0F);
                    }

                    left += 9;
                }

                if (playerInfo.getGameType() == WorldSettings.GameType.SPECTATOR)
                {
                    playerName = EnumChatFormatting.ITALIC + playerName;
                    this.mc.fontRendererObj.drawStringWithShadow(playerName, left, top, -1862270977);
                }
                else
                {
                    this.mc.fontRendererObj.drawStringWithShadow(playerName, left, top, -1);
                }

                if (scoreObjectiveIn != null && playerInfo.getGameType() != WorldSettings.GameType.SPECTATOR)
                {
                    int scoreLeft = left + maxNameWidth + 1;
                    int scoreRight = scoreLeft + scoreColumnWidth;

                    if (scoreRight - scoreLeft > 5)
                    {
                        this.drawScoreboardValues(scoreObjectiveIn, top, gameProfile.name(), scoreLeft, scoreRight, playerInfo);
                    }
                }

                this.drawPing(columnWidth, left - (showHeads ? 9 : 0), top, playerInfo);
            }
        }

        if (footerLines != null)
        {
            y += rowsPerColumn * 9 + 1;
            drawRect(
                width / 2 - panelWidth / 2 - 1,
                y - 1,
                width / 2 + panelWidth / 2 + 1,
                y + footerLines.size() * this.mc.fontRendererObj.FONT_HEIGHT,
                Integer.MIN_VALUE
            );

            for (String footerLine : footerLines)
            {
                int footerLineWidth = this.mc.fontRendererObj.getStringWidth(footerLine);
                this.mc.fontRendererObj.drawStringWithShadow(footerLine, width / 2 - footerLineWidth / 2, y, -1);
                y += this.mc.fontRendererObj.FONT_HEIGHT;
            }
        }
    }

    protected void drawPing(int columnWidth, int x, int y, NetworkPlayerInfo networkPlayerInfoIn)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(icons);
        int iconColumn = 0;
        int unusedValue = 0;
        byte pingIconIndex;

        if (networkPlayerInfoIn.getResponseTime() < 0)
        {
            pingIconIndex = 5;
        }
        else if (networkPlayerInfoIn.getResponseTime() < 150)
        {
            pingIconIndex = 0;
        }
        else if (networkPlayerInfoIn.getResponseTime() < 300)
        {
            pingIconIndex = 1;
        }
        else if (networkPlayerInfoIn.getResponseTime() < 600)
        {
            pingIconIndex = 2;
        }
        else if (networkPlayerInfoIn.getResponseTime() < 1000)
        {
            pingIconIndex = 3;
        }
        else
        {
            pingIconIndex = 4;
        }

        this.zLevel += 100.0F;
        this.drawTexturedModalRect(x + columnWidth - 11, y, 0 + iconColumn * 10, 176 + pingIconIndex * 8, 10, 8);
        this.zLevel -= 100.0F;
    }

    private void drawScoreboardValues(ScoreObjective objective, int yCoord, String name, int startX, int endX, NetworkPlayerInfo info)
    {
        int scorePoints = objective.getScoreboard().getValueFromObjective(name, objective).getScorePoints();

        if (objective.getRenderType() == IScoreObjectiveCriteria.EnumRenderType.HEARTS)
        {
            this.mc.getTextureManager().bindTexture(icons);

            if (this.lastTimeOpened == info.getRenderVisibilityId())
            {
                if (scorePoints < info.getLastHealth())
                {
                    info.setLastHealthTime(Minecraft.getSystemTime());
                    info.setHealthBlinkTime(this.guiIngame.getUpdateCounter() + 20);
                }
                else if (scorePoints > info.getLastHealth())
                {
                    info.setLastHealthTime(Minecraft.getSystemTime());
                    info.setHealthBlinkTime(this.guiIngame.getUpdateCounter() + 10);
                }
            }

            if (Minecraft.getSystemTime() - info.getLastHealthTime() > 1000L || this.lastTimeOpened != info.getRenderVisibilityId())
            {
                info.setLastHealth(scorePoints);
                info.setDisplayHealth(scorePoints);
                info.setLastHealthTime(Minecraft.getSystemTime());
            }

            info.setRenderVisibilityId(this.lastTimeOpened);
            info.setLastHealth(scorePoints);
            int heartCount = MathHelper.ceiling_float_int(Math.max(scorePoints, info.getDisplayHealth()) / 2.0F);
            int totalHeartSlots = Math.max(MathHelper.ceiling_float_int(scorePoints / 2), Math.max(MathHelper.ceiling_float_int(info.getDisplayHealth() / 2), 10));
            boolean isBlinking = info.getHealthBlinkTime() > this.guiIngame.getUpdateCounter()
                           && (info.getHealthBlinkTime() - this.guiIngame.getUpdateCounter()) / 3L % 2L == 1L;

            if (heartCount > 0)
            {
                float heartSpacing = Math.min((float)(endX - startX - 4) / totalHeartSlots, 9.0F);

                if (heartSpacing > 3.0F)
                {
                    for (int index = heartCount; index < totalHeartSlots; index++)
                    {
                        this.drawTexturedModalRect(startX + index * heartSpacing, yCoord, isBlinking ? 25 : 16, 0, 9, 9);
                    }

                    for (int heartIndex = 0; heartIndex < heartCount; heartIndex++)
                    {
                        this.drawTexturedModalRect(startX + heartIndex * heartSpacing, yCoord, isBlinking ? 25 : 16, 0, 9, 9);

                        if (isBlinking)
                        {
                            if (heartIndex * 2 + 1 < info.getDisplayHealth())
                            {
                                this.drawTexturedModalRect(startX + heartIndex * heartSpacing, yCoord, 70, 0, 9, 9);
                            }

                            if (heartIndex * 2 + 1 == info.getDisplayHealth())
                            {
                                this.drawTexturedModalRect(startX + heartIndex * heartSpacing, yCoord, 79, 0, 9, 9);
                            }
                        }

                        if (heartIndex * 2 + 1 < scorePoints)
                        {
                            this.drawTexturedModalRect(startX + heartIndex * heartSpacing, yCoord, heartIndex >= 10 ? 160 : 52, 0, 9, 9);
                        }

                        if (heartIndex * 2 + 1 == scorePoints)
                        {
                            this.drawTexturedModalRect(startX + heartIndex * heartSpacing, yCoord, heartIndex >= 10 ? 169 : 61, 0, 9, 9);
                        }
                    }
                }
                else
                {
                    float healthFraction = MathHelper.clamp_float(scorePoints / 20.0F, 0.0F, 1.0F);
                    int color = (int)((1.0F - healthFraction) * 255.0F) << 16 | (int)(healthFraction * 255.0F) << 8;
                    String text = "" + scorePoints / 2.0F;

                    if (endX - this.mc.fontRendererObj.getStringWidth(text + "hp") >= startX)
                    {
                        text = text + "hp";
                    }

                    this.mc
                    .fontRendererObj
                    .drawStringWithShadow(text, (endX + startX) / 2 - this.mc.fontRendererObj.getStringWidth(text) / 2, yCoord, color);
                }
            }
        }
        else
        {
            String scoreText = EnumChatFormatting.YELLOW + "" + scorePoints;
            this.mc.fontRendererObj.drawStringWithShadow(scoreText, endX - this.mc.fontRendererObj.getStringWidth(scoreText), yCoord, 16777215);
        }
    }

    public void setFooter(IChatComponent footerIn)
    {
        this.footer = footerIn;
    }

    public void setHeader(IChatComponent headerIn)
    {
        this.header = headerIn;
    }

    public void resetFooterHeader()
    {
        this.header = null;
        this.footer = null;
    }

    static class PlayerComparator implements Comparator<NetworkPlayerInfo>
    {
        private PlayerComparator()
        {
        }

        public int compare(NetworkPlayerInfo p_compare_1_, NetworkPlayerInfo p_compare_2_)
        {
            ScorePlayerTeam playerTeam = p_compare_1_.getPlayerTeam();
            ScorePlayerTeam secondTeam = p_compare_2_.getPlayerTeam();
            return ComparisonChain.start()
                   .compareTrueFirst(
                       p_compare_1_.getGameType() != WorldSettings.GameType.SPECTATOR, p_compare_2_.getGameType() != WorldSettings.GameType.SPECTATOR
                   )
                   .compare(playerTeam != null ? playerTeam.getRegisteredName() : "", secondTeam != null ? secondTeam.getRegisteredName() : "")
                   .compare(p_compare_1_.getGameProfile().name(), p_compare_2_.getGameProfile().name())
                   .result();
        }
    }
}
