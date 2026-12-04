package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.spectator.ISpectatorMenuObject;
import net.minecraft.client.gui.spectator.ISpectatorMenuRecipient;
import net.minecraft.client.gui.spectator.SpectatorMenu;
import net.minecraft.client.gui.spectator.categories.SpectatorDetails;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

public class GuiSpectator extends Gui implements ISpectatorMenuRecipient
{
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    public static final ResourceLocation SPECTATOR_WIDGETS = new ResourceLocation("textures/gui/spectator_widgets.png");
    private final Minecraft mc;
    private long lastSelectionTime;
    private SpectatorMenu menu;

    public GuiSpectator(Minecraft mcIn)
    {
        this.mc = mcIn;
    }

    public void onHotbarSelected(int slotIn)
    {
        this.lastSelectionTime = Minecraft.getSystemTime();

        if (this.menu != null)
        {
            this.menu.selectSlot(slotIn);
        }
        else
        {
            this.menu = new SpectatorMenu(this);
        }
    }

    private float getHotbarAlpha()
    {
        long fadeTimeLeft = this.lastSelectionTime - Minecraft.getSystemTime() + 5000L;
        return MathHelper.clamp_float((float)fadeTimeLeft / 2000.0F, 0.0F, 1.0F);
    }

    public void renderTooltip(ScaledResolution scaledResolution, float partialTicks)
    {
        if (this.menu != null)
        {
            float hotbarAlpha = this.getHotbarAlpha();

            if (hotbarAlpha <= 0.0F)
            {
                this.menu.exit();
            }
            else
            {
                int screenCenterX = scaledResolution.getScaledWidth() / 2;
                float zLevel = this.zLevel;
                this.zLevel = -90.0F;
                float hotbarY = scaledResolution.getScaledHeight() - 22.0F * hotbarAlpha;
                SpectatorDetails currentPage = this.menu.getCurrentPage();
                this.renderPage(scaledResolution, hotbarAlpha, screenCenterX, hotbarY, currentPage);
                this.zLevel = zLevel;
            }
        }
    }

    protected void renderPage(ScaledResolution scaledResolution, float colorAlpha, int screenCenterX, float yCoord, SpectatorDetails spectatorDetails)
    {
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, colorAlpha);
        this.mc.getTextureManager().bindTexture(WIDGETS);
        this.drawTexturedModalRect(screenCenterX - 91, yCoord, 0, 0, 182, 22);

        if (spectatorDetails.getSelectedSlot() >= 0)
        {
            this.drawTexturedModalRect(screenCenterX - 91 - 1 + spectatorDetails.getSelectedSlot() * 20, yCoord - 1.0F, 0, 22, 24, 23);
        }

        RenderHelper.enableGUIStandardItemLighting();

        for (int index = 0; index < 9; index++)
        {
            this.renderSlot(index, scaledResolution.getScaledWidth() / 2 - 90 + index * 20 + 2, yCoord + 3.0F, colorAlpha, spectatorDetails.getObject(index));
        }

        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
    }

    private void renderSlot(int slotIndex, int x, float y, float colorAlpha, ISpectatorMenuObject spectatorMenuObject)
    {
        this.mc.getTextureManager().bindTexture(SPECTATOR_WIDGETS);

        if (spectatorMenuObject != SpectatorMenu.EMPTY_SLOT)
        {
            int alpha = (int)(colorAlpha * 255.0F);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0.0F);
            float colorRed = spectatorMenuObject.isEnabled() ? 1.0F : 0.25F;
            GlStateManager.color(colorRed, colorRed, colorRed, colorAlpha);
            spectatorMenuObject.renderIcon(colorRed, alpha);
            GlStateManager.popMatrix();
            String text = String.valueOf(GameSettings.getKeyDisplayString(this.mc.gameSettings.keyBindsHotbar[slotIndex].getKeyCode()));

            if (alpha > 3 && spectatorMenuObject.isEnabled())
            {
                this.mc
                .fontRendererObj
                .drawStringWithShadow(text, x + 19 - 2 - this.mc.fontRendererObj.getStringWidth(text), y + 6.0F + 3.0F, 16777215 + (alpha << 24));
            }
        }
    }

    public void renderSelectedItem(ScaledResolution scaledResolution)
    {
        int textAlpha = (int)(this.getHotbarAlpha() * 255.0F);

        if (textAlpha > 3 && this.menu != null)
        {
            ISpectatorMenuObject selectedItem = this.menu.getSelectedItem();
            String text = selectedItem != SpectatorMenu.EMPTY_SLOT
                       ? selectedItem.getSpectatorName().getFormattedText()
                       : this.menu.getSelectedCategory().getPrompt().getFormattedText();

            if (text != null)
            {
                int x = (scaledResolution.getScaledWidth() - this.mc.fontRendererObj.getStringWidth(text)) / 2;
                int y = scaledResolution.getScaledHeight() - 35;
                GlStateManager.pushMatrix();
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
                this.mc.fontRendererObj.drawStringWithShadow(text, x, y, 16777215 + (textAlpha << 24));
                GlStateManager.disableBlend();
                GlStateManager.popMatrix();
            }
        }
    }

    @Override
    public void onSpectatorMenuClosed(SpectatorMenu menu)
    {
        this.menu = null;
        this.lastSelectionTime = 0L;
    }

    public boolean isMenuActive()
    {
        return this.menu != null;
    }

    public void onMouseScroll(int scrollDelta)
    {
        int index = this.menu.getSelectedSlot() + scrollDelta;

        while (
            index >= 0 && index <= 8 && (this.menu.getItem(index) == SpectatorMenu.EMPTY_SLOT || !this.menu.getItem(index).isEnabled())
        )
        {
            index += scrollDelta;
        }

        if (index >= 0 && index <= 8)
        {
            this.menu.selectSlot(index);
            this.lastSelectionTime = Minecraft.getSystemTime();
        }
    }

    public void onMiddleClick()
    {
        this.lastSelectionTime = Minecraft.getSystemTime();

        if (this.isMenuActive())
        {
            int selectedSlot = this.menu.getSelectedSlot();

            if (selectedSlot != -1)
            {
                this.menu.selectSlot(selectedSlot);
            }
        }
        else
        {
            this.menu = new SpectatorMenu(this);
        }
    }
}
