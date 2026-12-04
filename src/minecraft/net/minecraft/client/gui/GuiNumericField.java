package net.minecraft.client.gui;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.platform.Keyboard;

/**
 * A 26.3-style labeled numeric input box that replaces a slider in place (same GuiButton footprint).
 * Displays the option label on the left and its formatted value on the right; clicking turns it into
 * an editable number box with Enter/Tab/blur commit, Escape cancel, and Up/Down step nudging.
 */
public abstract class GuiNumericField extends GuiButton
{
    private static final int HORIZONTAL_PADDING = 5;
    private static final int LABEL_VALUE_GAP = 6;
    private static final int MIN_INPUT_WIDTH = 34;
    private static final int MAX_INPUT_WIDTH = 76;
    private static final int UNIT_GAP = 3;
    private static final int MAX_INPUT_LENGTH = 16;

    private static final int BORDER_FOCUSED = 0xFFFFFFFF;
    private static final int BORDER_HOVERED = 0xFFD0D0D0;
    private static final int BORDER_NORMAL = 0xFFA0A0A0;
    private static final int BORDER_DISABLED = 0xFF555555;
    private static final int FILL_FOCUSED = 0xFF000000;
    private static final int FILL_UNFOCUSED = 0xE0000000;
    private static final int DIVIDER_COLOR = 0xFF404040;
    private static final int LABEL_COLOR = 0xFFD0D0D0;
    private static final int LABEL_FOCUSED_COLOR = 0xFFA0A0A0;
    private static final int VALUE_COLOR = 0xFFFFFFFF;
    private static final int UNIT_COLOR = 0xFF808080;
    private static final int DISABLED_COLOR = 0xFF707070;

    private static final int KEY_ESCAPE = 1;
    private static final int KEY_TAB = 15;
    private static final int KEY_RETURN = 28;
    private static final int KEY_NUMPAD_ENTER = 156;
    private static final int KEY_UP = 200;
    private static final int KEY_DOWN = 208;

    private static GuiNumericField focusedField;
    private static boolean previousRepeatEvents;

    private GuiTextField textField;
    private int inputOffsetX;
    private int inputWidth;

    protected GuiNumericField(int buttonId, int x, int y, int width, int height)
    {
        super(buttonId, x, y, width, height, "");
    }

    /**
     * Route a mouse press before the active GuiScreen handles it. Clicking inside the focused field
     * moves its text cursor; clicking anywhere else commits and blurs the focused field first.
     *
     * Parameters:
     *     Mandatory:
     *         - mouseX (int): Cursor x in GUI pixels.
     *         - mouseY (int): Cursor y in GUI pixels.
     *         - mouseButton (int): Mouse button index (0 = left).
     * Returns:
     *     boolean: true when the click was consumed inside the already-focused field.
     */
    public static boolean handleMouseDown(int mouseX, int mouseY, int mouseButton)
    {
        if (focusedField == null)
        {
            return false;
        }

        if (!focusedField.visible || !focusedField.enabled)
        {
            commitAndClearFocus();
            return false;
        }

        if (focusedField.isPointInside(mouseX, mouseY))
        {
            if (mouseButton == 0)
            {
                focusedField.handleFocusedClick(mouseX);
            }

            return true;
        }

        focusedField.commitAndBlur();
        return false;
    }

    /**
     * Route a key press to the focused numeric field, if one is active.
     *
     * Parameters:
     *     Mandatory:
     *         - typedChar (char): Typed character, or 0 for non-character keys.
     *         - keyCode (int): LWJGL 2 key code.
     * Returns:
     *     boolean: true when a focused numeric field consumed the key event.
     */
    public static boolean handleKeyTyped(char typedChar, int keyCode)
    {
        if (focusedField == null)
        {
            return false;
        }

        if (!focusedField.visible || !focusedField.enabled)
        {
            commitAndClearFocus();
            return false;
        }

        if (keyCode == KEY_ESCAPE)
        {
            focusedField.cancelAndBlur();
            return true;
        }

        if (keyCode == KEY_RETURN || keyCode == KEY_NUMPAD_ENTER || keyCode == KEY_TAB)
        {
            focusedField.commitAndBlur();
            return true;
        }

        if (keyCode == KEY_UP || keyCode == KEY_DOWN)
        {
            focusedField.nudge(keyCode == KEY_UP ? 1 : -1, GuiScreen.isShiftKeyDown());
            return true;
        }

        focusedField.textField.textboxKeyTyped(typedChar, keyCode);
        return true;
    }

    /**
     * Advance the blinking cursor of the focused numeric field once per game tick.
     */
    public static void tickFocused()
    {
        if (focusedField != null && focusedField.textField != null)
        {
            focusedField.textField.updateCursorCounter();
        }
    }

    /**
     * Commit any active edit and drop focus, called when switching or resizing a screen.
     */
    public static void commitAndClearFocus()
    {
        if (focusedField != null)
        {
            focusedField.commitAndBlur();
        }
    }

    /**
     * Convert an integer value in [0, scale] into a [0, 1] float that truncates back to the same integer
     * under (int)(result * scale), avoiding off-by-one float precision drops.
     *
     * Parameters:
     *     Mandatory:
     *         - value (int): Target integer value, e.g. 58.
     *         - scale (int): Full-scale integer value, e.g. 100 or 200.
     * Returns:
     *     float: Normalized value in [0, 1].
     */
    protected static float scaledIntToUnit(int value, int scale)
    {
        int clamped = Math.clamp(value, 0, scale);
        float unit = (float)clamped / scale;

        while (unit < 1.0F && (int)(unit * scale) < clamped)
        {
            unit = Math.nextUp(unit);
        }

        return unit;
    }

    /**
     * Convert an integer value in [min, min + span] into a [0, 1] float that floors back to the exact
     * target integer under floor(result * span + min).
     *
     * Parameters:
     *     Mandatory:
     *         - value (int): Target displayed integer, e.g. 123 pixels.
     *         - min (int): Minimum displayed integer, e.g. 40.
     *         - span (int): Range width, e.g. 280.
     * Returns:
     *     float: Normalized value in [0, 1].
     */
    protected static float linearIntToUnit(int value, int min, int span)
    {
        int clamped = Math.clamp(value, min, min + span);
        float unit = (float)(clamped - min) / span;

        while (unit < 1.0F && (int)Math.floor(unit * span + min) < clamped)
        {
            unit = Math.nextUp(unit);
        }

        return unit;
    }

    /**
     * Format a float without ugly trailing zeroes for display inside the editable box.
     *
     * Parameters:
     *     Mandatory:
     *         - value (float): Numeric value.
     *         - allowDecimal (boolean): false rounds to an integer; true keeps up to 4 significant decimals.
     * Returns:
     *     String: Clean numeric text, e.g. "90" or "684.412".
     */
    protected static String formatNumericText(float value, boolean allowDecimal)
    {
        if (!allowDecimal || Math.abs(value - Math.round(value)) < 1.0E-4F)
        {
            return String.valueOf(Math.round(value));
        }

        String formatted = String.format(Locale.ROOT, "%.4f", value);
        int endIndex = formatted.length();

        while (endIndex > 0 && formatted.charAt(endIndex - 1) == '0')
        {
            endIndex--;
        }

        if (endIndex > 0 && formatted.charAt(endIndex - 1) == '.')
        {
            endIndex--;
        }

        String trimmed = formatted.substring(0, endIndex);
        return trimmed.equals("-0") ? "0" : trimmed;
    }

    /**
     * Draw this numeric input box in either its focused editing state or its unfocused summary state.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game, for its font renderer.
     *         - mouseX (int): Cursor x in GUI pixels.
     *         - mouseY (int): Cursor y in GUI pixels.
     */
    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY)
    {
        if (!this.visible)
        {
            return;
        }

        FontRenderer font = mc.fontRendererObj;
        this.hovered = this.isPointInside(mouseX, mouseY);
        boolean isFocused = focusedField == this;
        int borderColor;

        if (!this.enabled)
        {
            borderColor = BORDER_DISABLED;
        }
        else if (isFocused)
        {
            borderColor = BORDER_FOCUSED;
        }
        else if (this.hovered)
        {
            borderColor = BORDER_HOVERED;
        }
        else
        {
            borderColor = BORDER_NORMAL;
        }

        drawRect(this.xPosition, this.yPosition, this.xPosition + this.width, this.yPosition + this.height, borderColor);
        drawRect(
            this.xPosition + 1,
            this.yPosition + 1,
            this.xPosition + this.width - 1,
            this.yPosition + this.height - 1,
            isFocused ? FILL_FOCUSED : FILL_UNFOCUSED
        );

        int textY = this.yPosition + (this.height - 8) / 2;

        if (isFocused && this.textField != null)
        {
            this.drawFocusedContent(font, textY);
        }
        else
        {
            this.drawUnfocusedContent(font, textY);
        }
    }

    /**
     * Focus this numeric field when clicked, selecting its current number so typing replaces it immediately.
     *
     * Parameters:
     *     Mandatory:
     *         - mc (Minecraft): The game.
     *         - mouseX (int): Cursor x in GUI pixels.
     *         - mouseY (int): Cursor y in GUI pixels.
     * Returns:
     *     boolean: true when this field was clicked and focused.
     */
    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY)
    {
        if (!super.mousePressed(mc, mouseX, mouseY))
        {
            return false;
        }

        this.beginEditing(mc.fontRendererObj);
        return true;
    }

    /**
     * Label shown on the left side of the box, e.g. "FOV" or "Render Distance".
     *
     * Returns:
     *     String: Display label without trailing colon.
     */
    protected abstract String getFieldLabel();

    /**
     * Formatted value shown on the right side when unfocused, e.g. "90", "12 chunks", or "100%".
     *
     * Returns:
     *     String: Human-readable value text.
     */
    protected abstract String getDisplayValue();

    /**
     * Short unit hint shown beside the cursor while editing, e.g. "%", "fps", "px", "chunks", or "".
     *
     * Returns:
     *     String: Unit suffix, or empty string when unitless.
     */
    protected abstract String getUnitSuffix();

    /**
     * Current numeric value in the displayed unit, used to populate the text box when focused.
     *
     * Returns:
     *     float: Current displayed number.
     */
    protected abstract float getEditableNumber();

    /**
     * Lower bound of the displayed number.
     *
     * Returns:
     *     float: Minimum allowed value.
     */
    protected abstract float getMinDisplayValue();

    /**
     * Upper bound of the displayed number.
     *
     * Returns:
     *     float: Maximum allowed value.
     */
    protected abstract float getMaxDisplayValue();

    /**
     * Step size for Up/Down arrow nudging.
     *
     * Returns:
     *     float: Increment per arrow press.
     */
    protected abstract float getArrowStep();

    /**
     * Whether decimal points are accepted in the editable box.
     *
     * Returns:
     *     boolean: true for floating-point fields, false for integer fields.
     */
    protected abstract boolean allowDecimal();

    /**
     * Apply a newly committed number (in the displayed unit) to the underlying setting.
     *
     * Parameters:
     *     Mandatory:
     *         - value (float): Clamped value in [getMinDisplayValue(), getMaxDisplayValue()].
     */
    protected abstract void applyValue(float value);

    /**
     * Refresh the unfocused text shown in the box after the underlying value changes.
     */
    protected void refreshDisplay()
    {
        String label = this.getFieldLabel();
        String value = this.getDisplayValue();
        this.displayString = label.isEmpty() ? value : label + ": " + value;
    }

    /**
     * Enter editing mode: compute the inner text box layout, populate the current number, and select all.
     *
     * Parameters:
     *     Mandatory:
     *         - font (FontRenderer): Font renderer used to measure the label and unit widths.
     */
    private void beginEditing(FontRenderer font)
    {
        if (focusedField != null && focusedField != this)
        {
            focusedField.commitAndBlur();
        }

        if (focusedField == null)
        {
            previousRepeatEvents = Keyboard.areRepeatEventsEnabled();
            Keyboard.enableRepeatEvents(true);
        }

        focusedField = this;
        this.computeInputBounds(font);
        int textY = this.yPosition + (this.height - 8) / 2;
        GuiTextField field = new GuiTextField(this.id, font, this.xPosition + this.inputOffsetX, textY, this.inputWidth, 12);
        field.setEnableBackgroundDrawing(false);
        field.setCanLoseFocus(false);
        field.setMaxStringLength(MAX_INPUT_LENGTH);
        field.setValidator(this::isValidNumericDraft);
        field.setText(formatNumericText(this.getEditableNumber(), this.allowDecimal()));
        field.setFocused(true);
        field.setCursorPositionEnd();
        field.setSelectionPos(0);
        this.textField = field;
    }

    /**
     * Parse the typed number, clamp it to the valid range, apply it, and leave editing mode.
     */
    private void commitAndBlur()
    {
        GuiTextField field = this.textField;
        this.clearFocusState();

        if (field == null)
        {
            return;
        }

        Float parsed = parseFiniteFloat(field.getText());

        if (parsed != null)
        {
            float clamped = Math.clamp(parsed, this.getMinDisplayValue(), this.getMaxDisplayValue());
            this.applyValue(clamped);
        }

        this.refreshDisplay();
    }

    /**
     * Discard the in-progress edit without changing the underlying setting.
     */
    private void cancelAndBlur()
    {
        this.clearFocusState();
        this.refreshDisplay();
    }

    /**
     * Release focus, clear the text box, and restore the previous keyboard repeat setting.
     */
    private void clearFocusState()
    {
        this.textField = null;

        if (focusedField == this)
        {
            focusedField = null;
            Keyboard.enableRepeatEvents(previousRepeatEvents);
        }
    }

    /**
     * Move the text cursor inside the focused input box in response to a left click.
     *
     * Parameters:
     *     Mandatory:
     *         - mouseX (int): Cursor x in GUI pixels.
     */
    private void handleFocusedClick(int mouseX)
    {
        if (this.textField == null)
        {
            return;
        }

        this.textField.xPosition = this.xPosition + this.inputOffsetX;
        this.textField.yPosition = this.yPosition + (this.height - 8) / 2;
        int clampedX = Math.clamp(mouseX, this.textField.xPosition, this.textField.xPosition + this.inputWidth - 1);
        this.textField.mouseClicked(clampedX, this.textField.yPosition + 1, 0);
    }

    /**
     * Adjust the in-progress number up or down by one arrow step (10x while holding Shift).
     *
     * Parameters:
     *     Mandatory:
     *         - direction (int): +1 for Up, -1 for Down.
     *         - isFast (boolean): true when Shift is held.
     */
    private void nudge(int direction, boolean isFast)
    {
        if (this.textField == null)
        {
            return;
        }

        Float parsed = parseFiniteFloat(this.textField.getText());
        float current = parsed != null ? parsed : this.getEditableNumber();
        float delta = this.getArrowStep() * (isFast ? 10.0F : 1.0F) * direction;
        float updated = Math.clamp(current + delta, this.getMinDisplayValue(), this.getMaxDisplayValue());
        this.textField.setText(formatNumericText(updated, this.allowDecimal()));
        this.textField.setCursorPositionEnd();
    }

    /**
     * Compute the horizontal offset and width of the embedded text box inside this widget.
     *
     * Parameters:
     *     Mandatory:
     *         - font (FontRenderer): Font renderer used to measure label and unit strings.
     */
    private void computeInputBounds(FontRenderer font)
    {
        String label = this.getFieldLabel();
        String unit = this.getUnitSuffix();
        int unitReserve = unit.isEmpty() ? 0 : font.getStringWidth(unit) + UNIT_GAP;
        int labelReserve = label.isEmpty() ? 0 : font.getStringWidth(label) + LABEL_VALUE_GAP;
        int innerWidth = this.width - 2 * HORIZONTAL_PADDING;
        int availableForInput = innerWidth - unitReserve - labelReserve;
        int computedWidth = label.isEmpty()
            ? Math.max(MIN_INPUT_WIDTH, innerWidth - unitReserve)
            : Math.clamp(availableForInput, MIN_INPUT_WIDTH, Math.max(MIN_INPUT_WIDTH, Math.min(MAX_INPUT_WIDTH, innerWidth - unitReserve)));
        this.inputWidth = Math.min(computedWidth, Math.max(16, innerWidth - unitReserve));
        this.inputOffsetX = this.width - HORIZONTAL_PADDING - unitReserve - this.inputWidth;
    }

    /**
     * Render the unfocused state: muted label on the left, crisp value on the right.
     *
     * Parameters:
     *     Mandatory:
     *         - font (FontRenderer): Font renderer.
     *         - textY (int): Baseline y in GUI pixels.
     */
    private void drawUnfocusedContent(FontRenderer font, int textY)
    {
        String label = this.getFieldLabel();
        String value = this.getDisplayValue();
        int valueColor = this.enabled ? VALUE_COLOR : DISABLED_COLOR;

        if (label.isEmpty())
        {
            String fitted = trimWithEllipsis(font, value, this.width - 2 * HORIZONTAL_PADDING);
            this.drawCenteredString(font, fitted, this.xPosition + this.width / 2, textY, valueColor);
            return;
        }

        int valueWidth = font.getStringWidth(value);
        int valueLeft = this.xPosition + this.width - HORIZONTAL_PADDING - valueWidth;
        int labelLeft = this.xPosition + HORIZONTAL_PADDING;
        int maxLabelWidth = valueLeft - labelLeft - LABEL_VALUE_GAP;

        if (maxLabelWidth > 0)
        {
            String fittedLabel = trimWithEllipsis(font, label, maxLabelWidth);
            font.drawStringWithShadow(fittedLabel, labelLeft, textY, this.enabled ? LABEL_COLOR : DISABLED_COLOR);
        }

        font.drawStringWithShadow(value, valueLeft, textY, valueColor);
    }

    /**
     * Render the focused state: muted label on the left, thin divider, editable GuiTextField, and unit hint.
     *
     * Parameters:
     *     Mandatory:
     *         - font (FontRenderer): Font renderer.
     *         - textY (int): Baseline y in GUI pixels.
     */
    private void drawFocusedContent(FontRenderer font, int textY)
    {
        String label = this.getFieldLabel();
        String unit = this.getUnitSuffix();
        int inputLeft = this.xPosition + this.inputOffsetX;
        int labelLeft = this.xPosition + HORIZONTAL_PADDING;
        int maxLabelWidth = inputLeft - labelLeft - LABEL_VALUE_GAP;

        if (!label.isEmpty() && maxLabelWidth > 0)
        {
            String fittedLabel = trimWithEllipsis(font, label, maxLabelWidth);
            font.drawStringWithShadow(fittedLabel, labelLeft, textY, LABEL_FOCUSED_COLOR);
            drawRect(inputLeft - 3, this.yPosition + 3, inputLeft - 2, this.yPosition + this.height - 3, DIVIDER_COLOR);
        }

        this.textField.xPosition = inputLeft;
        this.textField.yPosition = textY;
        this.textField.drawTextBox();

        if (!unit.isEmpty())
        {
            int unitLeft = this.xPosition + this.width - HORIZONTAL_PADDING - font.getStringWidth(unit);
            font.drawStringWithShadow(unit, unitLeft, textY, UNIT_COLOR);
        }
    }

    /**
     * Whether a screen coordinate falls inside this widget's rectangle.
     *
     * Parameters:
     *     Mandatory:
     *         - mouseX (int): Cursor x in GUI pixels.
     *         - mouseY (int): Cursor y in GUI pixels.
     * Returns:
     *     boolean: true when inside [xPosition, xPosition + width) x [yPosition, yPosition + height).
     */
    private boolean isPointInside(int mouseX, int mouseY)
    {
        return mouseX >= this.xPosition
            && mouseY >= this.yPosition
            && mouseX < this.xPosition + this.width
            && mouseY < this.yPosition + this.height;
    }

    /**
     * Validate an in-progress numeric string for GuiTextField: allows empty text while editing,
     * optional leading minus (only when min < 0), digits, and at most one decimal point.
     *
     * Parameters:
     *     Mandatory:
     *         - candidate (String): Proposed text box contents.
     * Returns:
     *     boolean: true when the edit should be accepted.
     */
    private boolean isValidNumericDraft(String candidate)
    {
        if (candidate == null)
        {
            return false;
        }

        if (candidate.isEmpty())
        {
            return true;
        }

        boolean allowNegative = this.getMinDisplayValue() < 0.0F;
        boolean allowDot = this.allowDecimal();
        boolean seenDot = false;

        for (int index = 0; index < candidate.length(); index++)
        {
            char character = candidate.charAt(index);

            if (character >= '0' && character <= '9')
            {
                continue;
            }

            if (character == '-' && index == 0 && allowNegative)
            {
                continue;
            }

            if (character == '.' && allowDot && !seenDot)
            {
                seenDot = true;
                continue;
            }

            return false;
        }

        return true;
    }

    /**
     * Parse a trimmed float, rejecting empty, incomplete, NaN, or infinite strings.
     *
     * Parameters:
     *     Mandatory:
     *         - text (String): Raw text from the field.
     * Returns:
     *     Float: Parsed finite number, or null when not a valid number.
     */
    private static Float parseFiniteFloat(String text)
    {
        if (text == null)
        {
            return null;
        }

        String trimmed = text.trim();

        if (trimmed.isEmpty() || trimmed.equals("-") || trimmed.equals(".") || trimmed.equals("-."))
        {
            return null;
        }

        try
        {
            float value = Float.parseFloat(trimmed);
            return Float.isFinite(value) ? value : null;
        }
        catch (NumberFormatException invalidNumber)
        {
            return null;
        }
    }

    /**
     * Trim text to fit within maxWidth, appending "..." when shortened.
     *
     * Parameters:
     *     Mandatory:
     *         - font (FontRenderer): Font renderer used to measure text width.
     *         - text (String): Text to fit.
     *         - maxWidth (int): Available width in GUI pixels.
     * Returns:
     *     String: Text fitting within maxWidth.
     */
    private static String trimWithEllipsis(FontRenderer font, String text, int maxWidth)
    {
        if (font.getStringWidth(text) <= maxWidth)
        {
            return text;
        }

        int ellipsisWidth = font.getStringWidth("...");

        if (maxWidth <= ellipsisWidth)
        {
            return font.trimStringToWidth(text, Math.max(0, maxWidth));
        }

        return font.trimStringToWidth(text, maxWidth - ellipsisWidth) + "...";
    }
}
