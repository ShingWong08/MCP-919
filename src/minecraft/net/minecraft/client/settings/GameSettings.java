package net.minecraft.client.settings;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.network.play.client.C15PacketClientSettings;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.client.platform.Keyboard;
import net.minecraft.client.platform.Mouse;
import net.minecraft.client.platform.Display;

public class GameSettings
{
    private static final Logger logger = LogManager.getLogger();
    private static final Gson gson = new Gson();
    private static final ParameterizedType typeListString = new ParameterizedType()
    {
        @Override
        public Type[] getActualTypeArguments()
        {
            return new Type[] {String.class};
        }
        @Override
        public Type getRawType()
        {
            return List.class;
        }
        @Override
        public Type getOwnerType()
        {
            return null;
        }
    };
    private static final String[] GUISCALES = new String[]
    {
        "options.guiScale.auto", "options.guiScale.small", "options.guiScale.normal", "options.guiScale.large"
    };
    private static final String[] PARTICLES = new String[] {"options.particles.all", "options.particles.decreased", "options.particles.minimal"};
    private static final String[] AMBIENT_OCCLUSIONS = new String[] {"options.ao.off", "options.ao.min", "options.ao.max"};
    private static final String[] CLOUDS_TYPES = new String[] {"options.off", "options.graphics.fast", "options.graphics.fancy"};
    public float mouseSensitivity = 0.5F;
    public boolean invertMouse;
    public int renderDistanceChunks = -1;
    public boolean viewBobbing = true;
    public boolean anaglyph;
    public boolean fboEnable = true;
    public int limitFramerate = 120;
    public int clouds = 2;
    public boolean fancyGraphics = true;
    public int ambientOcclusion = 2;
    public List<String> resourcePacks = Lists.newArrayList();
    public List<String> incompatibleResourcePacks = Lists.newArrayList();
    public EntityPlayer.EnumChatVisibility chatVisibility = EntityPlayer.EnumChatVisibility.FULL;
    public boolean chatColours = true;
    public boolean chatLinks = true;
    public boolean chatLinksPrompt = true;
    public float chatOpacity = 1.0F;
    public boolean snooperEnabled = true;
    public boolean fullScreen;
    public boolean enableVsync = true;
    public boolean useVbo = false;
    public boolean allowBlockAlternatives = true;
    public boolean reducedDebugInfo = false;
    public boolean hideServerAddress;
    public boolean advancedItemTooltips;
    public boolean pauseOnLostFocus = true;
    private final Set<EnumPlayerModelParts> setModelParts = Sets.newHashSet(EnumPlayerModelParts.values());
    public boolean touchscreen;
    public int overrideWidth;
    public int overrideHeight;
    public boolean heldItemTooltips = true;
    public float chatScale = 1.0F;
    public float chatWidth = 1.0F;
    public float chatHeightUnfocused = 0.44366196F;
    public float chatHeightFocused = 1.0F;
    public boolean showInventoryAchievementHint = true;
    public int mipmapLevels = 4;
    private Map<SoundCategory, Float> mapSoundLevels = Maps.newEnumMap(SoundCategory.class);
    public boolean useNativeTransport = true;
    public boolean entityShadows = true;
    public KeyBinding keyBindForward = new KeyBinding("key.forward", 17, "key.categories.movement");
    public KeyBinding keyBindLeft = new KeyBinding("key.left", 30, "key.categories.movement");
    public KeyBinding keyBindBack = new KeyBinding("key.back", 31, "key.categories.movement");
    public KeyBinding keyBindRight = new KeyBinding("key.right", 32, "key.categories.movement");
    public KeyBinding keyBindJump = new KeyBinding("key.jump", 57, "key.categories.movement");
    public KeyBinding keyBindSneak = new KeyBinding("key.sneak", 42, "key.categories.movement");
    public KeyBinding keyBindSprint = new KeyBinding("key.sprint", 29, "key.categories.movement");
    public KeyBinding keyBindInventory = new KeyBinding("key.inventory", 18, "key.categories.inventory");
    public KeyBinding keyBindUseItem = new KeyBinding("key.use", -99, "key.categories.gameplay");
    public KeyBinding keyBindDrop = new KeyBinding("key.drop", 16, "key.categories.gameplay");
    public KeyBinding keyBindAttack = new KeyBinding("key.attack", -100, "key.categories.gameplay");
    public KeyBinding keyBindPickBlock = new KeyBinding("key.pickItem", -98, "key.categories.gameplay");
    public KeyBinding keyBindChat = new KeyBinding("key.chat", 20, "key.categories.multiplayer");
    public KeyBinding keyBindPlayerList = new KeyBinding("key.playerlist", 15, "key.categories.multiplayer");
    public KeyBinding keyBindCommand = new KeyBinding("key.command", 53, "key.categories.multiplayer");
    public KeyBinding keyBindScreenshot = new KeyBinding("key.screenshot", 60, "key.categories.misc");
    public KeyBinding keyBindTogglePerspective = new KeyBinding("key.togglePerspective", 63, "key.categories.misc");
    public KeyBinding keyBindSmoothCamera = new KeyBinding("key.smoothCamera", 0, "key.categories.misc");
    public KeyBinding keyBindFullscreen = new KeyBinding("key.fullscreen", 87, "key.categories.misc");
    public KeyBinding keyBindSpectatorOutlines = new KeyBinding("key.spectatorOutlines", 0, "key.categories.misc");
    public KeyBinding[] keyBindsHotbar = new KeyBinding[]
    {
        new KeyBinding("key.hotbar.1", 2, "key.categories.inventory"),
        new KeyBinding("key.hotbar.2", 3, "key.categories.inventory"),
        new KeyBinding("key.hotbar.3", 4, "key.categories.inventory"),
        new KeyBinding("key.hotbar.4", 5, "key.categories.inventory"),
        new KeyBinding("key.hotbar.5", 6, "key.categories.inventory"),
        new KeyBinding("key.hotbar.6", 7, "key.categories.inventory"),
        new KeyBinding("key.hotbar.7", 8, "key.categories.inventory"),
        new KeyBinding("key.hotbar.8", 9, "key.categories.inventory"),
        new KeyBinding("key.hotbar.9", 10, "key.categories.inventory")
    };
    public KeyBinding[] keyBindings = ArrayUtils.addAll(
                                            new KeyBinding[]
                                            {
                                                this.keyBindAttack,
                                                this.keyBindUseItem,
                                                this.keyBindForward,
                                                this.keyBindLeft,
                                                this.keyBindBack,
                                                this.keyBindRight,
                                                this.keyBindJump,
                                                this.keyBindSneak,
                                                this.keyBindSprint,
                                                this.keyBindDrop,
                                                this.keyBindInventory,
                                                this.keyBindChat,
                                                this.keyBindPlayerList,
                                                this.keyBindPickBlock,
                                                this.keyBindCommand,
                                                this.keyBindScreenshot,
                                                this.keyBindTogglePerspective,
                                                this.keyBindSmoothCamera,
                                                this.keyBindFullscreen,
                                                this.keyBindSpectatorOutlines
                                            },
                                            this.keyBindsHotbar
                                        );
    protected Minecraft mc;
    private File optionsFile;
    public EnumDifficulty difficulty = EnumDifficulty.NORMAL;
    public boolean hideGUI;
    public int thirdPersonView;
    public boolean showDebugInfo;
    public boolean showDebugProfilerChart;
    public boolean showLagometer;
    public String lastServer = "";
    /** Path to a static image drawn in place of the title panorama; empty uses the default panorama. */
    public String backgroundPicture = "";
    public boolean smoothCamera;
    public boolean debugCamEnable;
    public float fovSetting = 70.0F;
    public float gammaSetting;
    public float saturation;
    public int guiScale;
    public int particleSetting;
    public String language = "en_US";
    public boolean forceUnicodeFont = false;

    public GameSettings(Minecraft mcIn, File optionsFileIn)
    {
        this.mc = mcIn;
        this.optionsFile = new File(optionsFileIn, "options.txt");

        if (mcIn.isJava64bit() && Runtime.getRuntime().maxMemory() >= 1000000000L)
        {
            GameSettings.Options.RENDER_DISTANCE.setValueMax(32.0F);
        }
        else
        {
            GameSettings.Options.RENDER_DISTANCE.setValueMax(16.0F);
        }

        this.renderDistanceChunks = mcIn.isJava64bit() ? 12 : 8;
        this.loadOptions();
    }

    public GameSettings()
    {
    }

    public static String getKeyDisplayString(int key)
    {
        if (key < 0)
        {
            return I18n.format("key.mouseButton", key + 101);
        }
        else
        {
            return key < 256 ? Keyboard.getKeyName(key) : String.format("%c", (char)(key - 256)).toUpperCase();
        }
    }

    public static boolean isKeyDown(KeyBinding key)
    {
        if (key.getKeyCode() == 0)
        {
            return false;
        }
        else
        {
            return key.getKeyCode() < 0 ? Mouse.isButtonDown(key.getKeyCode() + 100) : Keyboard.isKeyDown(key.getKeyCode());
        }
    }

    public void setOptionKeyBinding(KeyBinding key, int keyCode)
    {
        key.setKeyCode(keyCode);
        this.saveOptions();
    }

    public void setOptionFloatValue(GameSettings.Options settingsOption, float value)
    {
        if (settingsOption == GameSettings.Options.SENSITIVITY)
        {
            this.mouseSensitivity = value;
        }

        if (settingsOption == GameSettings.Options.FOV)
        {
            this.fovSetting = value;
        }

        if (settingsOption == GameSettings.Options.GAMMA)
        {
            this.gammaSetting = value;
        }

        if (settingsOption == GameSettings.Options.FRAMERATE_LIMIT)
        {
            this.limitFramerate = (int)value;
        }

        if (settingsOption == GameSettings.Options.CHAT_OPACITY)
        {
            this.chatOpacity = value;
            this.mc.ingameGUI.getChatGUI().refreshChat();
        }

        if (settingsOption == GameSettings.Options.CHAT_HEIGHT_FOCUSED)
        {
            this.chatHeightFocused = value;
            this.mc.ingameGUI.getChatGUI().refreshChat();
        }

        if (settingsOption == GameSettings.Options.CHAT_HEIGHT_UNFOCUSED)
        {
            this.chatHeightUnfocused = value;
            this.mc.ingameGUI.getChatGUI().refreshChat();
        }

        if (settingsOption == GameSettings.Options.CHAT_WIDTH)
        {
            this.chatWidth = value;
            this.mc.ingameGUI.getChatGUI().refreshChat();
        }

        if (settingsOption == GameSettings.Options.CHAT_SCALE)
        {
            this.chatScale = value;
            this.mc.ingameGUI.getChatGUI().refreshChat();
        }

        if (settingsOption == GameSettings.Options.MIPMAP_LEVELS)
        {
            int mipmapLevels = this.mipmapLevels;
            this.mipmapLevels = (int)value;

            if (mipmapLevels != value)
            {
                this.mc.getTextureMapBlocks().setMipmapLevels(this.mipmapLevels);
                this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
                this.mc.getTextureMapBlocks().setBlurMipmapDirect(false, this.mipmapLevels > 0);
                this.mc.scheduleResourcesRefresh();
            }
        }

        if (settingsOption == GameSettings.Options.BLOCK_ALTERNATIVES)
        {
            this.allowBlockAlternatives = !this.allowBlockAlternatives;
            this.mc.renderGlobal.loadRenderers();
        }

        if (settingsOption == GameSettings.Options.RENDER_DISTANCE)
        {
            this.renderDistanceChunks = (int)value;
            this.mc.renderGlobal.setDisplayListEntitiesDirty();
        }
    }

    public void setOptionValue(GameSettings.Options settingsOption, int value)
    {
        if (settingsOption == GameSettings.Options.INVERT_MOUSE)
        {
            this.invertMouse = !this.invertMouse;
        }

        if (settingsOption == GameSettings.Options.GUI_SCALE)
        {
            this.guiScale = this.guiScale + value & 3;
        }

        if (settingsOption == GameSettings.Options.PARTICLES)
        {
            this.particleSetting = (this.particleSetting + value) % 3;
        }

        if (settingsOption == GameSettings.Options.VIEW_BOBBING)
        {
            this.viewBobbing = !this.viewBobbing;
        }

        if (settingsOption == GameSettings.Options.RENDER_CLOUDS)
        {
            this.clouds = (this.clouds + value) % 3;
        }

        if (settingsOption == GameSettings.Options.FORCE_UNICODE_FONT)
        {
            this.forceUnicodeFont = !this.forceUnicodeFont;
            this.mc.fontRendererObj.setUnicodeFlag(this.mc.getLanguageManager().isCurrentLocaleUnicode() || this.forceUnicodeFont);
        }

        if (settingsOption == GameSettings.Options.FBO_ENABLE)
        {
            this.fboEnable = !this.fboEnable;
        }

        if (settingsOption == GameSettings.Options.ANAGLYPH)
        {
            this.anaglyph = !this.anaglyph;
            this.mc.refreshResources();
        }

        if (settingsOption == GameSettings.Options.GRAPHICS)
        {
            this.fancyGraphics = !this.fancyGraphics;
            this.mc.renderGlobal.loadRenderers();
        }

        if (settingsOption == GameSettings.Options.AMBIENT_OCCLUSION)
        {
            this.ambientOcclusion = (this.ambientOcclusion + value) % 3;
            this.mc.renderGlobal.loadRenderers();
        }

        if (settingsOption == GameSettings.Options.CHAT_VISIBILITY)
        {
            this.chatVisibility = EntityPlayer.EnumChatVisibility.getEnumChatVisibility((this.chatVisibility.getChatVisibility() + value) % 3);
        }

        if (settingsOption == GameSettings.Options.CHAT_COLOR)
        {
            this.chatColours = !this.chatColours;
        }

        if (settingsOption == GameSettings.Options.CHAT_LINKS)
        {
            this.chatLinks = !this.chatLinks;
        }

        if (settingsOption == GameSettings.Options.CHAT_LINKS_PROMPT)
        {
            this.chatLinksPrompt = !this.chatLinksPrompt;
        }

        if (settingsOption == GameSettings.Options.SNOOPER_ENABLED)
        {
            this.snooperEnabled = !this.snooperEnabled;
        }

        if (settingsOption == GameSettings.Options.TOUCHSCREEN)
        {
            this.touchscreen = !this.touchscreen;
        }

        if (settingsOption == GameSettings.Options.USE_FULLSCREEN)
        {
            this.fullScreen = !this.fullScreen;

            if (this.mc.isFullScreen() != this.fullScreen)
            {
                this.mc.toggleFullscreen();
            }
        }

        if (settingsOption == GameSettings.Options.ENABLE_VSYNC)
        {
            this.enableVsync = !this.enableVsync;
            Display.setVSyncEnabled(this.enableVsync);
        }

        if (settingsOption == GameSettings.Options.USE_VBO)
        {
            this.useVbo = !this.useVbo;
            this.mc.renderGlobal.loadRenderers();
        }

        if (settingsOption == GameSettings.Options.BLOCK_ALTERNATIVES)
        {
            this.allowBlockAlternatives = !this.allowBlockAlternatives;
            this.mc.renderGlobal.loadRenderers();
        }

        if (settingsOption == GameSettings.Options.REDUCED_DEBUG_INFO)
        {
            this.reducedDebugInfo = !this.reducedDebugInfo;
        }

        if (settingsOption == GameSettings.Options.ENTITY_SHADOWS)
        {
            this.entityShadows = !this.entityShadows;
        }

        this.saveOptions();
    }

    public float getOptionFloatValue(GameSettings.Options settingOption)
    {
        if (settingOption == GameSettings.Options.FOV)
        {
            return this.fovSetting;
        }
        else if (settingOption == GameSettings.Options.GAMMA)
        {
            return this.gammaSetting;
        }
        else if (settingOption == GameSettings.Options.SATURATION)
        {
            return this.saturation;
        }
        else if (settingOption == GameSettings.Options.SENSITIVITY)
        {
            return this.mouseSensitivity;
        }
        else if (settingOption == GameSettings.Options.CHAT_OPACITY)
        {
            return this.chatOpacity;
        }
        else if (settingOption == GameSettings.Options.CHAT_HEIGHT_FOCUSED)
        {
            return this.chatHeightFocused;
        }
        else if (settingOption == GameSettings.Options.CHAT_HEIGHT_UNFOCUSED)
        {
            return this.chatHeightUnfocused;
        }
        else if (settingOption == GameSettings.Options.CHAT_SCALE)
        {
            return this.chatScale;
        }
        else if (settingOption == GameSettings.Options.CHAT_WIDTH)
        {
            return this.chatWidth;
        }
        else if (settingOption == GameSettings.Options.FRAMERATE_LIMIT)
        {
            return this.limitFramerate;
        }
        else if (settingOption == GameSettings.Options.MIPMAP_LEVELS)
        {
            return this.mipmapLevels;
        }
        else if (settingOption == GameSettings.Options.RENDER_DISTANCE)
        {
            return this.renderDistanceChunks;
        }
        else
        {
            return 0.0F;
        }
    }

    public boolean getOptionOrdinalValue(GameSettings.Options settingOption)
    {
        switch (settingOption)
        {
            case INVERT_MOUSE:
                return this.invertMouse;

            case VIEW_BOBBING:
                return this.viewBobbing;

            case ANAGLYPH:
                return this.anaglyph;

            case FBO_ENABLE:
                return this.fboEnable;

            case CHAT_COLOR:
                return this.chatColours;

            case CHAT_LINKS:
                return this.chatLinks;

            case CHAT_LINKS_PROMPT:
                return this.chatLinksPrompt;

            case SNOOPER_ENABLED:
                return this.snooperEnabled;

            case USE_FULLSCREEN:
                return this.fullScreen;

            case ENABLE_VSYNC:
                return this.enableVsync;

            case USE_VBO:
                return this.useVbo;

            case TOUCHSCREEN:
                return this.touchscreen;

            case FORCE_UNICODE_FONT:
                return this.forceUnicodeFont;

            case BLOCK_ALTERNATIVES:
                return this.allowBlockAlternatives;

            case REDUCED_DEBUG_INFO:
                return this.reducedDebugInfo;

            case ENTITY_SHADOWS:
                return this.entityShadows;

            default:
                return false;
        }
    }

    private static String getTranslation(String[] strArray, int index)
    {
        if (index < 0 || index >= strArray.length)
        {
            index = 0;
        }

        return I18n.format(strArray[index]);
    }

    public String getKeyBinding(GameSettings.Options settingOption)
    {
        String string = I18n.format(settingOption.getEnumString()) + ": ";

        if (settingOption.getEnumFloat())
        {
            float optionFloatValue = this.getOptionFloatValue(settingOption);
            float scale = settingOption.normalizeValue(optionFloatValue);

            if (settingOption == GameSettings.Options.SENSITIVITY)
            {
                if (scale == 0.0F)
                {
                    return string + I18n.format("options.sensitivity.min");
                }
                else
                {
                    return scale == 1.0F ? string + I18n.format("options.sensitivity.max") : string + (int)(scale * 200.0F) + "%";
                }
            }
            else if (settingOption == GameSettings.Options.FOV)
            {
                if (optionFloatValue == 70.0F)
                {
                    return string + I18n.format("options.fov.min");
                }
                else
                {
                    return optionFloatValue == 110.0F ? string + I18n.format("options.fov.max") : string + (int)optionFloatValue;
                }
            }
            else
            {
                if (settingOption == GameSettings.Options.FRAMERATE_LIMIT)
                {
                    return optionFloatValue == settingOption.valueMax ? string + I18n.format("options.framerateLimit.max") : string + (int)optionFloatValue + " fps";
                }

                if (settingOption == GameSettings.Options.RENDER_CLOUDS)
                {
                    return optionFloatValue == settingOption.valueMin ? string + I18n.format("options.cloudHeight.min") : string + ((int)optionFloatValue + 128);
                }

                if (settingOption == GameSettings.Options.GAMMA)
                {
                    if (scale == 0.0F)
                    {
                        return string + I18n.format("options.gamma.min");
                    }
                    else
                    {
                        return scale == 1.0F ? string + I18n.format("options.gamma.max") : string + "+" + (int)(scale * 100.0F) + "%";
                    }
                }
                else if (settingOption == GameSettings.Options.SATURATION)
                {
                    return string + (int)(scale * 400.0F) + "%";
                }
                else if (settingOption == GameSettings.Options.CHAT_OPACITY)
                {
                    return string + (int)(scale * 90.0F + 10.0F) + "%";
                }
                else if (settingOption == GameSettings.Options.CHAT_HEIGHT_UNFOCUSED)
                {
                    return string + GuiNewChat.calculateChatboxHeight(scale) + "px";
                }
                else if (settingOption == GameSettings.Options.CHAT_HEIGHT_FOCUSED)
                {
                    return string + GuiNewChat.calculateChatboxHeight(scale) + "px";
                }
                else if (settingOption == GameSettings.Options.CHAT_WIDTH)
                {
                    return string + GuiNewChat.calculateChatboxWidth(scale) + "px";
                }
                else if (settingOption == GameSettings.Options.RENDER_DISTANCE)
                {
                    return string + (int)optionFloatValue + " chunks";
                }
                else if (settingOption == GameSettings.Options.MIPMAP_LEVELS)
                {
                    return optionFloatValue == 0.0F ? string + I18n.format("options.off") : string + (int)optionFloatValue;
                }
                else
                {
                    return scale == 0.0F ? string + I18n.format("options.off") : string + (int)(scale * 100.0F) + "%";
                }
            }
        }
        else
        {
            if (settingOption.getEnumBoolean())
            {
                boolean optionOrdinalValue = this.getOptionOrdinalValue(settingOption);
                return optionOrdinalValue ? string + I18n.format("options.on") : string + I18n.format("options.off");
            }

            if (settingOption == GameSettings.Options.GUI_SCALE)
            {
                return string + getTranslation(GUISCALES, this.guiScale);
            }

            if (settingOption == GameSettings.Options.CHAT_VISIBILITY)
            {
                return string + I18n.format(this.chatVisibility.getResourceKey());
            }

            if (settingOption == GameSettings.Options.PARTICLES)
            {
                return string + getTranslation(PARTICLES, this.particleSetting);
            }

            if (settingOption == GameSettings.Options.AMBIENT_OCCLUSION)
            {
                return string + getTranslation(AMBIENT_OCCLUSIONS, this.ambientOcclusion);
            }

            if (settingOption == GameSettings.Options.RENDER_CLOUDS)
            {
                return string + getTranslation(CLOUDS_TYPES, this.clouds);
            }

            if (settingOption == GameSettings.Options.GRAPHICS)
            {
                if (this.fancyGraphics)
                {
                    return string + I18n.format("options.graphics.fancy");
                }

                String fastGraphicsKey = "options.graphics.fast";
                return string + I18n.format("options.graphics.fast");
            }
            else
            {
                return string;
            }
        }
    }

    public void loadOptions()
    {
        try
        {
            if (!this.optionsFile.exists())
            {
                return;
            }

            BufferedReader bufferedReader = new BufferedReader(new FileReader(this.optionsFile));
            String string = "";
            this.mapSoundLevels.clear();

            while ((string = bufferedReader.readLine()) != null)
            {
                try
                {
                    String[] strings = string.split(":");

                    if (strings[0].equals("mouseSensitivity"))
                    {
                        this.mouseSensitivity = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("fov"))
                    {
                        this.fovSetting = this.parseFloat(strings[1]) * 40.0F + 70.0F;
                    }

                    if (strings[0].equals("gamma"))
                    {
                        this.gammaSetting = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("saturation"))
                    {
                        this.saturation = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("invertYMouse"))
                    {
                        this.invertMouse = strings[1].equals("true");
                    }

                    if (strings[0].equals("renderDistance"))
                    {
                        this.renderDistanceChunks = Integer.parseInt(strings[1]);
                    }

                    if (strings[0].equals("guiScale"))
                    {
                        this.guiScale = Integer.parseInt(strings[1]);
                    }

                    if (strings[0].equals("particles"))
                    {
                        this.particleSetting = Integer.parseInt(strings[1]);
                    }

                    if (strings[0].equals("bobView"))
                    {
                        this.viewBobbing = strings[1].equals("true");
                    }

                    if (strings[0].equals("anaglyph3d"))
                    {
                        this.anaglyph = strings[1].equals("true");
                    }

                    if (strings[0].equals("maxFps"))
                    {
                        this.limitFramerate = Integer.parseInt(strings[1]);
                    }

                    if (strings[0].equals("fboEnable"))
                    {
                        this.fboEnable = strings[1].equals("true");
                    }

                    if (strings[0].equals("difficulty"))
                    {
                        this.difficulty = EnumDifficulty.getDifficultyEnum(Integer.parseInt(strings[1]));
                    }

                    if (strings[0].equals("fancyGraphics"))
                    {
                        this.fancyGraphics = strings[1].equals("true");
                    }

                    if (strings[0].equals("ao"))
                    {
                        if (strings[1].equals("true"))
                        {
                            this.ambientOcclusion = 2;
                        }
                        else if (strings[1].equals("false"))
                        {
                            this.ambientOcclusion = 0;
                        }
                        else
                        {
                            this.ambientOcclusion = Integer.parseInt(strings[1]);
                        }
                    }

                    if (strings[0].equals("renderClouds"))
                    {
                        if (strings[1].equals("true"))
                        {
                            this.clouds = 2;
                        }
                        else if (strings[1].equals("false"))
                        {
                            this.clouds = 0;
                        }
                        else if (strings[1].equals("fast"))
                        {
                            this.clouds = 1;
                        }
                    }

                    if (strings[0].equals("resourcePacks"))
                    {
                        this.resourcePacks = gson.fromJson(string.substring(string.indexOf(58) + 1), typeListString);

                        if (this.resourcePacks == null)
                        {
                            this.resourcePacks = Lists.newArrayList();
                        }
                    }

                    if (strings[0].equals("incompatibleResourcePacks"))
                    {
                        this.incompatibleResourcePacks = gson.fromJson(string.substring(string.indexOf(58) + 1), typeListString);

                        if (this.incompatibleResourcePacks == null)
                        {
                            this.incompatibleResourcePacks = Lists.newArrayList();
                        }
                    }

                    if (strings[0].equals("lastServer") && strings.length >= 2)
                    {
                        this.lastServer = string.substring(string.indexOf(58) + 1);
                    }

                    if (strings[0].equals("backgroundPicture"))
                    {
                        int separatorIndex = string.indexOf(':');
                        this.backgroundPicture = separatorIndex >= 0 ? string.substring(separatorIndex + 1) : "";
                    }

                    if (strings[0].equals("lang") && strings.length >= 2)
                    {
                        this.language = strings[1];
                    }

                    if (strings[0].equals("chatVisibility"))
                    {
                        this.chatVisibility = EntityPlayer.EnumChatVisibility.getEnumChatVisibility(Integer.parseInt(strings[1]));
                    }

                    if (strings[0].equals("chatColors"))
                    {
                        this.chatColours = strings[1].equals("true");
                    }

                    if (strings[0].equals("chatLinks"))
                    {
                        this.chatLinks = strings[1].equals("true");
                    }

                    if (strings[0].equals("chatLinksPrompt"))
                    {
                        this.chatLinksPrompt = strings[1].equals("true");
                    }

                    if (strings[0].equals("chatOpacity"))
                    {
                        this.chatOpacity = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("snooperEnabled"))
                    {
                        this.snooperEnabled = strings[1].equals("true");
                    }

                    if (strings[0].equals("fullscreen"))
                    {
                        this.fullScreen = strings[1].equals("true");
                    }

                    if (strings[0].equals("enableVsync"))
                    {
                        this.enableVsync = strings[1].equals("true");
                    }

                    if (strings[0].equals("useVbo"))
                    {
                        this.useVbo = strings[1].equals("true");
                    }

                    if (strings[0].equals("hideServerAddress"))
                    {
                        this.hideServerAddress = strings[1].equals("true");
                    }

                    if (strings[0].equals("advancedItemTooltips"))
                    {
                        this.advancedItemTooltips = strings[1].equals("true");
                    }

                    if (strings[0].equals("pauseOnLostFocus"))
                    {
                        this.pauseOnLostFocus = strings[1].equals("true");
                    }

                    if (strings[0].equals("touchscreen"))
                    {
                        this.touchscreen = strings[1].equals("true");
                    }

                    if (strings[0].equals("overrideHeight"))
                    {
                        this.overrideHeight = Integer.parseInt(strings[1]);
                    }

                    if (strings[0].equals("overrideWidth"))
                    {
                        this.overrideWidth = Integer.parseInt(strings[1]);
                    }

                    if (strings[0].equals("heldItemTooltips"))
                    {
                        this.heldItemTooltips = strings[1].equals("true");
                    }

                    if (strings[0].equals("chatHeightFocused"))
                    {
                        this.chatHeightFocused = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("chatHeightUnfocused"))
                    {
                        this.chatHeightUnfocused = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("chatScale"))
                    {
                        this.chatScale = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("chatWidth"))
                    {
                        this.chatWidth = this.parseFloat(strings[1]);
                    }

                    if (strings[0].equals("showInventoryAchievementHint"))
                    {
                        this.showInventoryAchievementHint = strings[1].equals("true");
                    }

                    if (strings[0].equals("mipmapLevels"))
                    {
                        this.mipmapLevels = Integer.parseInt(strings[1]);
                    }

                    if (strings[0].equals("forceUnicodeFont"))
                    {
                        this.forceUnicodeFont = strings[1].equals("true");
                    }

                    if (strings[0].equals("allowBlockAlternatives"))
                    {
                        this.allowBlockAlternatives = strings[1].equals("true");
                    }

                    if (strings[0].equals("reducedDebugInfo"))
                    {
                        this.reducedDebugInfo = strings[1].equals("true");
                    }

                    if (strings[0].equals("useNativeTransport"))
                    {
                        this.useNativeTransport = strings[1].equals("true");
                    }

                    if (strings[0].equals("entityShadows"))
                    {
                        this.entityShadows = strings[1].equals("true");
                    }

                    for (KeyBinding keyBinding : this.keyBindings)
                    {
                        if (strings[0].equals("key_" + keyBinding.getKeyDescription()))
                        {
                            keyBinding.setKeyCode(Integer.parseInt(strings[1]));
                        }
                    }

                    for (SoundCategory soundCategory : SoundCategory.values())
                    {
                        if (strings[0].equals("soundCategory_" + soundCategory.getCategoryName()))
                        {
                            this.mapSoundLevels.put(soundCategory, this.parseFloat(strings[1]));
                        }
                    }

                    for (EnumPlayerModelParts playerModelParts : EnumPlayerModelParts.values())
                    {
                        if (strings[0].equals("modelPart_" + playerModelParts.getPartName()))
                        {
                            this.setModelPartEnabled(playerModelParts, strings[1].equals("true"));
                        }
                    }
                }
                catch (Exception exception)
                {
                    logger.warn("Skipping bad option: " + string);
                }
            }

            KeyBinding.resetKeyBindingArrayAndHash();
            bufferedReader.close();
        }
        catch (Exception loadException)
        {
            logger.error("Failed to load options", loadException);
        }
    }

    private float parseFloat(String str)
    {
        if (str.equals("true"))
        {
            return 1.0F;
        }
        else
        {
            return str.equals("false") ? 0.0F : Float.parseFloat(str);
        }
    }

    public void saveOptions()
    {
        try
        {
            PrintWriter printWriter = new PrintWriter(new FileWriter(this.optionsFile));
            printWriter.println("invertYMouse:" + this.invertMouse);
            printWriter.println("mouseSensitivity:" + this.mouseSensitivity);
            printWriter.println("fov:" + (this.fovSetting - 70.0F) / 40.0F);
            printWriter.println("gamma:" + this.gammaSetting);
            printWriter.println("saturation:" + this.saturation);
            printWriter.println("renderDistance:" + this.renderDistanceChunks);
            printWriter.println("guiScale:" + this.guiScale);
            printWriter.println("particles:" + this.particleSetting);
            printWriter.println("bobView:" + this.viewBobbing);
            printWriter.println("anaglyph3d:" + this.anaglyph);
            printWriter.println("maxFps:" + this.limitFramerate);
            printWriter.println("fboEnable:" + this.fboEnable);
            printWriter.println("difficulty:" + this.difficulty.getDifficultyId());
            printWriter.println("fancyGraphics:" + this.fancyGraphics);
            printWriter.println("ao:" + this.ambientOcclusion);

            switch (this.clouds)
            {
                case 0:
                    printWriter.println("renderClouds:false");
                    break;

                case 1:
                    printWriter.println("renderClouds:fast");
                    break;

                case 2:
                    printWriter.println("renderClouds:true");
            }

            printWriter.println("resourcePacks:" + gson.toJson(this.resourcePacks));
            printWriter.println("incompatibleResourcePacks:" + gson.toJson(this.incompatibleResourcePacks));
            printWriter.println("lastServer:" + this.lastServer);
            printWriter.println("backgroundPicture:" + this.backgroundPicture);
            printWriter.println("lang:" + this.language);
            printWriter.println("chatVisibility:" + this.chatVisibility.getChatVisibility());
            printWriter.println("chatColors:" + this.chatColours);
            printWriter.println("chatLinks:" + this.chatLinks);
            printWriter.println("chatLinksPrompt:" + this.chatLinksPrompt);
            printWriter.println("chatOpacity:" + this.chatOpacity);
            printWriter.println("snooperEnabled:" + this.snooperEnabled);
            printWriter.println("fullscreen:" + this.fullScreen);
            printWriter.println("enableVsync:" + this.enableVsync);
            printWriter.println("useVbo:" + this.useVbo);
            printWriter.println("hideServerAddress:" + this.hideServerAddress);
            printWriter.println("advancedItemTooltips:" + this.advancedItemTooltips);
            printWriter.println("pauseOnLostFocus:" + this.pauseOnLostFocus);
            printWriter.println("touchscreen:" + this.touchscreen);
            printWriter.println("overrideWidth:" + this.overrideWidth);
            printWriter.println("overrideHeight:" + this.overrideHeight);
            printWriter.println("heldItemTooltips:" + this.heldItemTooltips);
            printWriter.println("chatHeightFocused:" + this.chatHeightFocused);
            printWriter.println("chatHeightUnfocused:" + this.chatHeightUnfocused);
            printWriter.println("chatScale:" + this.chatScale);
            printWriter.println("chatWidth:" + this.chatWidth);
            printWriter.println("showInventoryAchievementHint:" + this.showInventoryAchievementHint);
            printWriter.println("mipmapLevels:" + this.mipmapLevels);
            printWriter.println("forceUnicodeFont:" + this.forceUnicodeFont);
            printWriter.println("allowBlockAlternatives:" + this.allowBlockAlternatives);
            printWriter.println("reducedDebugInfo:" + this.reducedDebugInfo);
            printWriter.println("useNativeTransport:" + this.useNativeTransport);
            printWriter.println("entityShadows:" + this.entityShadows);

            for (KeyBinding keyBinding : this.keyBindings)
            {
                printWriter.println("key_" + keyBinding.getKeyDescription() + ":" + keyBinding.getKeyCode());
            }

            for (SoundCategory soundCategory : SoundCategory.values())
            {
                printWriter.println("soundCategory_" + soundCategory.getCategoryName() + ":" + this.getSoundLevel(soundCategory));
            }

            for (EnumPlayerModelParts playerModelParts : EnumPlayerModelParts.values())
            {
                printWriter.println("modelPart_" + playerModelParts.getPartName() + ":" + this.setModelParts.contains(playerModelParts));
            }

            printWriter.close();
        }
        catch (Exception exception)
        {
            logger.error("Failed to save options", exception);
        }

        this.sendSettingsToServer();
    }

    public float getSoundLevel(SoundCategory sndCategory)
    {
        return this.mapSoundLevels.containsKey(sndCategory) ? this.mapSoundLevels.get(sndCategory) : 1.0F;
    }

    public void setSoundLevel(SoundCategory sndCategory, float soundLevel)
    {
        this.mapSoundLevels.put(sndCategory, soundLevel);
        this.mc.getSoundHandler().setSoundLevel(sndCategory, soundLevel);
    }

    public void sendSettingsToServer()
    {
        if (this.mc.thePlayer != null)
        {
            int modelPartFlagsIn = 0;

            for (EnumPlayerModelParts playerModelParts : this.setModelParts)
            {
                modelPartFlagsIn |= playerModelParts.getPartMask();
            }

            this.mc
            .thePlayer
            .sendQueue
            .addToSendQueue(new C15PacketClientSettings(this.language, this.renderDistanceChunks, this.chatVisibility, this.chatColours, modelPartFlagsIn));
        }
    }

    public Set<EnumPlayerModelParts> getModelParts()
    {
        return ImmutableSet.copyOf(this.setModelParts);
    }

    public void setModelPartEnabled(EnumPlayerModelParts modelPart, boolean enable)
    {
        if (enable)
        {
            this.setModelParts.add(modelPart);
        }
        else
        {
            this.setModelParts.remove(modelPart);
        }

        this.sendSettingsToServer();
    }

    public void switchModelPartEnabled(EnumPlayerModelParts modelPart)
    {
        if (!this.getModelParts().contains(modelPart))
        {
            this.setModelParts.add(modelPart);
        }
        else
        {
            this.setModelParts.remove(modelPart);
        }

        this.sendSettingsToServer();
    }

    public int shouldRenderClouds()
    {
        return this.renderDistanceChunks >= 4 ? this.clouds : 0;
    }

    public boolean isUsingNativeTransport()
    {
        return this.useNativeTransport;
    }

    public enum Options
    {
        INVERT_MOUSE("options.invertMouse", false, true),
        SENSITIVITY("options.sensitivity", true, false),
        FOV("options.fov", true, false, 30.0F, 110.0F, 1.0F),
        GAMMA("options.gamma", true, false),
        SATURATION("options.saturation", true, false),
        RENDER_DISTANCE("options.renderDistance", true, false, 2.0F, 16.0F, 1.0F),
        VIEW_BOBBING("options.viewBobbing", false, true),
        ANAGLYPH("options.anaglyph", false, true),
        FRAMERATE_LIMIT("options.framerateLimit", true, false, 10.0F, 260.0F, 10.0F),
        FBO_ENABLE("options.fboEnable", false, true),
        RENDER_CLOUDS("options.renderClouds", false, false),
        GRAPHICS("options.graphics", false, false),
        AMBIENT_OCCLUSION("options.ao", false, false),
        GUI_SCALE("options.guiScale", false, false),
        PARTICLES("options.particles", false, false),
        CHAT_VISIBILITY("options.chat.visibility", false, false),
        CHAT_COLOR("options.chat.color", false, true),
        CHAT_LINKS("options.chat.links", false, true),
        CHAT_OPACITY("options.chat.opacity", true, false),
        CHAT_LINKS_PROMPT("options.chat.links.prompt", false, true),
        SNOOPER_ENABLED("options.snooper", false, true),
        USE_FULLSCREEN("options.fullscreen", false, true),
        ENABLE_VSYNC("options.vsync", false, true),
        USE_VBO("options.vbo", false, true),
        TOUCHSCREEN("options.touchscreen", false, true),
        CHAT_SCALE("options.chat.scale", true, false),
        CHAT_WIDTH("options.chat.width", true, false),
        CHAT_HEIGHT_FOCUSED("options.chat.height.focused", true, false),
        CHAT_HEIGHT_UNFOCUSED("options.chat.height.unfocused", true, false),
        MIPMAP_LEVELS("options.mipmapLevels", true, false, 0.0F, 4.0F, 1.0F),
        FORCE_UNICODE_FONT("options.forceUnicodeFont", false, true),
        BLOCK_ALTERNATIVES("options.blockAlternatives", false, true),
        REDUCED_DEBUG_INFO("options.reducedDebugInfo", false, true),
        ENTITY_SHADOWS("options.entityShadows", false, true);

        private final boolean enumFloat;
        private final boolean enumBoolean;
        private final String enumString;
        private final float valueStep;
        private float valueMin;
        private float valueMax;

        public static GameSettings.Options getEnumOptions(int ordinal)
        {
            for (GameSettings.Options gamesettings$options : values())
            {
                if (gamesettings$options.returnEnumOrdinal() == ordinal)
                {
                    return gamesettings$options;
                }
            }

            return null;
        }

        Options(String str, boolean isFloat, boolean isBoolean)
        {
            this(str, isFloat, isBoolean, 0.0F, 1.0F, 0.0F);
        }

        Options(String str, boolean isFloat, boolean isBoolean, float valMin, float valMax, float valStep)
        {
            this.enumString = str;
            this.enumFloat = isFloat;
            this.enumBoolean = isBoolean;
            this.valueMin = valMin;
            this.valueMax = valMax;
            this.valueStep = valStep;
        }

        public boolean getEnumFloat()
        {
            return this.enumFloat;
        }

        public boolean getEnumBoolean()
        {
            return this.enumBoolean;
        }

        public int returnEnumOrdinal()
        {
            return this.ordinal();
        }

        public String getEnumString()
        {
            return this.enumString;
        }

        public float getValueMax()
        {
            return this.valueMax;
        }

        public void setValueMax(float value)
        {
            this.valueMax = value;
        }

        public float normalizeValue(float value)
        {
            return MathHelper.clamp_float((this.snapToStepClamp(value) - this.valueMin) / (this.valueMax - this.valueMin), 0.0F, 1.0F);
        }

        public float denormalizeValue(float value)
        {
            return this.snapToStepClamp(this.valueMin + (this.valueMax - this.valueMin) * MathHelper.clamp_float(value, 0.0F, 1.0F));
        }

        public float snapToStepClamp(float value)
        {
            value = this.snapToStep(value);
            return MathHelper.clamp_float(value, this.valueMin, this.valueMax);
        }

        protected float snapToStep(float value)
        {
            if (this.valueStep > 0.0F)
            {
                value = this.valueStep * Math.round(value / this.valueStep);
            }

            return value;
        }
    }
}
