package net.minecraft.client.gui.spectator.categories;

import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Lists;
import com.google.common.collect.Ordering;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiSpectator;
import net.minecraft.client.gui.spectator.ISpectatorMenuObject;
import net.minecraft.client.gui.spectator.ISpectatorMenuView;
import net.minecraft.client.gui.spectator.PlayerMenuObject;
import net.minecraft.client.gui.spectator.SpectatorMenu;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldSettings;

public class TeleportToPlayer implements ISpectatorMenuView, ISpectatorMenuObject
{
    private static final Ordering<NetworkPlayerInfo> PROFILE_ORDER = Ordering.from(new Comparator<NetworkPlayerInfo>()
    {
        public int compare(NetworkPlayerInfo p_compare_1_, NetworkPlayerInfo p_compare_2_)
        {
            return ComparisonChain.start().compare(p_compare_1_.getGameProfile().id(), p_compare_2_.getGameProfile().id()).result();
        }
    });
    private final List<ISpectatorMenuObject> items = Lists.newArrayList();

    public TeleportToPlayer()
    {
        this(PROFILE_ORDER.sortedCopy(Minecraft.getMinecraft().getNetHandler().getPlayerInfoMap()));
    }

    public TeleportToPlayer(Collection<NetworkPlayerInfo> profiles)
    {
        for (NetworkPlayerInfo networkPlayerInfo : PROFILE_ORDER.sortedCopy(profiles))
        {
            if (networkPlayerInfo.getGameType() != WorldSettings.GameType.SPECTATOR)
            {
                this.items.add(new PlayerMenuObject(networkPlayerInfo.getGameProfile()));
            }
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
        return new ChatComponentText("Select a player to teleport to");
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
        return new ChatComponentText("Teleport to player");
    }

    @Override

    /**
     * Draws this spectator menu entry's icon with the given brightness and alpha.
     */
    public void renderIcon(float brightness, int alpha)
    {
        Minecraft.getMinecraft().getTextureManager().bindTexture(GuiSpectator.SPECTATOR_WIDGETS);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, 0.0F, 0.0F, 16, 16, 256.0F, 256.0F);
    }

    @Override

    /**
     * Returns whether this spectator menu entry can currently be used.
     */
    public boolean isEnabled()
    {
        return !this.items.isEmpty();
    }
}
