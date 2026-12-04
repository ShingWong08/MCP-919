package net.minecraft.client.gui;

import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityList;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.Achievement;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatList;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import net.minecraft.client.platform.Keyboard;
import net.minecraft.client.platform.Mouse;

public abstract class GuiScreen extends Gui implements GuiYesNoCallback
{
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Set<String> PROTOCOLS = Sets.newHashSet("http", "https");
    private static final Splitter NEWLINE_SPLITTER = Splitter.on('\n');
    /** 26.3 lays a dark texture over the blurred panorama, and a lighter one over the blurred world. */
    private static final ResourceLocation MENU_BACKGROUND = new ResourceLocation("textures/gui/menu_background.png");
    private static final ResourceLocation INWORLD_MENU_BACKGROUND = new ResourceLocation("textures/gui/inworld_menu_background.png");
    /**
     * The 1.8.9 panorama, which 26.3 lays out the same way: each face is the square at z = 1 turned onto its side
     * of the cube. The 26.3 client jar only has blank stand-ins for these pictures.
     */
    private static final PanoramaFace[] PANORAMA_FACES =
    {
        new PanoramaFace(new ResourceLocation("textures/gui/title/background/panorama_0.png"), 0.0F, 0.0F),
        new PanoramaFace(new ResourceLocation("textures/gui/title/background/panorama_1.png"), 90.0F, 0.0F),
        new PanoramaFace(new ResourceLocation("textures/gui/title/background/panorama_2.png"), 180.0F, 0.0F),
        new PanoramaFace(new ResourceLocation("textures/gui/title/background/panorama_3.png"), -90.0F, 0.0F),
        new PanoramaFace(new ResourceLocation("textures/gui/title/background/panorama_4.png"), 0.0F, 90.0F),
        new PanoramaFace(new ResourceLocation("textures/gui/title/background/panorama_5.png"), 0.0F, -90.0F)
    };
    /** 26.3 looks at the panorama through an 85 degree lens, tilted down 10 degrees. */
    private static final float PANORAMA_FIELD_OF_VIEW = 85.0F;
    private static final float PANORAMA_PITCH = 10.0F;
    /** 26.3 turns the panorama 0.1 degrees each tick of real time, so a full turn takes three minutes. */
    private static final long PANORAMA_TURN_MILLIS = 180000L;
    /** Cap huge photos so OpenGL upload never exceeds driver or memory limits. */
    private static final int MAX_BACKGROUND_SIZE = 8192;
    private static String loadedBackgroundPath;
    private static int customBackgroundTexture = -1;
    private static int customBackgroundWidth;
    private static int customBackgroundHeight;
    private static String customBackgroundError;
    protected Minecraft mc;
    protected RenderItem itemRender;
    public int width;
    public int height;
    protected List<GuiButton> buttonList = Lists.newArrayList();
    protected List<GuiLabel> labelList = Lists.newArrayList();
    public boolean allowUserInput;
    protected FontRenderer fontRendererObj;
    private GuiButton selectedButton;
    private int eventButton;
    private long lastMouseEvent;
    private int touchValue;
    private URI clickedLinkURI;

    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        for (int index = 0; index < this.buttonList.size(); index++)
        {
            this.buttonList.get(index).drawButton(this.mc, mouseX, mouseY);
        }

        for (int labelIndex = 0; labelIndex < this.labelList.size(); labelIndex++)
        {
            this.labelList.get(labelIndex).drawLabel(this.mc, mouseX, mouseY);
        }
    }

    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        if (keyCode == 1)
        {
            this.mc.displayGuiScreen(null);

            if (this.mc.currentScreen == null)
            {
                this.mc.setIngameFocus();
            }
        }
    }

    public static String getClipboardString()
    {
        try
        {
            Transferable contents = Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);

            if (contents != null && contents.isDataFlavorSupported(DataFlavor.stringFlavor))
            {
                return (String)contents.getTransferData(DataFlavor.stringFlavor);
            }
        }
        catch (Exception exception)
        {
        }

        return "";
    }

    public static void setClipboardString(String copyText)
    {
        if (!StringUtils.isEmpty(copyText))
        {
            try
            {
                StringSelection stringSelection = new StringSelection(copyText);
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(stringSelection, null);
            }
            catch (Exception exception)
            {
            }
        }
    }

    protected void renderToolTip(ItemStack stack, int x, int y)
    {
        List<String> tooltip = stack.getTooltip(this.mc.thePlayer, this.mc.gameSettings.advancedItemTooltips);

        for (int index = 0; index < tooltip.size(); index++)
        {
            if (index == 0)
            {
                tooltip.set(index, stack.getRarity().rarityColor + tooltip.get(index));
            }
            else
            {
                tooltip.set(index, EnumChatFormatting.GRAY + tooltip.get(index));
            }
        }

        this.drawHoveringText(tooltip, x, y);
    }

    protected void drawCreativeTabHoveringText(String tabName, int mouseX, int mouseY)
    {
        this.drawHoveringText(Arrays.asList(tabName), mouseX, mouseY);
    }

    protected void drawHoveringText(List<String> textLines, int x, int y)
    {
        if (!textLines.isEmpty())
        {
            GlStateManager.disableRescaleNormal();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            int maxLineWidth = 0;

            for (String text : textLines)
            {
                int stringWidth = this.fontRendererObj.getStringWidth(text);

                if (stringWidth > maxLineWidth)
                {
                    maxLineWidth = stringWidth;
                }
            }

            int tooltipX = x + 12;
            int tooltipY = y - 12;
            int tooltipWidth = maxLineWidth;
            int tooltipHeight = 8;

            if (textLines.size() > 1)
            {
                tooltipHeight += 2 + (textLines.size() - 1) * 10;
            }

            if (tooltipX + maxLineWidth > this.width)
            {
                tooltipX -= 28 + maxLineWidth;
            }

            if (tooltipY + tooltipHeight + 6 > this.height)
            {
                tooltipY = this.height - tooltipHeight - 6;
            }

            this.zLevel = 300.0F;
            this.itemRender.zLevel = 300.0F;
            int startColor = -267386864;
            this.drawGradientRect(tooltipX - 3, tooltipY - 4, tooltipX + tooltipWidth + 3, tooltipY - 3, startColor, startColor);
            this.drawGradientRect(tooltipX - 3, tooltipY + tooltipHeight + 3, tooltipX + tooltipWidth + 3, tooltipY + tooltipHeight + 4, startColor, startColor);
            this.drawGradientRect(tooltipX - 3, tooltipY - 3, tooltipX + tooltipWidth + 3, tooltipY + tooltipHeight + 3, startColor, startColor);
            this.drawGradientRect(tooltipX - 4, tooltipY - 3, tooltipX - 3, tooltipY + tooltipHeight + 3, startColor, startColor);
            this.drawGradientRect(tooltipX + tooltipWidth + 3, tooltipY - 3, tooltipX + tooltipWidth + 4, tooltipY + tooltipHeight + 3, startColor, startColor);
            int borderColorStart = 1347420415;
            int endColor = (borderColorStart & 16711422) >> 1 | borderColorStart & 0xFF000000;
            this.drawGradientRect(tooltipX - 3, tooltipY - 3 + 1, tooltipX - 3 + 1, tooltipY + tooltipHeight + 3 - 1, borderColorStart, endColor);
            this.drawGradientRect(tooltipX + tooltipWidth + 2, tooltipY - 3 + 1, tooltipX + tooltipWidth + 3, tooltipY + tooltipHeight + 3 - 1, borderColorStart, endColor);
            this.drawGradientRect(tooltipX - 3, tooltipY - 3, tooltipX + tooltipWidth + 3, tooltipY - 3 + 1, borderColorStart, borderColorStart);
            this.drawGradientRect(tooltipX - 3, tooltipY + tooltipHeight + 2, tooltipX + tooltipWidth + 3, tooltipY + tooltipHeight + 3, endColor, endColor);

            for (int index = 0; index < textLines.size(); index++)
            {
                String lineText = textLines.get(index);
                this.fontRendererObj.drawStringWithShadow(lineText, tooltipX, tooltipY, -1);

                if (index == 0)
                {
                    tooltipY += 2;
                }

                tooltipY += 10;
            }

            this.zLevel = 0.0F;
            this.itemRender.zLevel = 0.0F;
            GlStateManager.enableLighting();
            GlStateManager.enableDepth();
            RenderHelper.enableStandardItemLighting();
            GlStateManager.enableRescaleNormal();
        }
    }

    protected void handleComponentHover(IChatComponent component, int x, int y)
    {
        if (component != null && component.getChatStyle().getChatHoverEvent() != null)
        {
            HoverEvent chatHoverEvent = component.getChatStyle().getChatHoverEvent();

            if (chatHoverEvent.getAction() == HoverEvent.Action.SHOW_ITEM)
            {
                ItemStack itemStack = null;

                try
                {
                    NBTBase tag = JsonToNBT.getTagFromJson(chatHoverEvent.getValue().getUnformattedText());

                    if (tag instanceof NBTTagCompound)
                    {
                        itemStack = ItemStack.loadItemStackFromNBT((NBTTagCompound)tag);
                    }
                }
                catch (NBTException nbtException)
                {
                }

                if (itemStack != null)
                {
                    this.renderToolTip(itemStack, x, y);
                }
                else
                {
                    this.drawCreativeTabHoveringText(EnumChatFormatting.RED + "Invalid Item!", x, y);
                }
            }
            else if (chatHoverEvent.getAction() == HoverEvent.Action.SHOW_ENTITY)
            {
                if (this.mc.gameSettings.advancedItemTooltips)
                {
                    try
                    {
                        NBTBase entityTag = JsonToNBT.getTagFromJson(chatHoverEvent.getValue().getUnformattedText());

                        if (entityTag instanceof NBTTagCompound)
                        {
                            List<String> entityTooltipLines = Lists.newArrayList();
                            NBTTagCompound nbtTagCompound = (NBTTagCompound)entityTag;
                            entityTooltipLines.add(nbtTagCompound.getString("name"));

                            if (nbtTagCompound.hasKey("type", 8))
                            {
                                String string = nbtTagCompound.getString("type");
                                entityTooltipLines.add("Type: " + string + " (" + EntityList.getIDFromString(string) + ")");
                            }

                            entityTooltipLines.add(nbtTagCompound.getString("id"));
                            this.drawHoveringText(entityTooltipLines, x, y);
                        }
                        else
                        {
                            this.drawCreativeTabHoveringText(EnumChatFormatting.RED + "Invalid Entity!", x, y);
                        }
                    }
                    catch (NBTException entityParseException)
                    {
                        this.drawCreativeTabHoveringText(EnumChatFormatting.RED + "Invalid Entity!", x, y);
                    }
                }
            }
            else if (chatHoverEvent.getAction() == HoverEvent.Action.SHOW_TEXT)
            {
                this.drawHoveringText(NEWLINE_SPLITTER.splitToList(chatHoverEvent.getValue().getFormattedText()), x, y);
            }
            else if (chatHoverEvent.getAction() == HoverEvent.Action.SHOW_ACHIEVEMENT)
            {
                StatBase oneShotStat = StatList.getOneShotStat(chatHoverEvent.getValue().getUnformattedText());

                if (oneShotStat != null)
                {
                    IChatComponent statName = oneShotStat.getStatName();
                    IChatComponent chatComponent = new ChatComponentTranslation("stats.tooltip.type." + (oneShotStat.isAchievement() ? "achievement" : "statistic"));
                    chatComponent.getChatStyle().setItalic(true);
                    String str = oneShotStat instanceof Achievement ? ((Achievement)oneShotStat).getDescription() : null;
                    List<String> list = Lists.newArrayList(statName.getFormattedText(), chatComponent.getFormattedText());

                    if (str != null)
                    {
                        list.addAll(this.fontRendererObj.listFormattedStringToWidth(str, 150));
                    }

                    this.drawHoveringText(list, x, y);
                }
                else
                {
                    this.drawCreativeTabHoveringText(EnumChatFormatting.RED + "Invalid statistic/achievement!", x, y);
                }
            }

            GlStateManager.disableLighting();
        }
    }

    protected void setText(String newChatText, boolean shouldOverwrite)
    {
    }

    protected boolean handleComponentClick(IChatComponent component)
    {
        if (component == null)
        {
            return false;
        }

        ClickEvent chatClickEvent = component.getChatStyle().getChatClickEvent();

        if (isShiftKeyDown())
        {
            if (component.getChatStyle().getInsertion() != null)
            {
                this.setText(component.getChatStyle().getInsertion(), false);
            }
        }
        else if (chatClickEvent != null)
        {
            if (chatClickEvent.getAction() == ClickEvent.Action.OPEN_URL)
            {
                if (!this.mc.gameSettings.chatLinks)
                {
                    return false;
                }

                try
                {
                    URI uri = new URI(chatClickEvent.getValue());
                    String scheme = uri.getScheme();

                    if (scheme == null)
                    {
                        throw new URISyntaxException(chatClickEvent.getValue(), "Missing protocol");
                    }

                    if (!PROTOCOLS.contains(scheme.toLowerCase()))
                    {
                        throw new URISyntaxException(chatClickEvent.getValue(), "Unsupported protocol: " + scheme.toLowerCase());
                    }

                    if (this.mc.gameSettings.chatLinksPrompt)
                    {
                        this.clickedLinkURI = uri;
                        this.mc.displayGuiScreen(new GuiConfirmOpenLink(this, chatClickEvent.getValue(), 31102009, false));
                    }
                    else
                    {
                        this.openWebLink(uri);
                    }
                }
                catch (URISyntaxException uriSyntaxException)
                {
                    LOGGER.error("Can't open url for " + chatClickEvent, uriSyntaxException);
                }
            }
            else if (chatClickEvent.getAction() == ClickEvent.Action.OPEN_FILE)
            {
                URI fileUri = new File(chatClickEvent.getValue()).toURI();
                this.openWebLink(fileUri);
            }
            else if (chatClickEvent.getAction() == ClickEvent.Action.SUGGEST_COMMAND)
            {
                this.setText(chatClickEvent.getValue(), true);
            }
            else if (chatClickEvent.getAction() == ClickEvent.Action.RUN_COMMAND)
            {
                this.sendChatMessage(chatClickEvent.getValue(), false);
            }
            else
            {
                LOGGER.error("Don't know how to handle " + chatClickEvent);
            }

            return true;
        }

        return false;
    }

    public void sendChatMessage(String msg)
    {
        this.sendChatMessage(msg, true);
    }

    public void sendChatMessage(String msg, boolean addToChat)
    {
        if (addToChat)
        {
            this.mc.ingameGUI.getChatGUI().addToSentMessages(msg);
        }

        this.mc.thePlayer.sendChatMessage(msg);
    }

    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        if (mouseButton == 0)
        {
            for (int index = 0; index < this.buttonList.size(); index++)
            {
                GuiButton guiButton = this.buttonList.get(index);

                if (guiButton.mousePressed(this.mc, mouseX, mouseY))
                {
                    this.selectedButton = guiButton;
                    guiButton.playPressSound(this.mc.getSoundHandler());
                    this.actionPerformed(guiButton);
                }
            }
        }
    }

    protected void mouseReleased(int mouseX, int mouseY, int state)
    {
        if (this.selectedButton != null && state == 0)
        {
            this.selectedButton.mouseReleased(mouseX, mouseY);
            this.selectedButton = null;
        }
    }

    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick)
    {
    }

    protected void actionPerformed(GuiButton button) throws IOException
    {
    }

    public void setWorldAndResolution(Minecraft mc, int width, int height)
    {
        GuiNumericField.commitAndClearFocus();
        this.mc = mc;
        this.itemRender = mc.getRenderItem();
        this.fontRendererObj = mc.fontRendererObj;
        this.width = width;
        this.height = height;
        this.buttonList.clear();
        this.initGui();
    }

    public void setGuiSize(int w, int h)
    {
        this.width = w;
        this.height = h;
    }

    public void initGui()
    {
    }

    public void handleInput() throws IOException
    {
        if (Mouse.isCreated())
        {
            while (Mouse.next())
            {
                this.handleMouseInput();
            }
        }

        if (Keyboard.isCreated())
        {
            while (Keyboard.next())
            {
                this.handleKeyboardInput();
            }
        }
    }

    public void handleMouseInput() throws IOException
    {
        int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        int eventButton = Mouse.getEventButton();

        if (Mouse.getEventButtonState())
        {
            if (this.mc.gameSettings.touchscreen && this.touchValue++ > 0)
            {
                return;
            }

            if (GuiNumericField.handleMouseDown(mouseX, mouseY, eventButton))
            {
                return;
            }

            this.eventButton = eventButton;
            this.lastMouseEvent = Minecraft.getSystemTime();
            this.mouseClicked(mouseX, mouseY, this.eventButton);
        }
        else if (eventButton != -1)
        {
            if (this.mc.gameSettings.touchscreen && --this.touchValue > 0)
            {
                return;
            }

            this.eventButton = -1;
            this.mouseReleased(mouseX, mouseY, eventButton);
        }
        else if (this.eventButton != -1 && this.lastMouseEvent > 0L)
        {
            long timeSinceLastClick = Minecraft.getSystemTime() - this.lastMouseEvent;
            this.mouseClickMove(mouseX, mouseY, this.eventButton, timeSinceLastClick);
        }
    }

    public void handleKeyboardInput() throws IOException
    {
        if (Keyboard.getEventKeyState())
        {
            if (GuiNumericField.handleKeyTyped(Keyboard.getEventCharacter(), Keyboard.getEventKey()))
            {
                return;
            }

            this.keyTyped(Keyboard.getEventCharacter(), Keyboard.getEventKey());
        }

        this.mc.dispatchKeypresses();
    }

    public void updateScreen()
    {
    }

    public void onGuiClosed()
    {
    }

    /**
     * Draw the 26.3 background of a menu: out of a world the turning panorama goes under the blur, in a world the
     * world itself does.
     */
    public void drawDefaultBackground()
    {
        if (this.mc.theWorld == null)
        {
            drawPanorama(this.mc);
        }

        drawMenuBackground(this.mc, this.width, this.height);
    }

    /**
     * Draw the dark gradient that 26.3 keeps behind containers and signs, which leaves the world sharp.
     */
    public void drawTransparentBackground()
    {
        this.drawGradientRect(0, 0, this.width, this.height, -1072689136, -804253680);
    }

    /**
     * Blur what is drawn so far and lay the 26.3 menu texture over the whole screen: the darker one out of a world,
     * the lighter one in a world, so the blurred world shows through.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game, for its blur and its world.
     *         - width (int): Screen width in GUI pixels.
     *         - height (int): Screen height in GUI pixels.
     */
    public static void drawMenuBackground(Minecraft mc, int width, int height)
    {
        mc.entityRenderer.blurMenuBackground();
        drawTexture(mc.theWorld == null ? MENU_BACKGROUND : INWORLD_MENU_BACKGROUND, 0, 0, 0, 0, width, height, 32, 32);
    }

    /**
     * Draw the title background over the whole screen: the player's chosen static background picture
     * when one is set, or the 26.3 turning panorama cube otherwise.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game, for its settings, textures and window size.
     */
    public static void drawPanorama(Minecraft mc)
    {
        ensureCustomBackgroundLoaded(mc);

        if (customBackgroundTexture != -1)
        {
            drawStaticBackground(mc);
            return;
        }

        float spin = (Minecraft.getSystemTime() % PANORAMA_TURN_MILLIS) * 360.0F / PANORAMA_TURN_MILLIS;
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer worldRenderer = tessellator.getWorldRenderer();
        GlStateManager.matrixMode(5889);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.perspective(PANORAMA_FIELD_OF_VIEW, (float)mc.displayWidth / mc.displayHeight, 0.05F, 10.0F);
        GlStateManager.matrixMode(5888);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.rotate(180.0F + PANORAMA_PITCH, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(-spin, 0.0F, 1.0F, 0.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);

        for (PanoramaFace eachFace : PANORAMA_FACES)
        {
            GlStateManager.pushMatrix();
            GlStateManager.rotate(eachFace.turnAboutY(), 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(eachFace.turnAboutX(), 1.0F, 0.0F, 0.0F);
            mc.getTextureManager().bindTexture(eachFace.texture());
            // Smooth the small 1.8.9 faces, and keep each edge from blending with the opposite edge of its face.
            mc.getTextureManager().getTexture(eachFace.texture()).setBlurMipmap(true, false);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
            worldRenderer.pos(-1.0, -1.0, 1.0).tex(0.0, 0.0).endVertex();
            worldRenderer.pos(1.0, -1.0, 1.0).tex(1.0, 0.0).endVertex();
            worldRenderer.pos(1.0, 1.0, 1.0).tex(1.0, 1.0).endVertex();
            worldRenderer.pos(-1.0, 1.0, 1.0).tex(0.0, 1.0).endVertex();
            tessellator.draw();
            GlStateManager.popMatrix();
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.matrixMode(5889);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
    }

    /**
     * Load a custom static background picture from disk and upload it to OpenGL. Leaves any currently
     * loaded picture untouched when the new file cannot be read.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game, used to resolve relative paths against mcDataDir.
     *         - pathString (String): Path to a PNG, JPG, BMP, or GIF file.
     * Returns:
     *     String: null on success, or a short error message explaining why loading failed.
     */
    static String loadCustomBackground(Minecraft mc, String pathString)
    {
        try
        {
            BufferedImage image = readBackgroundImage(mc, pathString);
            uploadCustomBackground(image, pathString);
            return null;
        }
        catch (IOException | InvalidPathException loadException)
        {
            LOGGER.warn("Could not load background picture {}", pathString, loadException);
            return loadException.getMessage();
        }
    }

    /**
     * Drop the custom background texture so the title screen returns to the default panorama.
     */
    static void clearCustomBackground()
    {
        deleteCustomBackgroundTexture();
        loadedBackgroundPath = "";
        customBackgroundError = null;
    }

    /**
     * Error from the last automatic load of the configured background picture, if it failed.
     *
     * Returns:
     *     String: A short error message, or null when no error occurred.
     */
    static String getCustomBackgroundError()
    {
        return customBackgroundError;
    }

    /**
     * Synchronize the uploaded background texture with GameSettings.backgroundPicture once per path
     * change so frames never touch disk repeatedly.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game, for its settings and data directory.
     */
    private static void ensureCustomBackgroundLoaded(Minecraft mc)
    {
        String configuredPath = mc.gameSettings.backgroundPicture == null ? "" : mc.gameSettings.backgroundPicture;

        if (configuredPath.equals(loadedBackgroundPath))
        {
            return;
        }

        if (configuredPath.isEmpty())
        {
            clearCustomBackground();
            return;
        }

        deleteCustomBackgroundTexture();
        loadedBackgroundPath = configuredPath;
        customBackgroundError = loadCustomBackground(mc, configuredPath);
    }

    /**
     * Decode an image file and scale it down only when it exceeds the OpenGL texture size limit.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game, used to resolve relative paths.
     *         - pathString (String): Path to the image file.
     * Returns:
     *     BufferedImage: The decoded image, ready to upload.
     * Raises:
     *     IOException: The file is missing, unreadable, or not a supported image format.
     */
    private static BufferedImage readBackgroundImage(Minecraft mc, String pathString) throws IOException
    {
        Path imagePath = Path.of(pathString);

        if (!imagePath.isAbsolute())
        {
            imagePath = mc.mcDataDir.toPath().resolve(imagePath);
        }

        if (!Files.isRegularFile(imagePath))
        {
            throw new IOException("File not found");
        }

        BufferedImage image;

        try (InputStream stream = Files.newInputStream(imagePath))
        {
            image = TextureUtil.readBufferedImage(stream);
        }

        if (image == null)
        {
            throw new IOException("Unsupported image format (use PNG, JPG, BMP, or GIF)");
        }

        int maxSize = Math.min(GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE), MAX_BACKGROUND_SIZE);

        if (image.getWidth() > maxSize || image.getHeight() > maxSize)
        {
            image = scaleToFit(image, maxSize);
        }

        return image;
    }

    /**
     * Replace the cached custom background texture with a newly uploaded OpenGL texture.
     *
     * Parameters:
     *     Mandatory:
     *         - image (BufferedImage): The image to upload.
     *         - pathString (String): The path this image came from.
     */
    private static void uploadCustomBackground(BufferedImage image, String pathString)
    {
        int textureId = TextureUtil.glGenTextures();
        TextureUtil.uploadTextureImageAllocate(textureId, image, true, true);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        deleteCustomBackgroundTexture();
        customBackgroundTexture = textureId;
        customBackgroundWidth = image.getWidth();
        customBackgroundHeight = image.getHeight();
        loadedBackgroundPath = pathString;
        customBackgroundError = null;
    }

    /**
     * Free the custom background's OpenGL texture when one is loaded.
     */
    private static void deleteCustomBackgroundTexture()
    {
        if (customBackgroundTexture != -1)
        {
            TextureUtil.deleteTexture(customBackgroundTexture);
            customBackgroundTexture = -1;
            customBackgroundWidth = 0;
            customBackgroundHeight = 0;
        }
    }

    /**
     * Scale an image down proportionally so neither dimension exceeds maxSize.
     *
     * Parameters:
     *     Mandatory:
     *         - image (BufferedImage): Source image larger than maxSize.
     *         - maxSize (int): Maximum width and height in pixels.
     * Returns:
     *     BufferedImage: A scaled TYPE_INT_ARGB copy.
     */
    private static BufferedImage scaleToFit(BufferedImage image, int maxSize)
    {
        double scale = Math.min((double)maxSize / image.getWidth(), (double)maxSize / image.getHeight());
        int targetWidth = Math.max(1, (int)Math.round(image.getWidth() * scale));
        int targetHeight = Math.max(1, (int)Math.round(image.getHeight() * scale));
        BufferedImage scaled = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(image, 0, 0, targetWidth, targetHeight, null);
        graphics.dispose();
        return scaled;
    }

    /**
     * Draw the custom background picture across the entire window, center-cropped to cover the
     * window's aspect ratio without stretching or black bars.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game, for the current display dimensions.
     */
    private static void drawStaticBackground(Minecraft mc)
    {
        double screenAspect = (double)Math.max(1, mc.displayWidth) / Math.max(1, mc.displayHeight);
        double imageAspect = (double)customBackgroundWidth / customBackgroundHeight;
        double minU = 0.0;
        double maxU = 1.0;
        double minV = 0.0;
        double maxV = 1.0;

        if (screenAspect > imageAspect)
        {
            double crop = (1.0 - imageAspect / screenAspect) * 0.5;
            minV = crop;
            maxV = 1.0 - crop;
        }
        else if (screenAspect < imageAspect)
        {
            double crop = (1.0 - screenAspect / imageAspect) * 0.5;
            minU = crop;
            maxU = 1.0 - crop;
        }

        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer worldRenderer = tessellator.getWorldRenderer();
        GlStateManager.matrixMode(5889);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.matrixMode(5888);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.depthMask(false);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(customBackgroundTexture);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX);
        worldRenderer.pos(-1.0, -1.0, 0.0).tex(minU, maxV).endVertex();
        worldRenderer.pos(1.0, -1.0, 0.0).tex(maxU, maxV).endVertex();
        worldRenderer.pos(1.0, 1.0, 0.0).tex(maxU, minV).endVertex();
        worldRenderer.pos(-1.0, 1.0, 0.0).tex(minU, minV).endVertex();
        tessellator.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.matrixMode(5889);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
    }

    public boolean doesGuiPauseGame()
    {
        return true;
    }

    @Override
    public void confirmClicked(boolean result, int id)
    {
        if (id == 31102009)
        {
            if (result)
            {
                this.openWebLink(this.clickedLinkURI);
            }

            this.clickedLinkURI = null;
            this.mc.displayGuiScreen(this);
        }
    }

    private void openWebLink(URI url)
    {
        try
        {
            Class<?> oclass = Class.forName("java.awt.Desktop");
            Object object = oclass.getMethod("getDesktop").invoke(null);
            oclass.getMethod("browse", URI.class).invoke(object, url);
        }
        catch (Throwable throwable)
        {
            LOGGER.error("Couldn't open link", throwable);
        }
    }

    public static boolean isCtrlKeyDown()
    {
        return Minecraft.isRunningOnMac ? Keyboard.isKeyDown(219) || Keyboard.isKeyDown(220) : Keyboard.isKeyDown(29) || Keyboard.isKeyDown(157);
    }

    public static boolean isShiftKeyDown()
    {
        return Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54);
    }

    public static boolean isAltKeyDown()
    {
        return Keyboard.isKeyDown(56) || Keyboard.isKeyDown(184);
    }

    public static boolean isKeyComboCtrlX(int keyID)
    {
        return keyID == 45 && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public static boolean isKeyComboCtrlV(int keyID)
    {
        return keyID == 47 && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public static boolean isKeyComboCtrlC(int keyID)
    {
        return keyID == 46 && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public static boolean isKeyComboCtrlA(int keyID)
    {
        return keyID == 30 && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public void onResize(Minecraft mcIn, int w, int h)
    {
        this.setWorldAndResolution(mcIn, w, h);
    }

    /**
     * One face of the panorama cube: its picture, and the turns that move the square at z = 1 onto its side.
     *
     * Parameters:
     *     Mandatory:
     *         - texture (ResourceLocation): The picture on this face.
     *         - turnAboutY (float): Degrees about the vertical axis, for the four sides.
     *         - turnAboutX (float): Degrees about the x axis, for the top and bottom.
     */
    private record PanoramaFace(ResourceLocation texture, float turnAboutY, float turnAboutX)
    {
    }
}
