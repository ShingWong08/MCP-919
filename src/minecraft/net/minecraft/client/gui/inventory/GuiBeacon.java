package net.minecraft.client.gui.inventory;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerBeacon;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.potion.Potion;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiBeacon extends GuiContainer
{
    private static final Logger logger = LogManager.getLogger();
    private static final ResourceLocation beaconGuiTextures = new ResourceLocation("textures/gui/container/beacon.png");
    private IInventory tileBeacon;
    private GuiBeacon.ConfirmButton beaconConfirmButton;
    private boolean buttonsNotDrawn;

    public GuiBeacon(InventoryPlayer playerInventory, IInventory tileBeaconIn)
    {
        super(new ContainerBeacon(playerInventory, tileBeaconIn));
        this.tileBeacon = tileBeaconIn;
        this.xSize = 230;
        this.ySize = 219;
    }

    @Override
    public void initGui()
    {
        super.initGui();
        this.buttonList.add(this.beaconConfirmButton = new GuiBeacon.ConfirmButton(-1, this.guiLeft + 164, this.guiTop + 107));
        this.buttonList.add(new GuiBeacon.CancelButton(-2, this.guiLeft + 190, this.guiTop + 107));
        this.buttonsNotDrawn = true;
        this.beaconConfirmButton.enabled = false;
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
        int field = this.tileBeacon.getField(0);
        int primaryEffectId = this.tileBeacon.getField(1);
        int secondaryEffectId = this.tileBeacon.getField(2);

        if (this.buttonsNotDrawn && field >= 0)
        {
            this.buttonsNotDrawn = false;

            for (int index = 0; index <= 2; index++)
            {
                int length = TileEntityBeacon.effectsList[index].length;
                int rowWidth = length * 22 + (length - 1) * 2;

                for (int buttonIndex = 0; buttonIndex < length; buttonIndex++)
                {
                    int id = TileEntityBeacon.effectsList[index][buttonIndex].id;
                    GuiBeacon.PowerButton guibeacon$powerbutton = new GuiBeacon.PowerButton(
                        index << 8 | id, this.guiLeft + 76 + buttonIndex * 24 - rowWidth / 2, this.guiTop + 22 + index * 25, id, index
                    );
                    this.buttonList.add(guibeacon$powerbutton);

                    if (index >= field)
                    {
                        guibeacon$powerbutton.enabled = false;
                    }
                    else if (id == primaryEffectId)
                    {
                        guibeacon$powerbutton.setSelected(true);
                    }
                }
            }

            int secondaryTier = 3;
            int secondaryButtonCount = TileEntityBeacon.effectsList[secondaryTier].length + 1;
            int secondaryRowWidth = secondaryButtonCount * 22 + (secondaryButtonCount - 1) * 2;

            for (int secondaryButtonIndex = 0; secondaryButtonIndex < secondaryButtonCount - 1; secondaryButtonIndex++)
            {
                int secondaryOptionId = TileEntityBeacon.effectsList[secondaryTier][secondaryButtonIndex].id;
                GuiBeacon.PowerButton guibeacon$powerbutton2 = new GuiBeacon.PowerButton(
                    secondaryTier << 8 | secondaryOptionId, this.guiLeft + 167 + secondaryButtonIndex * 24 - secondaryRowWidth / 2, this.guiTop + 47, secondaryOptionId, secondaryTier
                );
                this.buttonList.add(guibeacon$powerbutton2);

                if (secondaryTier >= field)
                {
                    guibeacon$powerbutton2.enabled = false;
                }
                else if (secondaryOptionId == secondaryEffectId)
                {
                    guibeacon$powerbutton2.setSelected(true);
                }
            }

            if (primaryEffectId > 0)
            {
                GuiBeacon.PowerButton guibeacon$powerbutton1 = new GuiBeacon.PowerButton(
                    secondaryTier << 8 | primaryEffectId, this.guiLeft + 167 + (secondaryButtonCount - 1) * 24 - secondaryRowWidth / 2, this.guiTop + 47, primaryEffectId, secondaryTier
                );
                this.buttonList.add(guibeacon$powerbutton1);

                if (secondaryTier >= field)
                {
                    guibeacon$powerbutton1.enabled = false;
                }
                else if (primaryEffectId == secondaryEffectId)
                {
                    guibeacon$powerbutton1.setSelected(true);
                }
            }
        }

        this.beaconConfirmButton.enabled = this.tileBeacon.getStackInSlot(0) != null && primaryEffectId > 0;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.id == -2)
        {
            this.mc.displayGuiScreen(null);
        }
        else if (button.id == -1)
        {
            String channelIn = "MC|Beacon";
            PacketBuffer packetBuffer = new PacketBuffer(Unpooled.buffer());
            packetBuffer.writeInt(this.tileBeacon.getField(1));
            packetBuffer.writeInt(this.tileBeacon.getField(2));
            this.mc.getNetHandler().addToSendQueue(new C17PacketCustomPayload(channelIn, packetBuffer));
            this.mc.displayGuiScreen(null);
        }
        else if (button instanceof GuiBeacon.PowerButton)
        {
            if (((GuiBeacon.PowerButton)button).isSelected())
            {
                return;
            }

            int id = button.id;
            int value = id & 0xFF;
            int tier = id >> 8;

            if (tier < 3)
            {
                this.tileBeacon.setField(1, value);
            }
            else
            {
                this.tileBeacon.setField(2, value);
            }

            this.buttonList.clear();
            this.initGui();
            this.updateScreen();
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        RenderHelper.disableStandardItemLighting();
        this.drawCenteredString(this.fontRendererObj, I18n.format("tile.beacon.primary"), 62, 10, 14737632);
        this.drawCenteredString(this.fontRendererObj, I18n.format("tile.beacon.secondary"), 169, 10, 14737632);

        for (GuiButton guiButton : this.buttonList)
        {
            if (guiButton.isMouseOver())
            {
                guiButton.drawButtonForegroundLayer(mouseX - this.guiLeft, mouseY - this.guiTop);
                break;
            }
        }

        RenderHelper.enableGUIStandardItemLighting();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(beaconGuiTextures);
        int x = (this.width - this.xSize) / 2;
        int y = (this.height - this.ySize) / 2;
        this.drawTexturedModalRect(x, y, 0, 0, this.xSize, this.ySize);
        this.itemRender.zLevel = 100.0F;
        this.itemRender.renderItemAndEffectIntoGUI(new ItemStack(Items.emerald), x + 42, y + 109);
        this.itemRender.renderItemAndEffectIntoGUI(new ItemStack(Items.diamond), x + 42 + 22, y + 109);
        this.itemRender.renderItemAndEffectIntoGUI(new ItemStack(Items.gold_ingot), x + 42 + 44, y + 109);
        this.itemRender.renderItemAndEffectIntoGUI(new ItemStack(Items.iron_ingot), x + 42 + 66, y + 109);
        this.itemRender.zLevel = 0.0F;
    }

    static class Button extends GuiButton
    {
        private final ResourceLocation iconTexture;
        private final int iconX;
        private final int iconY;
        private boolean selected;

        protected Button(int buttonId, int x, int y, ResourceLocation iconTextureIn, int iconXIn, int iconYIn)
        {
            super(buttonId, x, y, 22, 22, "");
            this.iconTexture = iconTextureIn;
            this.iconX = iconXIn;
            this.iconY = iconYIn;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY)
        {
            if (this.visible)
            {
                mc.getTextureManager().bindTexture(GuiBeacon.beaconGuiTextures);
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                this.hovered = mouseX >= this.xPosition
                                      && mouseY >= this.yPosition
                                      && mouseX < this.xPosition + this.width
                                      && mouseY < this.yPosition + this.height;
                int textureY = 219;
                int textureX = 0;

                if (!this.enabled)
                {
                    textureX += this.width * 2;
                }
                else if (this.selected)
                {
                    textureX += this.width * 1;
                }
                else if (this.hovered)
                {
                    textureX += this.width * 3;
                }

                this.drawTexturedModalRect(this.xPosition, this.yPosition, textureX, textureY, this.width, this.height);

                if (!GuiBeacon.beaconGuiTextures.equals(this.iconTexture))
                {
                    mc.getTextureManager().bindTexture(this.iconTexture);
                }

                this.drawTexturedModalRect(this.xPosition + 2, this.yPosition + 2, this.iconX, this.iconY, 18, 18);
            }
        }

        public boolean isSelected()
        {
            return this.selected;
        }

        public void setSelected(boolean selectedIn)
        {
            this.selected = selectedIn;
        }
    }

    class CancelButton extends GuiBeacon.Button
    {
        public CancelButton(int buttonId, int x, int y)
        {
            super(buttonId, x, y, GuiBeacon.beaconGuiTextures, 112, 220);
        }

        @Override
        public void drawButtonForegroundLayer(int mouseX, int mouseY)
        {
            GuiBeacon.this.drawCreativeTabHoveringText(I18n.format("gui.cancel"), mouseX, mouseY);
        }
    }

    class ConfirmButton extends GuiBeacon.Button
    {
        public ConfirmButton(int buttonId, int x, int y)
        {
            super(buttonId, x, y, GuiBeacon.beaconGuiTextures, 90, 220);
        }

        @Override
        public void drawButtonForegroundLayer(int mouseX, int mouseY)
        {
            GuiBeacon.this.drawCreativeTabHoveringText(I18n.format("gui.done"), mouseX, mouseY);
        }
    }

    class PowerButton extends GuiBeacon.Button
    {
        private final int effectId;
        private final int tier;

        public PowerButton(int buttonId, int x, int y, int effectId, int tier)
        {
            super(
                buttonId,
                x,
                y,
                GuiContainer.inventoryBackground,
                0 + Potion.potionTypes[effectId].getStatusIconIndex() % 8 * 18,
                198 + Potion.potionTypes[effectId].getStatusIconIndex() / 8 * 18
            );
            this.effectId = effectId;
            this.tier = tier;
        }

        @Override
        public void drawButtonForegroundLayer(int mouseX, int mouseY)
        {
            String tabName = I18n.format(Potion.potionTypes[this.effectId].getName());

            if (this.tier >= 3 && this.effectId != Potion.regeneration.id)
            {
                tabName = tabName + " II";
            }

            GuiBeacon.this.drawCreativeTabHoveringText(tabName, mouseX, mouseY);
        }
    }
}
