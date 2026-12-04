package net.minecraft.client.gui.inventory;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerBrewingStand;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.ResourceLocation;

public class GuiBrewingStand extends GuiContainer
{
    private static final ResourceLocation brewingStandGuiTextures = new ResourceLocation("textures/gui/container/brewing_stand.png");
    private final InventoryPlayer playerInventory;
    private IInventory tileBrewingStand;

    public GuiBrewingStand(InventoryPlayer playerInv, IInventory inventoryIn)
    {
        super(new ContainerBrewingStand(playerInv, inventoryIn));
        this.playerInventory = playerInv;
        this.tileBrewingStand = inventoryIn;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        String unformattedText = this.tileBrewingStand.getDisplayName().getUnformattedText();
        this.fontRendererObj.drawString(unformattedText, this.xSize / 2 - this.fontRendererObj.getStringWidth(unformattedText) / 2, 6, 4210752);
        this.fontRendererObj.drawString(this.playerInventory.getDisplayName().getUnformattedText(), 8, this.ySize - 96 + 2, 4210752);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(brewingStandGuiTextures);
        int x = (this.width - this.xSize) / 2;
        int y = (this.height - this.ySize) / 2;
        this.drawTexturedModalRect(x, y, 0, 0, this.xSize, this.ySize);
        int field = this.tileBrewingStand.getField(0);

        if (field > 0)
        {
            int height = (int)(28.0F * (1.0F - field / 400.0F));

            if (height > 0)
            {
                this.drawTexturedModalRect(x + 97, y + 16, 176, 0, 9, height);
            }

            int bubbleFrame = field / 2 % 7;

            switch (bubbleFrame)
            {
                case 0:
                    height = 29;
                    break;

                case 1:
                    height = 24;
                    break;

                case 2:
                    height = 20;
                    break;

                case 3:
                    height = 16;
                    break;

                case 4:
                    height = 11;
                    break;

                case 5:
                    height = 6;
                    break;

                case 6:
                    height = 0;
            }

            if (height > 0)
            {
                this.drawTexturedModalRect(x + 65, y + 14 + 29 - height, 185, 29 - height, 12, height);
            }
        }
    }
}
