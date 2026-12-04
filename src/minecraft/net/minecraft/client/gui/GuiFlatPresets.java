package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.BlockTallGrass;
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
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.FlatGeneratorInfo;
import net.minecraft.world.gen.FlatLayerInfo;
import net.minecraft.client.platform.Keyboard;

public class GuiFlatPresets extends GuiScreen
{
    private static final List<GuiFlatPresets.LayerItem> FLAT_WORLD_PRESETS = Lists.newArrayList();
    private final GuiCreateFlatWorld parentScreen;
    private String presetsTitle;
    private String presetsShare;
    private String listText;
    private GuiFlatPresets.ListSlot list;
    private GuiButton btnSelect;
    private GuiTextField export;

    public GuiFlatPresets(GuiCreateFlatWorld parent)
    {
        this.parentScreen = parent;
    }

    @Override
    public void initGui()
    {
        this.buttonList.clear();
        Keyboard.enableRepeatEvents(true);
        this.presetsTitle = I18n.format("createWorld.customize.presets.title");
        this.presetsShare = I18n.format("createWorld.customize.presets.share");
        this.listText = I18n.format("createWorld.customize.presets.list");
        this.export = new GuiTextField(2, this.fontRendererObj, 50, 40, this.width - 100, 20);
        this.list = new GuiFlatPresets.ListSlot();
        this.export.setMaxStringLength(1230);
        this.export.setText(this.parentScreen.getPreset());
        this.buttonList
        .add(
            this.btnSelect = new GuiButton(
            0, this.width / 2 - 155, this.height - 28, 150, 20, I18n.format("createWorld.customize.presets.select")
        )
        );
        this.buttonList.add(new GuiButton(1, this.width / 2 + 5, this.height - 28, 150, 20, I18n.format("gui.cancel")));
        this.updateButtonValidity();
    }

    @Override
    public void handleMouseInput() throws IOException
    {
        super.handleMouseInput();
        this.list.handleMouseInput();
    }

    @Override
    public void onGuiClosed()
    {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        this.export.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (!this.export.textboxKeyTyped(typedChar, keyCode))
        {
            super.keyTyped(typedChar, keyCode);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.id == 0 && this.hasValidSelection())
        {
            this.parentScreen.setPreset(this.export.getText());
            this.mc.displayGuiScreen(this.parentScreen);
        }
        else if (button.id == 1)
        {
            this.mc.displayGuiScreen(this.parentScreen);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.list.drawScreen(mouseX, mouseY, partialTicks);
        this.drawCenteredString(this.fontRendererObj, this.presetsTitle, this.width / 2, 8, 16777215);
        this.drawString(this.fontRendererObj, this.presetsShare, 50, 30, 10526880);
        this.drawString(this.fontRendererObj, this.listText, 50, 70, 10526880);
        this.export.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void updateScreen()
    {
        this.export.updateCursorCounter();
        super.updateScreen();
    }

    public void updateButtonValidity()
    {
        boolean hasValidSelection = this.hasValidSelection();
        this.btnSelect.enabled = hasValidSelection;
    }

    private boolean hasValidSelection()
    {
        return this.list.selected > -1 && this.list.selected < FLAT_WORLD_PRESETS.size()
               || this.export.getText().length() > 1;
    }

    /**
     * Adds a flat world preset with the given name, icon item (metadata 0), biome and layers listed top to bottom, with
     * no structure features.
     */
    private static void registerPresetWithoutFeatures(String name, Item item, BiomeGenBase biomeGenBase, FlatLayerInfo... flatLayerInfos)
    {
        registerPreset(name, item, 0, biomeGenBase, null, flatLayerInfos);
    }

    /**
     * Adds a flat world preset with the given name, icon item (metadata 0), biome, structure features and layers listed
     * top to bottom.
     */
    private static void registerPresetWithFeatures(String name, Item icon, BiomeGenBase biome, List<String> features, FlatLayerInfo... layers)
    {
        registerPreset(name, icon, 0, biome, features, layers);
    }

    /**
     * Builds a flat generator from the given biome, structure features and layers (listed top to bottom) and adds it to
     * the preset list with its name and icon item and metadata.
     */
    private static void registerPreset(
        String name, Item icon, int iconMetadata, BiomeGenBase biome, List<String> features, FlatLayerInfo... layers
    )
    {
        FlatGeneratorInfo flatGeneratorInfo = new FlatGeneratorInfo();

        for (int index = layers.length - 1; index >= 0; index--)
        {
            flatGeneratorInfo.getFlatLayers().add(layers[index]);
        }

        flatGeneratorInfo.setBiome(biome.biomeID);
        flatGeneratorInfo.updateLayers();

        if (features != null)
        {
            for (String string : features)
            {
                flatGeneratorInfo.getWorldFeatures().put(string, Maps.newHashMap());
            }
        }

        FLAT_WORLD_PRESETS.add(new GuiFlatPresets.LayerItem(icon, iconMetadata, name, flatGeneratorInfo.toString()));
    }

    static
    {
        registerPresetWithFeatures(
            "Classic Flat",
            Item.getItemFromBlock(Blocks.grass),
            BiomeGenBase.plains,
            Arrays.asList("village"),
            new FlatLayerInfo(1, Blocks.grass),
            new FlatLayerInfo(2, Blocks.dirt),
            new FlatLayerInfo(1, Blocks.bedrock)
        );
        registerPresetWithFeatures(
            "Tunnelers' Dream",
            Item.getItemFromBlock(Blocks.stone),
            BiomeGenBase.extremeHills,
            Arrays.asList("biome_1", "dungeon", "decoration", "stronghold", "mineshaft"),
            new FlatLayerInfo(1, Blocks.grass),
            new FlatLayerInfo(5, Blocks.dirt),
            new FlatLayerInfo(230, Blocks.stone),
            new FlatLayerInfo(1, Blocks.bedrock)
        );
        registerPresetWithFeatures(
            "Water World",
            Items.water_bucket,
            BiomeGenBase.deepOcean,
            Arrays.asList("biome_1", "oceanmonument"),
            new FlatLayerInfo(90, Blocks.water),
            new FlatLayerInfo(5, Blocks.sand),
            new FlatLayerInfo(5, Blocks.dirt),
            new FlatLayerInfo(5, Blocks.stone),
            new FlatLayerInfo(1, Blocks.bedrock)
        );
        registerPreset(
            "Overworld",
            Item.getItemFromBlock(Blocks.tallgrass),
            BlockTallGrass.EnumType.GRASS.getMeta(),
            BiomeGenBase.plains,
            Arrays.asList("village", "biome_1", "decoration", "stronghold", "mineshaft", "dungeon", "lake", "lava_lake"),
            new FlatLayerInfo(1, Blocks.grass),
            new FlatLayerInfo(3, Blocks.dirt),
            new FlatLayerInfo(59, Blocks.stone),
            new FlatLayerInfo(1, Blocks.bedrock)
        );
        registerPresetWithFeatures(
            "Snowy Kingdom",
            Item.getItemFromBlock(Blocks.snow_layer),
            BiomeGenBase.icePlains,
            Arrays.asList("village", "biome_1"),
            new FlatLayerInfo(1, Blocks.snow_layer),
            new FlatLayerInfo(1, Blocks.grass),
            new FlatLayerInfo(3, Blocks.dirt),
            new FlatLayerInfo(59, Blocks.stone),
            new FlatLayerInfo(1, Blocks.bedrock)
        );
        registerPresetWithFeatures(
            "Bottomless Pit",
            Items.feather,
            BiomeGenBase.plains,
            Arrays.asList("village", "biome_1"),
            new FlatLayerInfo(1, Blocks.grass),
            new FlatLayerInfo(3, Blocks.dirt),
            new FlatLayerInfo(2, Blocks.cobblestone)
        );
        registerPresetWithFeatures(
            "Desert",
            Item.getItemFromBlock(Blocks.sand),
            BiomeGenBase.desert,
            Arrays.asList("village", "biome_1", "decoration", "stronghold", "mineshaft", "dungeon"),
            new FlatLayerInfo(8, Blocks.sand),
            new FlatLayerInfo(52, Blocks.sandstone),
            new FlatLayerInfo(3, Blocks.stone),
            new FlatLayerInfo(1, Blocks.bedrock)
        );
        registerPresetWithoutFeatures(
            "Redstone Ready",
            Items.redstone,
            BiomeGenBase.desert,
            new FlatLayerInfo(52, Blocks.sandstone),
            new FlatLayerInfo(3, Blocks.stone),
            new FlatLayerInfo(1, Blocks.bedrock)
        );
    }

    static class LayerItem
    {
        public Item icon;
        public int iconMetadata;
        public String name;
        public String generatorInfo;

        public LayerItem(Item iconIn, int iconMetadataIn, String nameIn, String generatorInfoIn)
        {
            this.icon = iconIn;
            this.iconMetadata = iconMetadataIn;
            this.name = nameIn;
            this.generatorInfo = generatorInfoIn;
        }
    }

    class ListSlot extends GuiSlot
    {
        public int selected = -1;

        public ListSlot()
        {
            super(
                GuiFlatPresets.this.mc,
                GuiFlatPresets.this.width,
                GuiFlatPresets.this.height,
                80,
                GuiFlatPresets.this.height - 37,
                24
            );
        }

        private void renderIcon(int entryX, int entryY, Item icon, int iconMetadata)
        {
            this.blitSlotBg(entryX + 1, entryY + 1);
            GlStateManager.enableRescaleNormal();
            RenderHelper.enableGUIStandardItemLighting();
            GuiFlatPresets.this.itemRender.renderItemIntoGUI(new ItemStack(icon, 1, iconMetadata), entryX + 2, entryY + 2);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
        }

        private void blitSlotBg(int backgroundX, int backgroundY)
        {
            this.blitSlotIcon(backgroundX, backgroundY, 0, 0);
        }

        private void blitSlotIcon(int iconX, int iconY, int textureX, int textureY)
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
            worldRenderer.pos(iconX + 0, iconY + 18, GuiFlatPresets.this.zLevel)
            .tex((textureX + 0) * 0.0078125F, (textureY + 18) * 0.0078125F)
            .endVertex();
            worldRenderer.pos(iconX + 18, iconY + 18, GuiFlatPresets.this.zLevel)
            .tex((textureX + 18) * 0.0078125F, (textureY + 18) * 0.0078125F)
            .endVertex();
            worldRenderer.pos(iconX + 18, iconY + 0, GuiFlatPresets.this.zLevel)
            .tex((textureX + 18) * 0.0078125F, (textureY + 0) * 0.0078125F)
            .endVertex();
            worldRenderer.pos(iconX + 0, iconY + 0, GuiFlatPresets.this.zLevel)
            .tex((textureX + 0) * 0.0078125F, (textureY + 0) * 0.0078125F)
            .endVertex();
            instance.draw();
        }

        @Override
        protected int getSize()
        {
            return GuiFlatPresets.FLAT_WORLD_PRESETS.size();
        }

        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY)
        {
            this.selected = slotIndex;
            GuiFlatPresets.this.updateButtonValidity();
            GuiFlatPresets.this.export.setText(GuiFlatPresets.FLAT_WORLD_PRESETS.get(GuiFlatPresets.this.list.selected).generatorInfo);
        }

        @Override
        protected boolean isSelected(int slotIndex)
        {
            return slotIndex == this.selected;
        }

        @Override
        protected void drawBackground()
        {
        }

        @Override
        protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
        {
            GuiFlatPresets.LayerItem guiflatpresets$layeritem = GuiFlatPresets.FLAT_WORLD_PRESETS.get(entryID);
            this.renderIcon(slotLeft, slotTop, guiflatpresets$layeritem.icon, guiflatpresets$layeritem.iconMetadata);
            GuiFlatPresets.this.fontRendererObj.drawString(guiflatpresets$layeritem.name, slotLeft + 18 + 5, slotTop + 6, 16777215);
        }
    }
}
