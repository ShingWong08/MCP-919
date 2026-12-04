package net.minecraft.client.resources;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;

public abstract class ResourcePackListEntry implements GuiListExtended.IGuiListEntry
{
    private static final ResourceLocation RESOURCE_PACKS_TEXTURE = new ResourceLocation("textures/gui/resource_packs.png");
    private static final IChatComponent INCOMPATIBLE = new ChatComponentTranslation("resourcePack.incompatible");
    private static final IChatComponent INCOMPATIBLE_OLD = new ChatComponentTranslation("resourcePack.incompatible.old");
    private static final IChatComponent INCOMPATIBLE_NEW = new ChatComponentTranslation("resourcePack.incompatible.new");
    protected final Minecraft mc;
    protected final GuiScreenResourcePacks resourcePacksGUI;

    public ResourcePackListEntry(GuiScreenResourcePacks resourcePacksGUIIn)
    {
        this.resourcePacksGUI = resourcePacksGUIIn;
        this.mc = Minecraft.getMinecraft();
    }

    @Override
    public void drawEntry(
        int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected
    )
    {
        int resourcePackFormat = this.getResourcePackFormat();

        if (resourcePackFormat != 1)
        {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            Gui.drawRect(x - 1, y - 1, x + listWidth - 9, y + slotHeight + 1, -8978432);
        }

        this.bindResourcePackIcon();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, 32, 32, 32.0F, 32.0F);
        String resourcePackName = this.getResourcePackName();
        String resourcePackDescription = this.getResourcePackDescription();

        if ((this.mc.gameSettings.touchscreen || isSelected) && this.showHoverOverlay())
        {
            this.mc.getTextureManager().bindTexture(RESOURCE_PACKS_TEXTURE);
            Gui.drawRect(x, y, x + 32, y + 32, -1601138544);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            int relativeMouseX = mouseX - x;
            int relativeMouseY = mouseY - y;

            if (resourcePackFormat < 1)
            {
                resourcePackName = INCOMPATIBLE.getFormattedText();
                resourcePackDescription = INCOMPATIBLE_OLD.getFormattedText();
            }
            else if (resourcePackFormat > 1)
            {
                resourcePackName = INCOMPATIBLE.getFormattedText();
                resourcePackDescription = INCOMPATIBLE_NEW.getFormattedText();
            }

            if (this.canMoveRight())
            {
                if (relativeMouseX < 32)
                {
                    Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                }
                else
                {
                    Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                }
            }
            else
            {
                if (this.canMoveLeft())
                {
                    if (relativeMouseX < 16)
                    {
                        Gui.drawModalRectWithCustomSizedTexture(x, y, 32.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                    }
                    else
                    {
                        Gui.drawModalRectWithCustomSizedTexture(x, y, 32.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                    }
                }

                if (this.canMoveUp())
                {
                    if (relativeMouseX < 32 && relativeMouseX > 16 && relativeMouseY < 16)
                    {
                        Gui.drawModalRectWithCustomSizedTexture(x, y, 96.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                    }
                    else
                    {
                        Gui.drawModalRectWithCustomSizedTexture(x, y, 96.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                    }
                }

                if (this.canMoveDown())
                {
                    if (relativeMouseX < 32 && relativeMouseX > 16 && relativeMouseY > 16)
                    {
                        Gui.drawModalRectWithCustomSizedTexture(x, y, 64.0F, 32.0F, 32, 32, 256.0F, 256.0F);
                    }
                    else
                    {
                        Gui.drawModalRectWithCustomSizedTexture(x, y, 64.0F, 0.0F, 32, 32, 256.0F, 256.0F);
                    }
                }
            }
        }

        int stringWidth = this.mc.fontRendererObj.getStringWidth(resourcePackName);

        if (stringWidth > 157)
        {
            resourcePackName = this.mc.fontRendererObj.trimStringToWidth(resourcePackName, 157 - this.mc.fontRendererObj.getStringWidth("...")) + "...";
        }

        this.mc.fontRendererObj.drawStringWithShadow(resourcePackName, x + 32 + 2, y + 1, 16777215);
        List<String> list = this.mc.fontRendererObj.listFormattedStringToWidth(resourcePackDescription, 157);

        for (int index = 0; index < 2 && index < list.size(); index++)
        {
            this.mc.fontRendererObj.drawStringWithShadow(list.get(index), x + 32 + 2, y + 12 + 10 * index, 8421504);
        }
    }

    protected abstract int getResourcePackFormat();

    protected abstract String getResourcePackDescription();

    protected abstract String getResourcePackName();

    protected abstract void bindResourcePackIcon();

    protected boolean showHoverOverlay()
    {
        return true;
    }

    protected boolean canMoveRight()
    {
        return !this.resourcePacksGUI.hasResourcePackEntry(this);
    }

    protected boolean canMoveLeft()
    {
        return this.resourcePacksGUI.hasResourcePackEntry(this);
    }

    protected boolean canMoveUp()
    {
        List<ResourcePackListEntry> listContaining = this.resourcePacksGUI.getListContaining(this);
        int entryIndex = listContaining.indexOf(this);
        return entryIndex > 0 && listContaining.get(entryIndex - 1).showHoverOverlay();
    }

    protected boolean canMoveDown()
    {
        List<ResourcePackListEntry> listContaining = this.resourcePacksGUI.getListContaining(this);
        int entryIndex = listContaining.indexOf(this);
        return entryIndex >= 0 && entryIndex < listContaining.size() - 1 && listContaining.get(entryIndex + 1).showHoverOverlay();
    }

    @Override
    public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY)
    {
        if (this.showHoverOverlay() && relativeX <= 32)
        {
            if (this.canMoveRight())
            {
                this.resourcePacksGUI.markChanged();
                int resourcePackFormat = this.getResourcePackFormat();

                if (resourcePackFormat != 1)
                {
                    String messageLine1In = I18n.format("resourcePack.incompatible.confirm.title");
                    String messageLine2In = I18n.format("resourcePack.incompatible.confirm." + (resourcePackFormat > 1 ? "new" : "old"));
                    this.mc.displayGuiScreen(new GuiYesNo(new GuiYesNoCallback()
                    {
                        @Override
                        public void confirmClicked(boolean result, int id)
                        {
                            List<ResourcePackListEntry> listContaining = ResourcePackListEntry.this.resourcePacksGUI.getListContaining(ResourcePackListEntry.this);
                            ResourcePackListEntry.this.mc.displayGuiScreen(ResourcePackListEntry.this.resourcePacksGUI);

                            if (result)
                            {
                                listContaining.remove(ResourcePackListEntry.this);
                                ResourcePackListEntry.this.resourcePacksGUI.getSelectedResourcePacks().add(0, ResourcePackListEntry.this);
                            }
                        }
                    }, messageLine1In, messageLine2In, 0));
                }
                else
                {
                    this.resourcePacksGUI.getListContaining(this).remove(this);
                    this.resourcePacksGUI.getSelectedResourcePacks().add(0, this);
                }

                return true;
            }

            if (relativeX < 16 && this.canMoveLeft())
            {
                this.resourcePacksGUI.getListContaining(this).remove(this);
                this.resourcePacksGUI.getAvailableResourcePacks().add(0, this);
                this.resourcePacksGUI.markChanged();
                return true;
            }

            if (relativeX > 16 && relativeY < 16 && this.canMoveUp())
            {
                List<ResourcePackListEntry> moveUpList = this.resourcePacksGUI.getListContaining(this);
                int indexBeforeMoveUp = moveUpList.indexOf(this);
                moveUpList.remove(this);
                moveUpList.add(indexBeforeMoveUp - 1, this);
                this.resourcePacksGUI.markChanged();
                return true;
            }

            if (relativeX > 16 && relativeY > 16 && this.canMoveDown())
            {
                List<ResourcePackListEntry> moveDownList = this.resourcePacksGUI.getListContaining(this);
                int indexBeforeMoveDown = moveDownList.indexOf(this);
                moveDownList.remove(this);
                moveDownList.add(indexBeforeMoveDown + 1, this);
                this.resourcePacksGUI.markChanged();
                return true;
            }
        }

        return false;
    }

    @Override
    public void setSelected(int slotIndex, int slotLeft, int slotTop)
    {
    }

    @Override
    public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY)
    {
    }
}
