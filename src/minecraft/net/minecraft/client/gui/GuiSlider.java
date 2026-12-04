package net.minecraft.client.gui;

import net.minecraft.client.resources.I18n;

/**
 * Numeric input widget for world-customization parameters, keeping the GuiSlider API expected by
 * GuiPageButtonList and GuiCustomizeWorldScreen.
 */
public class GuiSlider extends GuiNumericField
{
    private float sliderPosition = 1.0F;
    private final String name;
    private final float min;
    private final float max;
    private final GuiPageButtonList.GuiResponder responder;
    private final GuiSlider.FormatHelper formatHelper;

    public GuiSlider(
        GuiPageButtonList.GuiResponder guiResponder,
        int idIn,
        int x,
        int y,
        String name,
        float min,
        float max,
        float defaultValue,
        GuiSlider.FormatHelper formatter
    )
    {
        super(idIn, x, y, 150, 20);
        this.name = name;
        this.min = min;
        this.max = max;
        this.sliderPosition = max == min ? 0.0F : (defaultValue - min) / (max - min);
        this.formatHelper = formatter;
        this.responder = guiResponder;
        this.displayString = this.getDisplayString();
    }

    /**
     * Current parameter value mapped from sliderPosition into [min, max].
     *
     * Returns:
     *     float: Current value.
     */
    public float getSliderValue()
    {
        return this.min + (this.max - this.min) * this.sliderPosition;
    }

    /**
     * Set the parameter value directly, optionally notifying the responder.
     *
     * Parameters:
     *     Mandatory:
     *         - value (float): New value.
     *         - notifyResponder (boolean): true to notify GuiResponder.onTick.
     */
    public void setSliderValue(float value, boolean notifyResponder)
    {
        this.sliderPosition = this.max == this.min ? 0.0F : (value - this.min) / (this.max - this.min);
        this.displayString = this.getDisplayString();

        if (notifyResponder)
        {
            this.responder.onTick(this.id, this.getSliderValue());
        }
    }

    /**
     * Normalized position in [0, 1].
     *
     * Returns:
     *     float: Normalized position.
     */
    public float getSliderPosition()
    {
        return this.sliderPosition;
    }

    /**
     * Set the normalized position and notify the responder.
     *
     * Parameters:
     *     Mandatory:
     *         - position (float): Normalized value in [0, 1].
     */
    public void setSliderPosition(float position)
    {
        this.sliderPosition = position;
        this.displayString = this.getDisplayString();
        this.responder.onTick(this.id, this.getSliderValue());
    }

    @Override
    protected String getFieldLabel()
    {
        String translatedName = I18n.format(this.name);
        return this.getDisplayString().startsWith(translatedName + ": ") ? translatedName : "";
    }

    @Override
    protected String getDisplayValue()
    {
        String formatted = this.getDisplayString();
        String prefix = I18n.format(this.name) + ": ";
        return formatted.startsWith(prefix) ? formatted.substring(prefix.length()) : formatted;
    }

    @Override
    protected String getUnitSuffix()
    {
        return "";
    }

    @Override
    protected float getEditableNumber()
    {
        return this.getSliderValue();
    }

    @Override
    protected float getMinDisplayValue()
    {
        return this.min;
    }

    @Override
    protected float getMaxDisplayValue()
    {
        return this.max;
    }

    @Override
    protected float getArrowStep()
    {
        return this.max - this.min <= 10.0F ? 0.1F : 1.0F;
    }

    @Override
    protected boolean allowDecimal()
    {
        return true;
    }

    /**
     * Apply the committed numeric value and notify the world customization responder.
     *
     * Parameters:
     *     Mandatory:
     *         - value (float): Clamped value in [min, max].
     */
    @Override
    protected void applyValue(float value)
    {
        this.setSliderValue(value, true);
    }

    @Override
    protected void refreshDisplay()
    {
        this.displayString = this.getDisplayString();
    }

    /**
     * Build the formatted label and value via formatHelper when present.
     *
     * Returns:
     *     String: Formatted display text.
     */
    private String getDisplayString()
    {
        return this.formatHelper == null
            ? I18n.format(this.name) + ": " + formatNumericText(this.getSliderValue(), true)
            : this.formatHelper.getText(this.id, I18n.format(this.name), this.getSliderValue());
    }

    public interface FormatHelper
    {
        String getText(int id, String name, float value);
    }
}
