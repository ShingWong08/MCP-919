package net.minecraft.client.renderer;

import java.util.Collection;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public abstract class InventoryEffectRenderer extends GuiContainer
{
    private boolean hasActivePotionEffects;

    public InventoryEffectRenderer(Container inventorySlotsIn)
    {
        super(inventorySlotsIn);
    }

    @Override
    public void initGui()
    {
        super.initGui();
        this.updateActivePotionEffects();
    }

    protected void updateActivePotionEffects()
    {
        if (!this.mc.thePlayer.getActivePotionEffects().isEmpty())
        {
            this.guiLeft = 160 + (this.width - this.xSize - 200) / 2;
            this.hasActivePotionEffects = true;
        }
        else
        {
            this.guiLeft = (this.width - this.xSize) / 2;
            this.hasActivePotionEffects = false;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        super.drawScreen(mouseX, mouseY, partialTicks);

        if (this.hasActivePotionEffects)
        {
            this.drawActivePotionEffects();
        }
    }

    private void drawActivePotionEffects()
    {
        int x = this.guiLeft - 124;
        int guiTop = this.guiTop;
        int inventoryHeight = 166;
        Collection<PotionEffect> activePotionEffects = this.mc.thePlayer.getActivePotionEffects();

        if (!activePotionEffects.isEmpty())
        {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableLighting();
            int entrySpacing = 33;

            if (activePotionEffects.size() > 5)
            {
                entrySpacing = 132 / (activePotionEffects.size() - 1);
            }

            for (PotionEffect potionEffect : this.mc.thePlayer.getActivePotionEffects())
            {
                Potion potion = Potion.potionTypes[potionEffect.getPotionID()];
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                this.mc.getTextureManager().bindTexture(inventoryBackground);
                this.drawTexturedModalRect(x, guiTop, 0, 166, 140, 32);

                if (potion.hasStatusIcon())
                {
                    int statusIconIndex = potion.getStatusIconIndex();
                    this.drawTexturedModalRect(x + 6, guiTop + 7, 0 + statusIconIndex % 8 * 18, 198 + statusIconIndex / 8 * 18, 18, 18);
                }

                String text = I18n.format(potion.getName());

                if (potionEffect.getAmplifier() == 1)
                {
                    text = text + " " + I18n.format("enchantment.level.2");
                }
                else if (potionEffect.getAmplifier() == 2)
                {
                    text = text + " " + I18n.format("enchantment.level.3");
                }
                else if (potionEffect.getAmplifier() == 3)
                {
                    text = text + " " + I18n.format("enchantment.level.4");
                }

                this.fontRendererObj.drawStringWithShadow(text, x + 10 + 18, guiTop + 6, 16777215);
                String durationString = Potion.getDurationString(potionEffect);
                this.fontRendererObj.drawStringWithShadow(durationString, x + 10 + 18, guiTop + 6 + 10, 8355711);
                guiTop += entrySpacing;
            }
        }
    }
}
