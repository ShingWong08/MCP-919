package net.minecraft.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

/**
 * Numeric input widget for float GameSettings.Options (FOV, Render Distance, Max Framerate,
 * Brightness, Mipmap Levels, Mouse Sensitivity, and Chat sliders).
 */
public class GuiOptionSlider extends GuiNumericField
{
    private final Minecraft mc;
    private final GameSettings.Options option;

    public GuiOptionSlider(int buttonId, int x, int y, GameSettings.Options optionIn)
    {
        this(buttonId, x, y, optionIn, 0.0F, 1.0F);
    }

    public GuiOptionSlider(int buttonId, int x, int y, GameSettings.Options optionIn, float minValueIn, float maxValue)
    {
        super(buttonId, x, y, 150, 20);
        this.mc = Minecraft.getMinecraft();
        this.option = optionIn;
        this.refreshDisplay();
    }

    /**
     * Localized option name without the value suffix.
     *
     * Returns:
     *     String: Option label, e.g. "FOV".
     */
    @Override
    protected String getFieldLabel()
    {
        return I18n.format(this.option.getEnumString());
    }

    /**
     * Localized formatted value from GameSettings.getKeyBinding with the leading label stripped.
     *
     * Returns:
     *     String: Value text, e.g. "Normal", "144 fps", or "12 chunks".
     */
    @Override
    protected String getDisplayValue()
    {
        String full = this.mc.gameSettings.getKeyBinding(this.option);
        String prefix = this.getFieldLabel() + ": ";
        return full.startsWith(prefix) ? full.substring(prefix.length()) : full;
    }

    /**
     * Unit shown beside the editable text box while typing.
     *
     * Returns:
     *     String: Unit suffix such as "%", "fps", "px", "chunks", or "".
     */
    @Override
    protected String getUnitSuffix()
    {
        return switch (this.option)
        {
            case RENDER_DISTANCE -> "chunks";
            case FRAMERATE_LIMIT -> "fps";
            case SENSITIVITY, GAMMA, SATURATION, CHAT_OPACITY, CHAT_SCALE -> "%";
            case CHAT_WIDTH, CHAT_HEIGHT_FOCUSED, CHAT_HEIGHT_UNFOCUSED -> "px";
            default -> "";
        };
    }

    /**
     * Current setting converted to the displayed integer unit.
     *
     * Returns:
     *     float: Current displayed value.
     */
    @Override
    protected float getEditableNumber()
    {
        return toDisplayValue(this.option, this.mc.gameSettings.getOptionFloatValue(this.option));
    }

    /**
     * Minimum allowed value in the displayed unit.
     *
     * Returns:
     *     float: Lower bound.
     */
    @Override
    protected float getMinDisplayValue()
    {
        return getMinDisplayValue(this.option);
    }

    /**
     * Maximum allowed value in the displayed unit.
     *
     * Returns:
     *     float: Upper bound.
     */
    @Override
    protected float getMaxDisplayValue()
    {
        return getMaxDisplayValue(this.option);
    }

    /**
     * Arrow-key increment in the displayed unit.
     *
     * Returns:
     *     float: Step size.
     */
    @Override
    protected float getArrowStep()
    {
        return switch (this.option)
        {
            case FOV, RENDER_DISTANCE, MIPMAP_LEVELS -> 1.0F;
            case FRAMERATE_LIMIT, CHAT_WIDTH, CHAT_HEIGHT_FOCUSED, CHAT_HEIGHT_UNFOCUSED -> 10.0F;
            default -> 5.0F;
        };
    }

    /**
     * All float GameSettings options display and accept whole numbers in their native units.
     *
     * Returns:
     *     boolean: false.
     */
    @Override
    protected boolean allowDecimal()
    {
        return false;
    }

    /**
     * Convert the committed display value back to GameSettings' internal representation and save.
     *
     * Parameters:
     *     Mandatory:
     *         - value (float): Clamped value in the displayed unit.
     */
    @Override
    protected void applyValue(float value)
    {
        float rawValue = fromDisplayValue(this.option, value);
        this.mc.gameSettings.setOptionFloatValue(this.option, rawValue);
        this.mc.gameSettings.saveOptions();
    }

    /**
     * Lower bound of a GameSettings float option in its displayed unit.
     *
     * Parameters:
     *     Mandatory:
     *         - option (GameSettings.Options): The float option.
     * Returns:
     *     float: Minimum displayed number.
     */
    static float getMinDisplayValue(GameSettings.Options option)
    {
        return switch (option)
        {
            case FOV -> 30.0F;
            case RENDER_DISTANCE -> 2.0F;
            case FRAMERATE_LIMIT -> 10.0F;
            case CHAT_OPACITY -> 10.0F;
            case CHAT_WIDTH -> 40.0F;
            case CHAT_HEIGHT_FOCUSED, CHAT_HEIGHT_UNFOCUSED -> 20.0F;
            default -> 0.0F;
        };
    }

    /**
     * Upper bound of a GameSettings float option in its displayed unit.
     *
     * Parameters:
     *     Mandatory:
     *         - option (GameSettings.Options): The float option.
     * Returns:
     *     float: Maximum displayed number.
     */
    static float getMaxDisplayValue(GameSettings.Options option)
    {
        return switch (option)
        {
            case FOV, RENDER_DISTANCE, FRAMERATE_LIMIT, MIPMAP_LEVELS -> option.getValueMax();
            case SENSITIVITY -> 200.0F;
            case SATURATION -> 400.0F;
            case CHAT_WIDTH -> 320.0F;
            case CHAT_HEIGHT_FOCUSED, CHAT_HEIGHT_UNFOCUSED -> 180.0F;
            default -> 100.0F;
        };
    }

    /**
     * Convert a raw GameSettings float value into the integer unit shown to the player.
     *
     * Parameters:
     *     Mandatory:
     *         - option (GameSettings.Options): The float option.
     *         - rawValue (float): Stored value from GameSettings.
     * Returns:
     *     int: Displayed integer in the option's unit.
     */
    static int toDisplayValue(GameSettings.Options option, float rawValue)
    {
        float unit = option.normalizeValue(rawValue);
        return switch (option)
        {
            case FOV, RENDER_DISTANCE, FRAMERATE_LIMIT, MIPMAP_LEVELS -> Math.round(rawValue);
            case SENSITIVITY -> (int)(unit * 200.0F);
            case SATURATION -> (int)(unit * 400.0F);
            case CHAT_OPACITY -> (int)(unit * 90.0F + 10.0F);
            case CHAT_WIDTH -> GuiNewChat.calculateChatboxWidth(unit);
            case CHAT_HEIGHT_FOCUSED, CHAT_HEIGHT_UNFOCUSED -> GuiNewChat.calculateChatboxHeight(unit);
            default -> (int)(unit * 100.0F);
        };
    }

    /**
     * Convert a displayed number back into the raw float stored by GameSettings, preserving exact
     * round-trip truncation for percentages and chat pixel dimensions.
     *
     * Parameters:
     *     Mandatory:
     *         - option (GameSettings.Options): The float option.
     *         - displayValue (float): User-entered number in the displayed unit.
     * Returns:
     *     float: Value suitable for GameSettings.setOptionFloatValue.
     */
    static float fromDisplayValue(GameSettings.Options option, float displayValue)
    {
        int clamped = Math.round(Math.clamp(displayValue, getMinDisplayValue(option), getMaxDisplayValue(option)));
        return switch (option)
        {
            case FOV, RENDER_DISTANCE, FRAMERATE_LIMIT, MIPMAP_LEVELS -> clamped;
            case SENSITIVITY -> scaledIntToUnit(clamped, 200);
            case SATURATION -> scaledIntToUnit(clamped, 400);
            case CHAT_OPACITY -> linearIntToUnit(clamped, 10, 90);
            case CHAT_WIDTH -> linearIntToUnit(clamped, 40, 280);
            case CHAT_HEIGHT_FOCUSED, CHAT_HEIGHT_UNFOCUSED -> linearIntToUnit(clamped, 20, 160);
            default -> scaledIntToUnit(clamped, 100);
        };
    }
}
