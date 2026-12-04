package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnchantmentNameParts;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IWorldNameable;
import net.minecraft.world.World;

public class GuiEnchantment extends GuiContainer
{
    private static final ResourceLocation ENCHANTMENT_TABLE_GUI_TEXTURE = new ResourceLocation("textures/gui/container/enchanting_table.png");
    private static final ResourceLocation ENCHANTMENT_TABLE_BOOK_TEXTURE = new ResourceLocation("textures/entity/enchanting_table_book.png");
    private static final ModelBook MODEL_BOOK = new ModelBook();
    private final InventoryPlayer playerInventory;
    private Random random = new Random();
    private ContainerEnchantment container;
    public int ticks;
    public float flip;
    public float oFlip;
    public float flipT;
    public float flipA;
    public float open;
    public float oOpen;
    ItemStack last;
    private final IWorldNameable nameable;

    public GuiEnchantment(InventoryPlayer inventory, World worldIn, IWorldNameable nameable)
    {
        super(new ContainerEnchantment(inventory, worldIn));
        this.playerInventory = inventory;
        this.container = (ContainerEnchantment)this.inventorySlots;
        this.nameable = nameable;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        this.fontRendererObj.drawString(this.nameable.getDisplayName().getUnformattedText(), 12, 5, 4210752);
        this.fontRendererObj.drawString(this.playerInventory.getDisplayName().getUnformattedText(), 8, this.ySize - 96 + 2, 4210752);
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
        this.tickBook();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        int screenLeft = (this.width - this.xSize) / 2;
        int screenTop = (this.height - this.ySize) / 2;

        for (int index = 0; index < 3; index++)
        {
            int relativeMouseX = mouseX - (screenLeft + 60);
            int relativeMouseY = mouseY - (screenTop + 14 + 19 * index);

            if (relativeMouseX >= 0 && relativeMouseY >= 0 && relativeMouseX < 108 && relativeMouseY < 19 && this.container.enchantItem(this.mc.thePlayer, index))
            {
                this.mc.playerController.sendEnchantPacket(this.container.windowId, index);
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
    {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(ENCHANTMENT_TABLE_GUI_TEXTURE);
        int x = (this.width - this.xSize) / 2;
        int y = (this.height - this.ySize) / 2;
        this.drawTexturedModalRect(x, y, 0, 0, this.xSize, this.ySize);
        GlStateManager.pushMatrix();
        GlStateManager.matrixMode(5889);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        ScaledResolution scaledResolution = new ScaledResolution(this.mc);
        GlStateManager.viewport(
            (scaledResolution.getScaledWidth() - 320) / 2 * scaledResolution.getScaleFactor(),
            (scaledResolution.getScaledHeight() - 240) / 2 * scaledResolution.getScaleFactor(),
            320 * scaledResolution.getScaleFactor(),
            240 * scaledResolution.getScaleFactor()
        );
        GlStateManager.translate(-0.34F, 0.23F, 0.0F);
        GlStateManager.perspective(90.0F, 1.3333334F, 9.0F, 80.0F);
        float baseScale = 1.0F;
        GlStateManager.matrixMode(5888);
        GlStateManager.loadIdentity();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.translate(0.0F, 3.3F, -16.0F);
        GlStateManager.scale(baseScale, baseScale, baseScale);
        float bookScale = 5.0F;
        GlStateManager.scale(bookScale, bookScale, bookScale);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(ENCHANTMENT_TABLE_BOOK_TEXTURE);
        GlStateManager.rotate(20.0F, 1.0F, 0.0F, 0.0F);
        float netHeadYaw = this.oOpen + (this.open - this.oOpen) * partialTicks;
        GlStateManager.translate((1.0F - netHeadYaw) * 0.2F, (1.0F - netHeadYaw) * 0.1F, (1.0F - netHeadYaw) * 0.25F);
        GlStateManager.rotate(-(1.0F - netHeadYaw) * 90.0F - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
        float limbSwingAmount = this.oFlip + (this.flip - this.oFlip) * partialTicks + 0.25F;
        float ageInTicks = this.oFlip + (this.flip - this.oFlip) * partialTicks + 0.75F;
        limbSwingAmount = (limbSwingAmount - MathHelper.truncateDoubleToInt(limbSwingAmount)) * 1.6F - 0.3F;
        ageInTicks = (ageInTicks - MathHelper.truncateDoubleToInt(ageInTicks)) * 1.6F - 0.3F;

        if (limbSwingAmount < 0.0F)
        {
            limbSwingAmount = 0.0F;
        }

        if (ageInTicks < 0.0F)
        {
            ageInTicks = 0.0F;
        }

        if (limbSwingAmount > 1.0F)
        {
            limbSwingAmount = 1.0F;
        }

        if (ageInTicks > 1.0F)
        {
            ageInTicks = 1.0F;
        }

        GlStateManager.enableRescaleNormal();
        MODEL_BOOK.render(null, 0.0F, limbSwingAmount, ageInTicks, netHeadYaw, 0.0F, 0.0625F);
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.matrixMode(5889);
        GlStateManager.viewport(0, 0, this.mc.displayWidth, this.mc.displayHeight);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        EnchantmentNameParts.getInstance().reseedRandomGenerator(this.container.xpSeed);
        int lapisAmount = this.container.getLapisAmount();

        for (int index = 0; index < 3; index++)
        {
            int buttonX = x + 60;
            int nameTextX = buttonX + 20;
            int wrapWidth = 86;
            String str = EnchantmentNameParts.getInstance().generateNewRandomName();
            this.zLevel = 0.0F;
            this.mc.getTextureManager().bindTexture(ENCHANTMENT_TABLE_GUI_TEXTURE);
            int enchantLevel = this.container.enchantLevels[index];
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

            if (enchantLevel == 0)
            {
                this.drawTexturedModalRect(buttonX, y + 14 + 19 * index, 0, 185, 108, 19);
            }
            else
            {
                String text = "" + enchantLevel;
                FontRenderer standardGalacticFontRenderer = this.mc.standardGalacticFontRenderer;
                int textColor = 6839882;

                if ((lapisAmount < index + 1 || this.mc.thePlayer.experienceLevel < enchantLevel) && !this.mc.thePlayer.capabilities.isCreativeMode)
                {
                    this.drawTexturedModalRect(buttonX, y + 14 + 19 * index, 0, 185, 108, 19);
                    this.drawTexturedModalRect(buttonX + 1, y + 15 + 19 * index, 16 * index, 239, 16, 16);
                    standardGalacticFontRenderer.drawSplitString(str, nameTextX, y + 16 + 19 * index, wrapWidth, (textColor & 16711422) >> 1);
                    textColor = 4226832;
                }
                else
                {
                    int relativeMouseX = mouseX - (x + 60);
                    int relativeMouseY = mouseY - (y + 14 + 19 * index);

                    if (relativeMouseX >= 0 && relativeMouseY >= 0 && relativeMouseX < 108 && relativeMouseY < 19)
                    {
                        this.drawTexturedModalRect(buttonX, y + 14 + 19 * index, 0, 204, 108, 19);
                        textColor = 16777088;
                    }
                    else
                    {
                        this.drawTexturedModalRect(buttonX, y + 14 + 19 * index, 0, 166, 108, 19);
                    }

                    this.drawTexturedModalRect(buttonX + 1, y + 15 + 19 * index, 16 * index, 223, 16, 16);
                    standardGalacticFontRenderer.drawSplitString(str, nameTextX, y + 16 + 19 * index, wrapWidth, textColor);
                    textColor = 8453920;
                }

                standardGalacticFontRenderer = this.mc.fontRendererObj;
                standardGalacticFontRenderer.drawStringWithShadow(text, nameTextX + 86 - standardGalacticFontRenderer.getStringWidth(text), y + 16 + 19 * index + 7, textColor);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        super.drawScreen(mouseX, mouseY, partialTicks);
        boolean isCreativeMode = this.mc.thePlayer.capabilities.isCreativeMode;
        int lapisAmount = this.container.getLapisAmount();

        for (int index = 0; index < 3; index++)
        {
            int enchantLevel = this.container.enchantLevels[index];
            int enchantClue = this.container.enchantmentIds[index];
            int parameters = index + 1;

            if (this.isPointInRegion(60, 14 + 19 * index, 108, 17, mouseX, mouseY) && enchantLevel > 0 && enchantClue >= 0)
            {
                List<String> list = Lists.newArrayList();

                if (enchantClue >= 0 && Enchantment.getEnchantmentById(enchantClue & 0xFF) != null)
                {
                    String translatedName = Enchantment.getEnchantmentById(enchantClue & 0xFF).getTranslatedName((enchantClue & 0xFF00) >> 8);
                    list.add(EnumChatFormatting.WHITE.toString() + EnumChatFormatting.ITALIC.toString() + I18n.format("container.enchant.clue", translatedName));
                }

                if (!isCreativeMode)
                {
                    if (enchantClue >= 0)
                    {
                        list.add("");
                    }

                    if (this.mc.thePlayer.experienceLevel < enchantLevel)
                    {
                        list.add(EnumChatFormatting.RED.toString() + "Level Requirement: " + this.container.enchantLevels[index]);
                    }
                    else
                    {
                        String string = "";

                        if (parameters == 1)
                        {
                            string = I18n.format("container.enchant.lapis.one");
                        }
                        else
                        {
                            string = I18n.format("container.enchant.lapis.many", parameters);
                        }

                        if (lapisAmount >= parameters)
                        {
                            list.add(EnumChatFormatting.GRAY.toString() + "" + string);
                        }
                        else
                        {
                            list.add(EnumChatFormatting.RED.toString() + "" + string);
                        }

                        if (parameters == 1)
                        {
                            string = I18n.format("container.enchant.level.one");
                        }
                        else
                        {
                            string = I18n.format("container.enchant.level.many", parameters);
                        }

                        list.add(EnumChatFormatting.GRAY.toString() + "" + string);
                    }
                }

                this.drawHoveringText(list, mouseX, mouseY);
                break;
            }
        }
    }

    public void tickBook()
    {
        ItemStack stack = this.inventorySlots.getSlot(0).getStack();

        if (!ItemStack.areItemStacksEqual(stack, this.last))
        {
            this.last = stack;

            do
            {
                this.flipT = this.flipT + (this.random.nextInt(4) - this.random.nextInt(4));
            }
            while (this.flip <= this.flipT + 1.0F && this.flip >= this.flipT - 1.0F);
        }

        this.ticks++;
        this.oFlip = this.flip;
        this.oOpen = this.open;
        boolean hasEnchantOptions = false;

        for (int index = 0; index < 3; index++)
        {
            if (this.container.enchantLevels[index] != 0)
            {
                hasEnchantOptions = true;
            }
        }

        if (hasEnchantOptions)
        {
            this.open += 0.2F;
        }
        else
        {
            this.open -= 0.2F;
        }

        this.open = MathHelper.clamp_float(this.open, 0.0F, 1.0F);
        float flipDelta = (this.flipT - this.flip) * 0.4F;
        float maxFlipSpeed = 0.2F;
        flipDelta = MathHelper.clamp_float(flipDelta, -maxFlipSpeed, maxFlipSpeed);
        this.flipA = this.flipA + (flipDelta - this.flipA) * 0.9F;
        this.flip = this.flip + this.flipA;
    }
}
