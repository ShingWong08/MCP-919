package net.minecraft.client.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.ResourcePackListEntry;

public class GuiResourcePackAvailable extends GuiResourcePackList
{
    public GuiResourcePackAvailable(Minecraft mcIn, int widthIn, int heightIn, List<ResourcePackListEntry> list)
    {
        super(mcIn, widthIn, heightIn, list);
    }

    @Override
    protected String getListHeader()
    {
        return I18n.format("resourcePack.available.title");
    }
}
