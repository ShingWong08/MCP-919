package net.minecraft.client.gui;

import java.awt.EventQueue;
import java.awt.FileDialog;
import java.awt.Frame;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

/**
 * Lets the player choose a static background picture for the title screen and menus, or reset back
 * to the default panorama, with an unblurred live preview in the center of the screen.
 */
public class GuiBackgroundPicture extends GuiScreen
{
    private static final int HEADER_HEIGHT = 33;
    private static final int FOOTER_HEIGHT = 72;
    private static final int TITLE_TOP = 12;
    private static final int BUTTON_CHOOSE = 1;
    private static final int BUTTON_RESET = 2;
    private static final int BUTTON_DONE = 200;
    private static final int COLOR_WHITE = 0xFFFFFF;
    private static final int COLOR_STATUS = 0xE0E0E0;
    private static final int COLOR_MUTED = 0xA0A0A0;
    private static final int COLOR_ERROR = 0xFF5555;
    private static final ResourceLocation BAND_BACKGROUND = new ResourceLocation("textures/gui/menu_list_background.png");
    private static final ResourceLocation HEADER_SEPARATOR = new ResourceLocation("textures/gui/header_separator.png");
    private static final ResourceLocation FOOTER_SEPARATOR = new ResourceLocation("textures/gui/footer_separator.png");
    /** Native filter pattern used by Windows' FileDialog; standard ImageIO reads all of these. */
    private static final String IMAGE_FILE_PATTERN = "*.png;*.jpg;*.jpeg;*.bmp;*.gif";
    private static final String[] SUPPORTED_EXTENSIONS = {".png", ".jpg", ".jpeg", ".bmp", ".gif"};

    private final GuiScreen parentScreen;
    private final AtomicReference<String> pendingPath = new AtomicReference<>();
    private GuiButton chooseButton;
    private GuiButton resetButton;
    private volatile boolean isPickingFile;
    private volatile FileDialog activeDialog;
    private String statusError;

    public GuiBackgroundPicture(GuiScreen parentScreen)
    {
        this.parentScreen = parentScreen;
    }

    /**
     * Lay out the Choose Picture, Reset to Default, and Done buttons in the footer bar.
     */
    @Override
    public void initGui()
    {
        this.buttonList.clear();
        int actionRowTop = this.height - 50;
        this.chooseButton = new GuiButton(BUTTON_CHOOSE, this.width / 2 - 154, actionRowTop, 150, 20, "Choose Picture...");
        this.resetButton = new GuiButton(BUTTON_RESET, this.width / 2 + 4, actionRowTop, 150, 20, "Reset to Default");
        this.buttonList.add(this.chooseButton);
        this.buttonList.add(this.resetButton);
        this.buttonList.add(new GuiButton(BUTTON_DONE, this.width / 2 - 100, this.height - 26, I18n.format("gui.done")));

        if (this.statusError == null && GuiScreen.getCustomBackgroundError() != null)
        {
            this.statusError = "Failed to load " + fileNameOf(this.mc.gameSettings.backgroundPicture) + ": " + GuiScreen.getCustomBackgroundError();
        }

        this.updateButtonStates();
    }

    /**
     * Apply a file picked on the background thread as soon as the dialog closes.
     */
    @Override
    public void updateScreen()
    {
        this.applyPendingSelection();
    }

    /**
     * Dismiss any still-open native file dialog when the player leaves this screen.
     */
    @Override
    public void onGuiClosed()
    {
        FileDialog dialog = this.activeDialog;

        if (dialog != null)
        {
            EventQueue.invokeLater(dialog::dispose);
        }
    }

    /**
     * Handle Choose Picture, Reset to Default, and Done clicks.
     *
     * Parameters:
     *     Mandatory:
     *         - button (GuiButton): The clicked button.
     * Raises:
     *     IOException: Declared by GuiScreen.actionPerformed.
     */
    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (!button.enabled)
        {
            return;
        }

        if (button.id == BUTTON_CHOOSE)
        {
            this.openFilePicker();
        }
        else if (button.id == BUTTON_RESET)
        {
            this.mc.gameSettings.backgroundPicture = "";
            this.mc.gameSettings.saveOptions();
            GuiScreen.clearCustomBackground();
            this.statusError = null;
            this.updateButtonStates();
        }
        else if (button.id == BUTTON_DONE)
        {
            this.mc.displayGuiScreen(this.parentScreen);
        }
    }

    /**
     * Render the unblurred background preview between translucent 26.3 header and footer bands.
     *
     * Parameters:
     *     Mandatory:
     *         - mouseX (int): Cursor x in GUI pixels.
     *         - mouseY (int): Cursor y in GUI pixels.
     *         - partialTicks (float): Interpolation fraction for the current frame.
     */
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.applyPendingSelection();
        drawPanorama(this.mc);
        int footerTop = this.height - FOOTER_HEIGHT;
        drawTexture(BAND_BACKGROUND, 0, 0, 0, 0, this.width, HEADER_HEIGHT, 32, 32);
        drawTexture(HEADER_SEPARATOR, 0, HEADER_HEIGHT - 2, 0, 0, this.width, 2, 32, 2);
        drawTexture(BAND_BACKGROUND, 0, footerTop, 0, 0, this.width, FOOTER_HEIGHT, 32, 32);
        drawTexture(FOOTER_SEPARATOR, 0, footerTop, 0, 0, this.width, 2, 32, 2);
        this.drawCenteredString(this.fontRendererObj, "Background Picture", this.width / 2, TITLE_TOP, COLOR_WHITE);
        this.drawStatusLine(footerTop + 8);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /**
     * Open the OS file picker on a daemon thread so the GLFW render loop stays responsive.
     * Exits fullscreen first so the native dialog is never hidden behind an exclusive fullscreen window.
     */
    private void openFilePicker()
    {
        if (this.isPickingFile)
        {
            return;
        }

        if (this.mc.isFullScreen())
        {
            this.mc.toggleFullscreen();
        }

        this.isPickingFile = true;
        this.updateButtonStates();
        String initialDirectory = this.findInitialDirectory();
        Thread.ofPlatform().name("Background Picture Picker").daemon().start(() -> this.runFilePicker(initialDirectory));
    }

    /**
     * Run the native AWT FileDialog off the render thread and store any chosen path in pendingPath.
     *
     * Parameters:
     *     Mandatory:
     *         - initialDirectory (String): Starting folder for the dialog, or null for the OS default.
     */
    private void runFilePicker(String initialDirectory)
    {
        FileDialog dialog = new FileDialog((Frame)null, "Choose Background Picture", FileDialog.LOAD);
        this.activeDialog = dialog;

        try
        {
            if (initialDirectory != null)
            {
                dialog.setDirectory(initialDirectory);
            }

            dialog.setFile(IMAGE_FILE_PATTERN);
            dialog.setFilenameFilter((directory, fileName) -> isSupportedImageName(fileName));
            dialog.setAlwaysOnTop(true);
            dialog.setVisible(true);
            String selectedDirectory = dialog.getDirectory();
            String selectedFile = dialog.getFile();

            if (selectedDirectory != null && selectedFile != null)
            {
                this.pendingPath.set(Path.of(selectedDirectory, selectedFile).toAbsolutePath().toString());
            }
        }
        finally
        {
            this.activeDialog = null;
            dialog.dispose();
            this.isPickingFile = false;
        }
    }

    /**
     * Load a newly picked image on the OpenGL thread and persist it when valid.
     */
    private void applyPendingSelection()
    {
        String chosenPath = this.pendingPath.getAndSet(null);

        if (chosenPath != null)
        {
            String error = GuiScreen.loadCustomBackground(this.mc, chosenPath);

            if (error == null)
            {
                this.mc.gameSettings.backgroundPicture = chosenPath;
                this.mc.gameSettings.saveOptions();
                this.statusError = null;
            }
            else
            {
                this.statusError = "Failed to load " + fileNameOf(chosenPath) + ": " + error;
            }
        }

        this.updateButtonStates();
    }

    /**
     * Enable or disable Choose Picture and Reset to Default according to the current state.
     */
    private void updateButtonStates()
    {
        if (this.chooseButton != null)
        {
            this.chooseButton.enabled = !this.isPickingFile;
        }

        if (this.resetButton != null)
        {
            this.resetButton.enabled = !this.isPickingFile && !this.mc.gameSettings.backgroundPicture.isEmpty();
        }
    }

    /**
     * Draw one centered status line describing the current picture, picker state, or load error.
     *
     * Parameters:
     *     Mandatory:
     *         - top (int): Vertical position in GUI pixels.
     */
    private void drawStatusLine(int top)
    {
        String message;
        int color;

        if (this.statusError != null)
        {
            message = this.statusError;
            color = COLOR_ERROR;
        }
        else if (this.isPickingFile)
        {
            message = "Choose an image in the file picker window...";
            color = COLOR_STATUS;
        }
        else if (!this.mc.gameSettings.backgroundPicture.isEmpty())
        {
            message = "Current: " + fileNameOf(this.mc.gameSettings.backgroundPicture);
            color = COLOR_STATUS;
        }
        else
        {
            message = "Current: Default Panorama";
            color = COLOR_MUTED;
        }

        int maxWidth = Math.max(40, this.width - 24);
        String fitted = this.fontRendererObj.getStringWidth(message) > maxWidth
            ? this.fontRendererObj.trimStringToWidth(message, maxWidth - this.fontRendererObj.getStringWidth("...")) + "..."
            : message;
        this.drawCenteredString(this.fontRendererObj, fitted, this.width / 2, top, color);
    }

    /**
     * Pick a helpful starting directory for the file picker: the current picture's folder if it exists,
     * otherwise the user's Pictures folder.
     *
     * Returns:
     *     String: An existing directory path, or null to let the OS decide.
     */
    private String findInitialDirectory()
    {
        String currentPath = this.mc.gameSettings.backgroundPicture;

        if (!currentPath.isEmpty())
        {
            try
            {
                Path imagePath = Path.of(currentPath);

                if (!imagePath.isAbsolute())
                {
                    imagePath = this.mc.mcDataDir.toPath().resolve(imagePath);
                }

                Path parentDirectory = imagePath.getParent();

                if (parentDirectory != null && Files.isDirectory(parentDirectory))
                {
                    return parentDirectory.toString();
                }
            }
            catch (InvalidPathException ignoredPath)
            {
                // Fall through to Pictures when the saved path is malformed.
            }
        }

        String userHome = System.getProperty("user.home");

        if (userHome != null)
        {
            Path picturesDirectory = Path.of(userHome, "Pictures");

            if (Files.isDirectory(picturesDirectory))
            {
                return picturesDirectory.toString();
            }
        }

        return null;
    }

    /**
     * Whether a filename ends with an image extension supported by ImageIO.
     *
     * Parameters:
     *     Mandatory:
     *         - fileName (String): File name without directory.
     * Returns:
     *     boolean: true when the extension is PNG, JPG, JPEG, BMP, or GIF.
     */
    private static boolean isSupportedImageName(String fileName)
    {
        String lowerName = fileName.toLowerCase(Locale.ROOT);

        for (String eachExtension : SUPPORTED_EXTENSIONS)
        {
            if (lowerName.endsWith(eachExtension))
            {
                return true;
            }
        }

        return false;
    }

    /**
     * Extract the final file name of a path for display, falling back to the raw string if invalid.
     *
     * Parameters:
     *     Mandatory:
     *         - pathString (String): Full or relative path.
     * Returns:
     *     String: The file name, e.g. "wallpaper.png".
     */
    private static String fileNameOf(String pathString)
    {
        try
        {
            Path fileName = Path.of(pathString).getFileName();
            return fileName != null ? fileName.toString() : pathString;
        }
        catch (InvalidPathException invalidPath)
        {
            return pathString;
        }
    }
}
