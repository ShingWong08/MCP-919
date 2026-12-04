package net.minecraft.client.gui;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiMerchant extends GuiContainer
{
    private static final Logger logger = LogManager.getLogger();
    private static final ResourceLocation MERCHANT_GUI_TEXTURE = new ResourceLocation("textures/gui/container/villager.png");
    private IMerchant merchant;
    private GuiMerchant.MerchantButton nextButton;
    private GuiMerchant.MerchantButton previousButton;
    private int selectedMerchantRecipe;
    private IChatComponent chatComponent;

    public GuiMerchant(InventoryPlayer playerInventoryIn, IMerchant merchantIn, World worldIn)
    {
        super(new ContainerMerchant(playerInventoryIn, merchantIn, worldIn));
        this.merchant = merchantIn;
        this.chatComponent = merchantIn.getDisplayName();
    }

    @Override
    public void initGui()
    {
        super.initGui();
        int leftX = (this.width - this.xSize) / 2;
        int topY = (this.height - this.ySize) / 2;
        this.buttonList.add(this.nextButton = new GuiMerchant.MerchantButton(1, leftX + 120 + 27, topY + 24 - 1, true));
        this.buttonList.add(this.previousButton = new GuiMerchant.MerchantButton(2, leftX + 36 - 19, topY + 24 - 1, false));
        this.nextButton.enabled = false;
        this.previousButton.enabled = false;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        String unformattedText = this.chatComponent.getUnformattedText();
        this.fontRendererObj.drawString(unformattedText, this.xSize / 2 - this.fontRendererObj.getStringWidth(unformattedText) / 2, 6, 4210752);
        this.fontRendererObj.drawString(I18n.format("container.inventory"), 8, this.ySize - 96 + 2, 4210752);
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
        MerchantRecipeList recipes = this.merchant.getRecipes(this.mc.thePlayer);

        if (recipes != null)
        {
            this.nextButton.enabled = this.selectedMerchantRecipe < recipes.size() - 1;
            this.previousButton.enabled = this.selectedMerchantRecipe > 0;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        boolean hasRecipeChanged = false;

        if (button == this.nextButton)
        {
            this.selectedMerchantRecipe++;
            MerchantRecipeList recipes = this.merchant.getRecipes(this.mc.thePlayer);

            if (recipes != null && this.selectedMerchantRecipe >= recipes.size())
            {
                this.selectedMerchantRecipe = recipes.size() - 1;
            }

            hasRecipeChanged = true;
        }
        else if (button == this.previousButton)
        {
            this.selectedMerchantRecipe--;

            if (this.selectedMerchantRecipe < 0)
            {
                this.selectedMerchantRecipe = 0;
            }

            hasRecipeChanged = true;
        }

        if (hasRecipeChanged)
        {
            ((ContainerMerchant)this.inventorySlots).setCurrentRecipeIndex(this.selectedMerchantRecipe);
            PacketBuffer packetBuffer = new PacketBuffer(Unpooled.buffer());
            packetBuffer.writeInt(this.selectedMerchantRecipe);
            this.mc.getNetHandler().addToSendQueue(new C17PacketCustomPayload("MC|TrSel", packetBuffer));
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(MERCHANT_GUI_TEXTURE);
        int x = (this.width - this.xSize) / 2;
        int y = (this.height - this.ySize) / 2;
        this.drawTexturedModalRect(x, y, 0, 0, this.xSize, this.ySize);
        MerchantRecipeList recipes = this.merchant.getRecipes(this.mc.thePlayer);

        if (recipes != null && !recipes.isEmpty())
        {
            int selectedMerchantRecipe = this.selectedMerchantRecipe;

            if (selectedMerchantRecipe < 0 || selectedMerchantRecipe >= recipes.size())
            {
                return;
            }

            MerchantRecipe merchantRecipe = recipes.get(selectedMerchantRecipe);

            if (merchantRecipe.isRecipeDisabled())
            {
                this.mc.getTextureManager().bindTexture(MERCHANT_GUI_TEXTURE);
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                GlStateManager.disableLighting();
                this.drawTexturedModalRect(this.guiLeft + 83, this.guiTop + 21, 212, 0, 28, 21);
                this.drawTexturedModalRect(this.guiLeft + 83, this.guiTop + 51, 212, 0, 28, 21);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        super.drawScreen(mouseX, mouseY, partialTicks);
        MerchantRecipeList recipes = this.merchant.getRecipes(this.mc.thePlayer);

        if (recipes != null && !recipes.isEmpty())
        {
            int leftX = (this.width - this.xSize) / 2;
            int topY = (this.height - this.ySize) / 2;
            int selectedMerchantRecipe = this.selectedMerchantRecipe;
            MerchantRecipe merchantRecipe = recipes.get(selectedMerchantRecipe);
            ItemStack itemToBuy = merchantRecipe.getItemToBuy();
            ItemStack secondItemToBuy = merchantRecipe.getSecondItemToBuy();
            ItemStack itemToSell = merchantRecipe.getItemToSell();
            GlStateManager.pushMatrix();
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.disableLighting();
            GlStateManager.enableRescaleNormal();
            GlStateManager.enableColorMaterial();
            GlStateManager.enableLighting();
            this.itemRender.zLevel = 100.0F;
            this.itemRender.renderItemAndEffectIntoGUI(itemToBuy, leftX + 36, topY + 24);
            this.itemRender.renderItemOverlays(this.fontRendererObj, itemToBuy, leftX + 36, topY + 24);

            if (secondItemToBuy != null)
            {
                this.itemRender.renderItemAndEffectIntoGUI(secondItemToBuy, leftX + 62, topY + 24);
                this.itemRender.renderItemOverlays(this.fontRendererObj, secondItemToBuy, leftX + 62, topY + 24);
            }

            this.itemRender.renderItemAndEffectIntoGUI(itemToSell, leftX + 120, topY + 24);
            this.itemRender.renderItemOverlays(this.fontRendererObj, itemToSell, leftX + 120, topY + 24);
            this.itemRender.zLevel = 0.0F;
            GlStateManager.disableLighting();

            if (this.isPointInRegion(36, 24, 16, 16, mouseX, mouseY) && itemToBuy != null)
            {
                this.renderToolTip(itemToBuy, mouseX, mouseY);
            }
            else if (secondItemToBuy != null && this.isPointInRegion(62, 24, 16, 16, mouseX, mouseY) && secondItemToBuy != null)
            {
                this.renderToolTip(secondItemToBuy, mouseX, mouseY);
            }
            else if (itemToSell != null && this.isPointInRegion(120, 24, 16, 16, mouseX, mouseY) && itemToSell != null)
            {
                this.renderToolTip(itemToSell, mouseX, mouseY);
            }
            else if (merchantRecipe.isRecipeDisabled()
                     && (this.isPointInRegion(83, 21, 28, 21, mouseX, mouseY) || this.isPointInRegion(83, 51, 28, 21, mouseX, mouseY)))
            {
                this.drawCreativeTabHoveringText(I18n.format("merchant.deprecated"), mouseX, mouseY);
            }

            GlStateManager.popMatrix();
            GlStateManager.enableLighting();
            GlStateManager.enableDepth();
            RenderHelper.enableStandardItemLighting();
        }
    }

    public IMerchant getMerchant()
    {
        return this.merchant;
    }

    static class MerchantButton extends GuiButton
    {
        private final boolean forward;

        public MerchantButton(int buttonID, int x, int y, boolean forward)
        {
            super(buttonID, x, y, 12, 19, "");
            this.forward = forward;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY)
        {
            if (this.visible)
            {
                mc.getTextureManager().bindTexture(GuiMerchant.MERCHANT_GUI_TEXTURE);
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                boolean isHovered = mouseX >= this.xPosition
                               && mouseY >= this.yPosition
                               && mouseX < this.xPosition + this.width
                               && mouseY < this.yPosition + this.height;
                int textureY = 0;
                int textureX = 176;

                if (!this.enabled)
                {
                    textureX += this.width * 2;
                }
                else if (isHovered)
                {
                    textureX += this.width;
                }

                if (!this.forward)
                {
                    textureY += this.height;
                }

                this.drawTexturedModalRect(this.xPosition, this.yPosition, textureX, textureY, this.width, this.height);
            }
        }
    }
}
