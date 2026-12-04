package net.minecraft.client.gui;

import java.io.IOException;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.gen.FlatGeneratorInfo;
import net.minecraft.world.gen.FlatLayerInfo;

public class GuiCreateFlatWorld extends GuiScreen
{
    private final GuiCreateWorld createWorldGui;
    private FlatGeneratorInfo theFlatGeneratorInfo = FlatGeneratorInfo.getDefaultFlatGenerator();
    private String flatWorldTitle;

    /** The text used to identify the material for a layer */
    private String materialText;

    /** The text used to identify the height of a layer */
    private String heightText;
    private GuiCreateFlatWorld.Details createFlatWorldListSlotGui;

    /** The (unused and permenantly hidden) add layer button */
    private GuiButton addLayerButton;

    /** The (unused and permenantly hidden) edit layer button */
    private GuiButton editLayerButton;

    /** The remove layer button */
    private GuiButton removeLayerButton;

    public GuiCreateFlatWorld(GuiCreateWorld createWorldGuiIn, String preset)
    {
        this.createWorldGui = createWorldGuiIn;
        this.setPreset(preset);
    }

    /**
     * Gets the superflat preset in the text format described on the Superflat article on the Minecraft Wiki
     */
    public String getPreset()
    {
        return this.theFlatGeneratorInfo.toString();
    }

    /**
     * Sets the superflat preset. Invalid or null values will result in the default superflat preset being used.
     */
    public void setPreset(String preset)
    {
        this.theFlatGeneratorInfo = FlatGeneratorInfo.createFlatGeneratorFromString(preset);
    }

    @Override
    public void initGui()
    {
        this.buttonList.clear();
        this.flatWorldTitle = I18n.format("createWorld.customize.flat.title");
        this.materialText = I18n.format("createWorld.customize.flat.tile");
        this.heightText = I18n.format("createWorld.customize.flat.height");
        this.createFlatWorldListSlotGui = new GuiCreateFlatWorld.Details();
        this.buttonList
        .add(
            this.addLayerButton = new GuiButton(
            2, this.width / 2 - 154, this.height - 52, 100, 20, I18n.format("createWorld.customize.flat.addLayer") + " (NYI)"
        )
        );
        this.buttonList
        .add(
            this.editLayerButton = new GuiButton(
            3, this.width / 2 - 50, this.height - 52, 100, 20, I18n.format("createWorld.customize.flat.editLayer") + " (NYI)"
        )
        );
        this.buttonList
        .add(
            this.removeLayerButton = new GuiButton(
            4, this.width / 2 - 155, this.height - 52, 150, 20, I18n.format("createWorld.customize.flat.removeLayer")
        )
        );
        this.buttonList.add(new GuiButton(0, this.width / 2 - 155, this.height - 28, 150, 20, I18n.format("gui.done")));
        this.buttonList
        .add(new GuiButton(5, this.width / 2 + 5, this.height - 52, 150, 20, I18n.format("createWorld.customize.presets")));
        this.buttonList.add(new GuiButton(1, this.width / 2 + 5, this.height - 28, 150, 20, I18n.format("gui.cancel")));
        this.addLayerButton.visible = this.editLayerButton.visible = false;
        this.theFlatGeneratorInfo.updateLayers();
        this.onLayersChanged();
    }

    @Override
    public void handleMouseInput() throws IOException
    {
        super.handleMouseInput();
        this.createFlatWorldListSlotGui.handleMouseInput();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        int layerListIndex = this.theFlatGeneratorInfo.getFlatLayers().size() - this.createFlatWorldListSlotGui.selectedLayer - 1;

        if (button.id == 1)
        {
            this.mc.displayGuiScreen(this.createWorldGui);
        }
        else if (button.id == 0)
        {
            this.createWorldGui.chunkProviderSettingsJson = this.getPreset();
            this.mc.displayGuiScreen(this.createWorldGui);
        }
        else if (button.id == 5)
        {
            this.mc.displayGuiScreen(new GuiFlatPresets(this));
        }
        else if (button.id == 4 && this.hasSelectedLayer())
        {
            this.theFlatGeneratorInfo.getFlatLayers().remove(layerListIndex);
            this.createFlatWorldListSlotGui.selectedLayer = Math.min(this.createFlatWorldListSlotGui.selectedLayer, this.theFlatGeneratorInfo.getFlatLayers().size() - 1);
        }

        this.theFlatGeneratorInfo.updateLayers();
        this.onLayersChanged();
    }

    /**
     * Would update whether or not the edit and remove buttons are enabled, but is currently disabled and always
     * disables the buttons (which are invisible anyways)
     */
    public void onLayersChanged()
    {
        boolean hasSelectedLayer = this.hasSelectedLayer();
        this.removeLayerButton.enabled = hasSelectedLayer;
        this.editLayerButton.enabled = hasSelectedLayer;
        this.editLayerButton.enabled = false;
        this.addLayerButton.enabled = false;
    }

    /**
     * Returns whether there is a valid layer selection
     */
    private boolean hasSelectedLayer()
    {
        return this.createFlatWorldListSlotGui.selectedLayer > -1 && this.createFlatWorldListSlotGui.selectedLayer < this.theFlatGeneratorInfo.getFlatLayers().size();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.createFlatWorldListSlotGui.drawScreen(mouseX, mouseY, partialTicks);
        this.drawCenteredString(this.fontRendererObj, this.flatWorldTitle, this.width / 2, 8, 16777215);
        int x = this.width / 2 - 92 - 16;
        this.drawString(this.fontRendererObj, this.materialText, x, 32, 16777215);
        this.drawString(this.fontRendererObj, this.heightText, x + 2 + 213 - this.fontRendererObj.getStringWidth(this.heightText), 32, 16777215);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    class Details extends GuiSlot
    {
        public int selectedLayer = -1;

        public Details()
        {
            super(
                GuiCreateFlatWorld.this.mc,
                GuiCreateFlatWorld.this.width,
                GuiCreateFlatWorld.this.height,
                43,
                GuiCreateFlatWorld.this.height - 60,
                24
            );
        }

        private void drawItem(int x, int z, ItemStack itemToDraw)
        {
            this.drawItemBackground(x + 1, z + 1);
            GlStateManager.enableRescaleNormal();

            if (itemToDraw != null && itemToDraw.getItem() != null)
            {
                RenderHelper.enableGUIStandardItemLighting();
                GuiCreateFlatWorld.this.itemRender.renderItemIntoGUI(itemToDraw, x + 2, z + 2);
                RenderHelper.disableStandardItemLighting();
            }

            GlStateManager.disableRescaleNormal();
        }

        private void drawItemBackground(int x, int y)
        {
            this.drawItemSprite(x, y, 0, 0);
        }

        private void drawItemSprite(int x, int z, int textureX, int textureY)
        {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            this.mc.getTextureManager().bindTexture(Gui.statIcons);
            float uScale = 0.0078125F;
            float vScale = 0.0078125F;
            int spriteWidth = 18;
            int spriteHeight = 18;
            Tessellator instance = Tessellator.getInstance();
            WorldRenderer worldRenderer = instance.getWorldRenderer();
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.pos(x + 0, z + 18, GuiCreateFlatWorld.this.zLevel)
            .tex((textureX + 0) * 0.0078125F, (textureY + 18) * 0.0078125F)
            .endVertex();
            worldRenderer.pos(x + 18, z + 18, GuiCreateFlatWorld.this.zLevel)
            .tex((textureX + 18) * 0.0078125F, (textureY + 18) * 0.0078125F)
            .endVertex();
            worldRenderer.pos(x + 18, z + 0, GuiCreateFlatWorld.this.zLevel)
            .tex((textureX + 18) * 0.0078125F, (textureY + 0) * 0.0078125F)
            .endVertex();
            worldRenderer.pos(x + 0, z + 0, GuiCreateFlatWorld.this.zLevel)
            .tex((textureX + 0) * 0.0078125F, (textureY + 0) * 0.0078125F)
            .endVertex();
            instance.draw();
        }

        @Override
        protected int getSize()
        {
            return GuiCreateFlatWorld.this.theFlatGeneratorInfo.getFlatLayers().size();
        }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY)
        {
            this.selectedLayer = slotIndex;
            GuiCreateFlatWorld.this.onLayersChanged();
        }

        @Override
        protected boolean isSelected(int slotIndex)
        {
            return slotIndex == this.selectedLayer;
        }

        @Override
        protected void drawBackground()
        {
        }

        @Override
        protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
        {
            FlatLayerInfo flatLayerInfo = GuiCreateFlatWorld.this.theFlatGeneratorInfo
                                          .getFlatLayers()
                                          .get(GuiCreateFlatWorld.this.theFlatGeneratorInfo.getFlatLayers().size() - entryID - 1);
            IBlockState layerMaterial = flatLayerInfo.getLayerMaterial();
            Block block = layerMaterial.getBlock();
            Item item = Item.getItemFromBlock(block);
            ItemStack itemStack = block != Blocks.air && item != null ? new ItemStack(item, 1, block.getMetaFromState(layerMaterial)) : null;
            String text = itemStack == null ? "Air" : item.getItemStackDisplayName(itemStack);

            if (item == null)
            {
                if (block == Blocks.water || block == Blocks.flowing_water)
                {
                    item = Items.water_bucket;
                }
                else if (block == Blocks.lava || block == Blocks.flowing_lava)
                {
                    item = Items.lava_bucket;
                }

                if (item != null)
                {
                    itemStack = new ItemStack(item, 1, block.getMetaFromState(layerMaterial));
                    text = block.getLocalizedName();
                }
            }

            this.drawItem(slotLeft, slotTop, itemStack);
            GuiCreateFlatWorld.this.fontRendererObj.drawString(text, slotLeft + 18 + 5, slotTop + 3, 16777215);
            String layerCountText;

            if (entryID == 0)
            {
                layerCountText = I18n.format("createWorld.customize.flat.layer.top", flatLayerInfo.getLayerCount());
            }
            else if (entryID == GuiCreateFlatWorld.this.theFlatGeneratorInfo.getFlatLayers().size() - 1)
            {
                layerCountText = I18n.format("createWorld.customize.flat.layer.bottom", flatLayerInfo.getLayerCount());
            }
            else
            {
                layerCountText = I18n.format("createWorld.customize.flat.layer", flatLayerInfo.getLayerCount());
            }

            GuiCreateFlatWorld.this.fontRendererObj
            .drawString(layerCountText, slotLeft + 2 + 213 - GuiCreateFlatWorld.this.fontRendererObj.getStringWidth(layerCountText), slotTop + 3, 16777215);
        }

        @Override
        protected int getScrollBarX()
        {
            return this.width - 70;
        }
    }
}
