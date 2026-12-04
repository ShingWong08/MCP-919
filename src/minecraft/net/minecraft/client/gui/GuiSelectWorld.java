package net.minecraft.client.gui;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import net.minecraft.client.AnvilConverterException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.SaveFormatComparator;
import net.minecraft.world.storage.WorldInfo;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiSelectWorld extends GuiScreen implements GuiYesNoCallback
{
    private static final Logger logger = LogManager.getLogger();
    /**
     * 26.3 world rows are 270 wide and start with a 32 pixel icon. 1.8.9 saves no world icons, so every world shows
     * the 26.3 placeholder, which turns into a play arrow while the mouse is on the row.
     */
    private static final int WORLD_ROW_WIDTH = 270;
    private static final int WORLD_ICON_SIZE = 32;
    private static final ResourceLocation UNKNOWN_WORLD_ICON = new ResourceLocation("textures/misc/unknown_server.png");
    private static final ResourceLocation JOIN = new ResourceLocation("textures/gui/sprites/world_list/join.png");
    private static final ResourceLocation JOIN_HIGHLIGHTED = new ResourceLocation("textures/gui/sprites/world_list/join_highlighted.png");
    /** The light gray 26.3 lays over the icon under the play arrow. */
    private static final int JOIN_HOVER_COLOR = 0xA0909090;

    /** Date formatter used to show when each world was last played. */
    private final DateFormat lastPlayedDateFormat = new SimpleDateFormat();
    protected GuiScreen parentScreen;
    protected String screenTitle = "Select world";

    /**
     * Whether a world launch has already been started, so a second launch is ignored.
     */
    private boolean isLaunchingWorld;
    private int selectedIndex;
    private java.util.List<SaveFormatComparator> saveList;
    private GuiSelectWorld.List availableWorlds;

    /** Localized default world name used for saves without a display name. */
    private String defaultWorldName;

    /**
     * Localized text shown for worlds that must be converted before loading.
     */
    private String conversionRequiredText;

    /** Localized game mode names indexed by game type ID. */
    private String[] gameModeNames = new String[4];
    private boolean confirmingDelete;
    private GuiButton deleteButton;
    private GuiButton selectButton;
    private GuiButton renameButton;
    private GuiButton recreateButton;

    public GuiSelectWorld(GuiScreen parentScreenIn)
    {
        this.parentScreen = parentScreenIn;
    }

    @Override
    public void initGui()
    {
        this.screenTitle = I18n.format("selectWorld.title");

        try
        {
            this.loadLevelList();
        }
        catch (AnvilConverterException anvilConverterException)
        {
            logger.error("Couldn't load level list", anvilConverterException);
            this.mc.displayGuiScreen(new GuiErrorScreen("Unable to load worlds", anvilConverterException.getMessage()));
            return;
        }

        this.defaultWorldName = I18n.format("selectWorld.world");
        this.conversionRequiredText = I18n.format("selectWorld.conversion");
        this.gameModeNames[WorldSettings.GameType.SURVIVAL.getID()] = I18n.format("gameMode.survival");
        this.gameModeNames[WorldSettings.GameType.CREATIVE.getID()] = I18n.format("gameMode.creative");
        this.gameModeNames[WorldSettings.GameType.ADVENTURE.getID()] = I18n.format("gameMode.adventure");
        this.gameModeNames[WorldSettings.GameType.SPECTATOR.getID()] = I18n.format("gameMode.spectator");
        this.availableWorlds = new GuiSelectWorld.List(this.mc);
        this.availableWorlds.registerScrollButtons(4, 5);
        this.addWorldSelectionButtons();
    }

    @Override
    public void handleMouseInput() throws IOException
    {
        super.handleMouseInput();
        this.availableWorlds.handleMouseInput();
    }

    private void loadLevelList() throws AnvilConverterException
    {
        ISaveFormat saveLoader = this.mc.getSaveLoader();
        this.saveList = saveLoader.getSaveList();
        Collections.sort(this.saveList);
        this.selectedIndex = -1;
    }

    /**
     * Returns the folder name of the save at the given index.
     */
    protected String getSaveFileName(int worldIndex)
    {
        return this.saveList.get(worldIndex).getFileName();
    }

    /**
     * Returns the display name of the save at the given index, or a numbered default name when it has none.
     */
    protected String getSaveDisplayName(int worldIndex)
    {
        String displayName = this.saveList.get(worldIndex).getDisplayName();

        if (StringUtils.isEmpty(displayName))
        {
            displayName = I18n.format("selectWorld.world") + " " + (worldIndex + 1);
        }

        return displayName;
    }

    public void addWorldSelectionButtons()
    {
        this.buttonList
        .add(
            this.selectButton = new GuiButton(1, this.width / 2 - 154, this.height - 52, 150, 20, I18n.format("selectWorld.select"))
        );
        this.buttonList.add(new GuiButton(3, this.width / 2 + 4, this.height - 52, 150, 20, I18n.format("selectWorld.create")));
        this.buttonList
        .add(this.renameButton = new GuiButton(6, this.width / 2 - 154, this.height - 28, 72, 20, I18n.format("selectWorld.rename")));
        this.buttonList
        .add(this.deleteButton = new GuiButton(2, this.width / 2 - 76, this.height - 28, 72, 20, I18n.format("selectWorld.delete")));
        this.buttonList
        .add(this.recreateButton = new GuiButton(7, this.width / 2 + 4, this.height - 28, 72, 20, I18n.format("selectWorld.recreate")));
        this.buttonList.add(new GuiButton(0, this.width / 2 + 82, this.height - 28, 72, 20, I18n.format("gui.cancel")));
        this.selectButton.enabled = false;
        this.deleteButton.enabled = false;
        this.renameButton.enabled = false;
        this.recreateButton.enabled = false;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.enabled)
        {
            if (button.id == 2)
            {
                String saveDisplayName = this.getSaveDisplayName(this.selectedIndex);

                if (saveDisplayName != null)
                {
                    this.confirmingDelete = true;
                    GuiYesNo guiYesNo = makeDeleteWorldYesNo(this, saveDisplayName, this.selectedIndex);
                    this.mc.displayGuiScreen(guiYesNo);
                }
            }
            else if (button.id == 1)
            {
                this.launchWorld(this.selectedIndex);
            }
            else if (button.id == 3)
            {
                this.mc.displayGuiScreen(new GuiCreateWorld(this));
            }
            else if (button.id == 6)
            {
                this.mc.displayGuiScreen(new GuiRenameWorld(this, this.getSaveFileName(this.selectedIndex)));
            }
            else if (button.id == 0)
            {
                this.mc.displayGuiScreen(this.parentScreen);
            }
            else if (button.id == 7)
            {
                GuiCreateWorld guiCreateWorld = new GuiCreateWorld(this);
                ISaveHandler saveLoader = this.mc.getSaveLoader().getSaveLoader(this.getSaveFileName(this.selectedIndex), false);
                WorldInfo worldInfo = saveLoader.loadWorldInfo();
                saveLoader.flush();
                guiCreateWorld.recreateFromExistingWorld(worldInfo);
                this.mc.displayGuiScreen(guiCreateWorld);
            }
            else
            {
                this.availableWorlds.actionPerformed(button);
            }
        }
    }

    /**
     * Closes the screen and starts the integrated server for the save at the given index.
     */
    public void launchWorld(int worldIndex)
    {
        this.mc.displayGuiScreen(null);

        if (!this.isLaunchingWorld)
        {
            this.isLaunchingWorld = true;
            String saveFileName = this.getSaveFileName(worldIndex);

            if (saveFileName == null)
            {
                saveFileName = "World" + worldIndex;
            }

            String saveDisplayName = this.getSaveDisplayName(worldIndex);

            if (saveDisplayName == null)
            {
                saveDisplayName = "World" + worldIndex;
            }

            if (this.mc.getSaveLoader().canLoadWorld(saveFileName))
            {
                this.mc.launchIntegratedServer(saveFileName, saveDisplayName, null);
            }
        }
    }

    @Override
    public void confirmClicked(boolean result, int id)
    {
        if (this.confirmingDelete)
        {
            this.confirmingDelete = false;

            if (result)
            {
                ISaveFormat saveLoader = this.mc.getSaveLoader();
                saveLoader.flushCache();
                saveLoader.deleteWorldDirectory(this.getSaveFileName(id));

                try
                {
                    this.loadLevelList();
                }
                catch (AnvilConverterException anvilConverterException)
                {
                    logger.error("Couldn't load level list", anvilConverterException);
                }
            }

            this.mc.displayGuiScreen(this);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.availableWorlds.drawScreen(mouseX, mouseY, partialTicks);
        this.drawCenteredString(this.fontRendererObj, this.screenTitle, this.width / 2, 20, 16777215);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    public static GuiYesNo makeDeleteWorldYesNo(GuiYesNoCallback selectWorld, String name, int id)
    {
        String messageLine1In = I18n.format("selectWorld.deleteQuestion");
        String messageLine2In = "'" + name + "' " + I18n.format("selectWorld.deleteWarning");
        String confirmButtonTextIn = I18n.format("selectWorld.deleteButton");
        String cancelButtonTextIn = I18n.format("gui.cancel");
        return new GuiYesNo(selectWorld, messageLine1In, messageLine2In, confirmButtonTextIn, cancelButtonTextIn, id);
    }

    class List extends GuiSlot
    {
        public List(Minecraft mcIn)
        {
            super(mcIn, GuiSelectWorld.this.width, GuiSelectWorld.this.height, 32, GuiSelectWorld.this.height - 64, 36);
        }

        @Override
        protected int getSize()
        {
            return GuiSelectWorld.this.saveList.size();
        }

        /**
         * Select the clicked world, and play it on a double click or, as in 26.3, a click on its icon.
         */
        @Override
        protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY)
        {
            GuiSelectWorld.this.selectedIndex = slotIndex;
            boolean enabled = GuiSelectWorld.this.selectedIndex >= 0 && GuiSelectWorld.this.selectedIndex < this.getSize();
            GuiSelectWorld.this.selectButton.enabled = enabled;
            GuiSelectWorld.this.deleteButton.enabled = enabled;
            GuiSelectWorld.this.renameButton.enabled = enabled;
            GuiSelectWorld.this.recreateButton.enabled = enabled;
            boolean isOnIcon = mouseX < this.left + this.width / 2 - WORLD_ROW_WIDTH / 2 + 2 + WORLD_ICON_SIZE;

            if (enabled && (isDoubleClick || isOnIcon))
            {
                GuiSelectWorld.this.launchWorld(slotIndex);
            }
        }

        @Override
        public int getListWidth()
        {
            return WORLD_ROW_WIDTH;
        }

        /**
         * Put the scroll bar where 26.3 does: 2 pixels right of a 6 pixel gap after the rows.
         */
        @Override
        protected int getScrollBarX()
        {
            return this.width / 2 + WORLD_ROW_WIDTH / 2 + 8;
        }

        @Override
        protected boolean isSelected(int slotIndex)
        {
            return slotIndex == GuiSelectWorld.this.selectedIndex;
        }

        @Override
        protected int getContentHeight()
        {
            return GuiSelectWorld.this.saveList.size() * 36;
        }

        @Override
        protected void drawBackground()
        {
            GuiSelectWorld.this.drawDefaultBackground();
        }

        @Override
        protected void drawSlot(int entryID, int slotLeft, int slotTop, int slotInnerHeight, int mouseXIn, int mouseYIn)
        {
            SaveFormatComparator saveFormatComparator = GuiSelectWorld.this.saveList.get(entryID);
            String displayName = saveFormatComparator.getDisplayName();

            if (StringUtils.isEmpty(displayName))
            {
                displayName = GuiSelectWorld.this.defaultWorldName + " " + (entryID + 1);
            }

            String fileName = saveFormatComparator.getFileName();
            fileName = fileName + " (" + GuiSelectWorld.this.lastPlayedDateFormat.format(new Date(saveFormatComparator.getLastTimePlayed()));
            fileName = fileName + ")";
            String text = "";

            if (saveFormatComparator.requiresConversion())
            {
                text = GuiSelectWorld.this.conversionRequiredText + " " + text;
            }
            else
            {
                text = GuiSelectWorld.this.gameModeNames[saveFormatComparator.getEnumGameType().getID()];

                if (saveFormatComparator.isHardcoreModeEnabled())
                {
                    text = EnumChatFormatting.DARK_RED + I18n.format("gameMode.hardcore") + EnumChatFormatting.RESET;
                }

                if (saveFormatComparator.getCheatsEnabled())
                {
                    text = text + ", " + I18n.format("selectWorld.cheats");
                }
            }

            int textLeft = slotLeft + WORLD_ICON_SIZE + 3;
            GuiSelectWorld.this.drawString(GuiSelectWorld.this.fontRendererObj, displayName, textLeft, slotTop + 1, 16777215);
            GuiSelectWorld.this.drawString(GuiSelectWorld.this.fontRendererObj, fileName, textLeft, slotTop + 12, 8421504);
            GuiSelectWorld.this.drawString(GuiSelectWorld.this.fontRendererObj, text, textLeft, slotTop + 21, 8421504);
            Gui.drawTexture(UNKNOWN_WORLD_ICON, slotLeft, slotTop, 0, 0, WORLD_ICON_SIZE, WORLD_ICON_SIZE, WORLD_ICON_SIZE, WORLD_ICON_SIZE);
            boolean isHovered = this.isMouseYWithinSlotBounds(mouseYIn) && this.getSlotIndexFromScreenCoords(mouseXIn, mouseYIn) == entryID;

            if (this.mc.gameSettings.touchscreen || isHovered)
            {
                Gui.drawRect(slotLeft, slotTop, slotLeft + WORLD_ICON_SIZE, slotTop + WORLD_ICON_SIZE, JOIN_HOVER_COLOR);
                ResourceLocation joinSprite = mouseXIn < slotLeft + WORLD_ICON_SIZE ? JOIN_HIGHLIGHTED : JOIN;
                Gui.drawTexture(joinSprite, slotLeft, slotTop, 0, 0, WORLD_ICON_SIZE, WORLD_ICON_SIZE, WORLD_ICON_SIZE, WORLD_ICON_SIZE);
            }
        }
    }
}
