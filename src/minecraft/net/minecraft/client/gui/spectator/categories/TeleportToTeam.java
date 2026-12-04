package net.minecraft.client.gui.spectator.categories;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiSpectator;
import net.minecraft.client.gui.spectator.ISpectatorMenuObject;
import net.minecraft.client.gui.spectator.ISpectatorMenuView;
import net.minecraft.client.gui.spectator.SpectatorMenu;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class TeleportToTeam implements ISpectatorMenuView, ISpectatorMenuObject
{
    private final List<ISpectatorMenuObject> items = Lists.newArrayList();

    public TeleportToTeam()
    {
        Minecraft minecraft = Minecraft.getMinecraft();

        for (ScorePlayerTeam scorePlayerTeam : minecraft.theWorld.getScoreboard().getTeams())
        {
            this.items.add(new TeleportToTeam.TeamSelectionObject(scorePlayerTeam));
        }
    }

    @Override
    public List<ISpectatorMenuObject> getItems()
    {
        return this.items;
    }

    @Override
    public IChatComponent getPrompt()
    {
        return new ChatComponentText("Select a team to teleport to");
    }

    @Override

    /**
     * Performs this spectator menu entry's action when it is chosen in the given menu.
     */
    public void selectItem(SpectatorMenu menu)
    {
        menu.selectCategory(this);
    }

    @Override
    public IChatComponent getSpectatorName()
    {
        return new ChatComponentText("Teleport to team member");
    }

    @Override

    /**
     * Draws this spectator menu entry's icon with the given brightness and alpha.
     */
    public void renderIcon(float brightness, int alpha)
    {
        Minecraft.getMinecraft().getTextureManager().bindTexture(GuiSpectator.SPECTATOR_WIDGETS);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, 16.0F, 0.0F, 16, 16, 256.0F, 256.0F);
    }

    @Override

    /**
     * Returns whether this spectator menu entry can currently be used.
     */
    public boolean isEnabled()
    {
        for (ISpectatorMenuObject spectatorMenuObject : this.items)
        {
            if (spectatorMenuObject.isEnabled())
            {
                return true;
            }
        }

        return false;
    }

    class TeamSelectionObject implements ISpectatorMenuObject
    {
        private final ScorePlayerTeam team;
        private final ResourceLocation location;
        private final List<NetworkPlayerInfo> players;

        public TeamSelectionObject(ScorePlayerTeam teamIn)
        {
            this.team = teamIn;
            this.players = Lists.newArrayList();

            for (String name : teamIn.getMembershipCollection())
            {
                NetworkPlayerInfo playerInfo = Minecraft.getMinecraft().getNetHandler().getPlayerInfo(name);

                if (playerInfo != null)
                {
                    this.players.add(playerInfo);
                }
            }

            if (!this.players.isEmpty())
            {
                String randomMemberName = this.players.get(new Random().nextInt(this.players.size())).getGameProfile().name();
                this.location = AbstractClientPlayer.getLocationSkin(randomMemberName);
                AbstractClientPlayer.getDownloadImageSkin(this.location, randomMemberName);
            }
            else
            {
                this.location = DefaultPlayerSkin.getDefaultSkinLegacy();
            }
        }

        @Override
        public void selectItem(SpectatorMenu menu)
        {
            menu.selectCategory(new TeleportToPlayer(this.players));
        }

        @Override
        public IChatComponent getSpectatorName()
        {
            return new ChatComponentText(this.team.getTeamName());
        }

        @Override
        public void renderIcon(float brightness, int alpha)
        {
            int teamColor = -1;
            String format = FontRenderer.getFormatFromString(this.team.getColorPrefix());

            if (format.length() >= 2)
            {
                teamColor = Minecraft.getMinecraft().fontRendererObj.getColorCode(format.charAt(1));
            }

            if (teamColor >= 0)
            {
                float red = (teamColor >> 16 & 0xFF) / 255.0F;
                float green = (teamColor >> 8 & 0xFF) / 255.0F;
                float blue = (teamColor & 0xFF) / 255.0F;
                Gui.drawRect(1, 1, 15, 15, MathHelper.packFloatRGB(red * brightness, green * brightness, blue * brightness) | alpha << 24);
            }

            Minecraft.getMinecraft().getTextureManager().bindTexture(this.location);
            GlStateManager.color(brightness, brightness, brightness, alpha / 255.0F);
            Gui.drawScaledCustomSizeModalRect(2, 2, 8.0F, 8.0F, 8, 8, 12, 12, 64.0F, 64.0F);
            Gui.drawScaledCustomSizeModalRect(2, 2, 40.0F, 8.0F, 8, 8, 12, 12, 64.0F, 64.0F);
        }

        @Override
        public boolean isEnabled()
        {
            return !this.players.isEmpty();
        }
    }
}
