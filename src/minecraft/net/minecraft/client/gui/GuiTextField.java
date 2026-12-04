package net.minecraft.client.gui;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.MathHelper;

public class GuiTextField extends Gui
{
    private final int id;
    private final FontRenderer fontRendererInstance;
    public int xPosition;
    public int yPosition;
    private final int width;
    private final int height;
    private String text = "";
    private int maxStringLength = 32;
    private int cursorCounter;
    private boolean enableBackgroundDrawing = true;
    private boolean canLoseFocus = true;
    private boolean isFocused;
    private boolean isEnabled = true;
    private int lineScrollOffset;
    private int cursorPosition;
    private int selectionEnd;
    private int enabledColor = 14737632;
    private int disabledColor = 7368816;
    private boolean visible = true;
    private GuiPageButtonList.GuiResponder guiResponder;
    private Predicate<String> validator = Predicates.alwaysTrue();

    public GuiTextField(int componentId, FontRenderer fontrendererObj, int x, int y, int par5Width, int par6Height)
    {
        this.id = componentId;
        this.fontRendererInstance = fontrendererObj;
        this.xPosition = x;
        this.yPosition = y;
        this.width = par5Width;
        this.height = par6Height;
    }

    /**
     * Sets the GuiResponder associated with this text box.
     */
    public void setGuiResponder(GuiPageButtonList.GuiResponder guiResponderIn)
    {
        this.guiResponder = guiResponderIn;
    }

    public void updateCursorCounter()
    {
        this.cursorCounter++;
    }

    public void setText(String textIn)
    {
        if (this.validator.apply(textIn))
        {
            if (textIn.length() > this.maxStringLength)
            {
                this.text = textIn.substring(0, this.maxStringLength);
            }
            else
            {
                this.text = textIn;
            }

            this.setCursorPositionEnd();
        }
    }

    public String getText()
    {
        return this.text;
    }

    public String getSelectedText()
    {
        int startIndex = this.cursorPosition < this.selectionEnd ? this.cursorPosition : this.selectionEnd;
        int endIndex = this.cursorPosition < this.selectionEnd ? this.selectionEnd : this.cursorPosition;
        return this.text.substring(startIndex, endIndex);
    }

    public void setValidator(Predicate<String> theValidator)
    {
        this.validator = theValidator;
    }

    public void writeText(String textToWrite)
    {
        String text = "";
        String string = ChatAllowedCharacters.filterAllowedCharacters(textToWrite);
        int startIndex = this.cursorPosition < this.selectionEnd ? this.cursorPosition : this.selectionEnd;
        int endIndex = this.cursorPosition < this.selectionEnd ? this.selectionEnd : this.cursorPosition;
        int availableLength = this.maxStringLength - this.text.length() - (startIndex - endIndex);
        int insertedLength = 0;

        if (this.text.length() > 0)
        {
            text = text + this.text.substring(0, startIndex);
        }

        if (availableLength < string.length())
        {
            text = text + string.substring(0, availableLength);
            insertedLength = availableLength;
        }
        else
        {
            text = text + string;
            insertedLength = string.length();
        }

        if (this.text.length() > 0 && endIndex < this.text.length())
        {
            text = text + this.text.substring(endIndex);
        }

        if (this.validator.apply(text))
        {
            this.text = text;
            this.moveCursorBy(startIndex - this.selectionEnd + insertedLength);

            if (this.guiResponder != null)
            {
                this.guiResponder.onTextChanged(this.id, this.text);
            }
        }
    }

    public void deleteWords(int num)
    {
        if (this.text.length() != 0)
        {
            if (this.selectionEnd != this.cursorPosition)
            {
                this.writeText("");
            }
            else
            {
                this.deleteFromCursor(this.getNthWordFromCursor(num) - this.cursorPosition);
            }
        }
    }

    public void deleteFromCursor(int num)
    {
        if (this.text.length() != 0)
        {
            if (this.selectionEnd != this.cursorPosition)
            {
                this.writeText("");
            }
            else
            {
                boolean isBackward = num < 0;
                int startIndex = isBackward ? this.cursorPosition + num : this.cursorPosition;
                int endIndex = isBackward ? this.cursorPosition : this.cursorPosition + num;
                String text = "";

                if (startIndex >= 0)
                {
                    text = this.text.substring(0, startIndex);
                }

                if (endIndex < this.text.length())
                {
                    text = text + this.text.substring(endIndex);
                }

                if (this.validator.apply(text))
                {
                    this.text = text;

                    if (isBackward)
                    {
                        this.moveCursorBy(num);
                    }

                    if (this.guiResponder != null)
                    {
                        this.guiResponder.onTextChanged(this.id, this.text);
                    }
                }
            }
        }
    }

    public int getId()
    {
        return this.id;
    }

    public int getNthWordFromCursor(int numWords)
    {
        return this.getNthWordFromPos(numWords, this.getCursorPosition());
    }

    public int getNthWordFromPos(int n, int pos)
    {
        return this.getNthWordFromPosWS(n, pos, true);
    }

    /**
     * Like getNthWordFromPos (which wraps this), but adds option for skipping consecutive spaces
     */
    public int getNthWordFromPosWS(int n, int pos, boolean skipWs)
    {
        int resultPos = pos;
        boolean isBackward = n < 0;
        int wordCount = Math.abs(n);

        for (int index = 0; index < wordCount; index++)
        {
            if (!isBackward)
            {
                int textLength = this.text.length();
                resultPos = this.text.indexOf(32, resultPos);

                if (resultPos == -1)
                {
                    resultPos = textLength;
                }
                else
                {
                    while (skipWs && resultPos < textLength && this.text.charAt(resultPos) == ' ')
                    {
                        resultPos++;
                    }
                }
            }
            else
            {
                while (skipWs && resultPos > 0 && this.text.charAt(resultPos - 1) == ' ')
                {
                    resultPos--;
                }

                while (resultPos > 0 && this.text.charAt(resultPos - 1) != ' ')
                {
                    resultPos--;
                }
            }
        }

        return resultPos;
    }

    public void moveCursorBy(int num)
    {
        this.setCursorPosition(this.selectionEnd + num);
    }

    public void setCursorPosition(int pos)
    {
        this.cursorPosition = pos;
        int textLength = this.text.length();
        this.cursorPosition = MathHelper.clamp_int(this.cursorPosition, 0, textLength);
        this.setSelectionPos(this.cursorPosition);
    }

    public void setCursorPositionZero()
    {
        this.setCursorPosition(0);
    }

    public void setCursorPositionEnd()
    {
        this.setCursorPosition(this.text.length());
    }

    public boolean textboxKeyTyped(char typedChar, int keyCode)
    {
        if (!this.isFocused)
        {
            return false;
        }

        if (GuiScreen.isKeyComboCtrlA(keyCode))
        {
            this.setCursorPositionEnd();
            this.setSelectionPos(0);
            return true;
        }

        if (GuiScreen.isKeyComboCtrlC(keyCode))
        {
            GuiScreen.setClipboardString(this.getSelectedText());
            return true;
        }

        if (GuiScreen.isKeyComboCtrlV(keyCode))
        {
            if (this.isEnabled)
            {
                this.writeText(GuiScreen.getClipboardString());
            }

            return true;
        }
        else if (GuiScreen.isKeyComboCtrlX(keyCode))
        {
            GuiScreen.setClipboardString(this.getSelectedText());

            if (this.isEnabled)
            {
                this.writeText("");
            }

            return true;
        }
        else
        {
            switch (keyCode)
            {
                case 14:
                    if (GuiScreen.isCtrlKeyDown())
                    {
                        if (this.isEnabled)
                        {
                            this.deleteWords(-1);
                        }
                    }
                    else if (this.isEnabled)
                    {
                        this.deleteFromCursor(-1);
                    }

                    return true;

                case 199:
                    if (GuiScreen.isShiftKeyDown())
                    {
                        this.setSelectionPos(0);
                    }
                    else
                    {
                        this.setCursorPositionZero();
                    }

                    return true;

                case 203:
                    if (GuiScreen.isShiftKeyDown())
                    {
                        if (GuiScreen.isCtrlKeyDown())
                        {
                            this.setSelectionPos(this.getNthWordFromPos(-1, this.getSelectionEnd()));
                        }
                        else
                        {
                            this.setSelectionPos(this.getSelectionEnd() - 1);
                        }
                    }
                    else if (GuiScreen.isCtrlKeyDown())
                    {
                        this.setCursorPosition(this.getNthWordFromCursor(-1));
                    }
                    else
                    {
                        this.moveCursorBy(-1);
                    }

                    return true;

                case 205:
                    if (GuiScreen.isShiftKeyDown())
                    {
                        if (GuiScreen.isCtrlKeyDown())
                        {
                            this.setSelectionPos(this.getNthWordFromPos(1, this.getSelectionEnd()));
                        }
                        else
                        {
                            this.setSelectionPos(this.getSelectionEnd() + 1);
                        }
                    }
                    else if (GuiScreen.isCtrlKeyDown())
                    {
                        this.setCursorPosition(this.getNthWordFromCursor(1));
                    }
                    else
                    {
                        this.moveCursorBy(1);
                    }

                    return true;

                case 207:
                    if (GuiScreen.isShiftKeyDown())
                    {
                        this.setSelectionPos(this.text.length());
                    }
                    else
                    {
                        this.setCursorPositionEnd();
                    }

                    return true;

                case 211:
                    if (GuiScreen.isCtrlKeyDown())
                    {
                        if (this.isEnabled)
                        {
                            this.deleteWords(1);
                        }
                    }
                    else if (this.isEnabled)
                    {
                        this.deleteFromCursor(1);
                    }

                    return true;

                default:
                    if (ChatAllowedCharacters.isAllowedCharacter(typedChar))
                    {
                        if (this.isEnabled)
                        {
                            this.writeText(Character.toString(typedChar));
                        }

                        return true;
                    }
                    else
                    {
                        return false;
                    }
            }
        }
    }

    public void mouseClicked(int mouseX, int mouseY, int mouseButton)
    {
        boolean isFocusedIn = mouseX >= this.xPosition
                       && mouseX < this.xPosition + this.width
                       && mouseY >= this.yPosition
                       && mouseY < this.yPosition + this.height;

        if (this.canLoseFocus)
        {
            this.setFocused(isFocusedIn);
        }

        if (this.isFocused && isFocusedIn && mouseButton == 0)
        {
            int width = mouseX - this.xPosition;

            if (this.enableBackgroundDrawing)
            {
                width -= 4;
            }

            String text = this.fontRendererInstance.trimStringToWidth(this.text.substring(this.lineScrollOffset), this.getWidth());
            this.setCursorPosition(this.fontRendererInstance.trimStringToWidth(text, width).length() + this.lineScrollOffset);
        }
    }

    public void drawTextBox()
    {
        if (this.getVisible())
        {
            if (this.getEnableBackgroundDrawing())
            {
                // The 26.3 text field: a gray edge, white while it has the focus.
                drawRect(
                    this.xPosition - 1,
                    this.yPosition - 1,
                    this.xPosition + this.width + 1,
                    this.yPosition + this.height + 1,
                    this.isFocused ? -1 : -6250336
                );
                drawRect(
                    this.xPosition, this.yPosition, this.xPosition + this.width, this.yPosition + this.height, -16777216
                );
            }

            int color = this.isEnabled ? this.enabledColor : this.disabledColor;
            int cursorOffset = this.cursorPosition - this.lineScrollOffset;
            int selectionOffset = this.selectionEnd - this.lineScrollOffset;
            String string = this.fontRendererInstance.trimStringToWidth(this.text.substring(this.lineScrollOffset), this.getWidth());
            boolean isCursorInView = cursorOffset >= 0 && cursorOffset <= string.length();
            boolean shouldDrawCursor = this.isFocused && this.cursorCounter / 6 % 2 == 0 && isCursorInView;
            int textLeft = this.enableBackgroundDrawing ? this.xPosition + 4 : this.xPosition;
            int y = this.enableBackgroundDrawing ? this.yPosition + (this.height - 8) / 2 : this.yPosition;
            int x = textLeft;

            if (selectionOffset > string.length())
            {
                selectionOffset = string.length();
            }

            if (string.length() > 0)
            {
                String text = isCursorInView ? string.substring(0, cursorOffset) : string;
                x = this.fontRendererInstance.drawStringWithShadow(text, x, y, color);
            }

            boolean useLineCursor = this.cursorPosition < this.text.length() || this.text.length() >= this.getMaxStringLength();
            int left = x;

            if (!isCursorInView)
            {
                left = cursorOffset > 0 ? textLeft + this.width : textLeft;
            }
            else if (useLineCursor)
            {
                left--;
                x--;
            }

            if (string.length() > 0 && isCursorInView && cursorOffset < string.length())
            {
                x = this.fontRendererInstance.drawStringWithShadow(string.substring(cursorOffset), x, y, color);
            }

            if (shouldDrawCursor)
            {
                if (useLineCursor)
                {
                    Gui.drawRect(left, y - 1, left + 1, y + 1 + this.fontRendererInstance.FONT_HEIGHT, -3092272);
                }
                else
                {
                    this.fontRendererInstance.drawStringWithShadow("_", left, y, color);
                }
            }

            if (selectionOffset != cursorOffset)
            {
                int selectionEndX = textLeft + this.fontRendererInstance.getStringWidth(string.substring(0, selectionOffset));
                this.drawCursorVertical(left, y - 1, selectionEndX - 1, y + 1 + this.fontRendererInstance.FONT_HEIGHT);
            }
        }
    }

    private void drawCursorVertical(int startX, int startY, int endX, int endY)
    {
        if (startX < endX)
        {
            int previousStartX = startX;
            startX = endX;
            endX = previousStartX;
        }

        if (startY < endY)
        {
            int previousStartY = startY;
            startY = endY;
            endY = previousStartY;
        }

        if (endX > this.xPosition + this.width)
        {
            endX = this.xPosition + this.width;
        }

        if (startX > this.xPosition + this.width)
        {
            startX = this.xPosition + this.width;
        }

        Tessellator instance = Tessellator.getInstance();
        WorldRenderer worldRenderer = instance.getWorldRenderer();
        GlStateManager.color(0.0F, 0.0F, 255.0F, 255.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableColorLogic();
        GlStateManager.colorLogicOp(5387);
        worldRenderer.begin(7, DefaultVertexFormats.POSITION);
        worldRenderer.pos(startX, endY, 0.0).endVertex();
        worldRenderer.pos(endX, endY, 0.0).endVertex();
        worldRenderer.pos(endX, startY, 0.0).endVertex();
        worldRenderer.pos(startX, startY, 0.0).endVertex();
        instance.draw();
        GlStateManager.disableColorLogic();
        GlStateManager.enableTexture2D();
    }

    public void setMaxStringLength(int length)
    {
        this.maxStringLength = length;

        if (this.text.length() > length)
        {
            this.text = this.text.substring(0, length);
        }
    }

    public int getMaxStringLength()
    {
        return this.maxStringLength;
    }

    public int getCursorPosition()
    {
        return this.cursorPosition;
    }

    public boolean getEnableBackgroundDrawing()
    {
        return this.enableBackgroundDrawing;
    }

    public void setEnableBackgroundDrawing(boolean enableBackgroundDrawingIn)
    {
        this.enableBackgroundDrawing = enableBackgroundDrawingIn;
    }

    public void setTextColor(int color)
    {
        this.enabledColor = color;
    }

    public void setDisabledTextColour(int color)
    {
        this.disabledColor = color;
    }

    public void setFocused(boolean isFocusedIn)
    {
        if (isFocusedIn && !this.isFocused)
        {
            this.cursorCounter = 0;
        }

        this.isFocused = isFocusedIn;
    }

    public boolean isFocused()
    {
        return this.isFocused;
    }

    public void setEnabled(boolean enabled)
    {
        this.isEnabled = enabled;
    }

    public int getSelectionEnd()
    {
        return this.selectionEnd;
    }

    public int getWidth()
    {
        return this.getEnableBackgroundDrawing() ? this.width - 8 : this.width;
    }

    public void setSelectionPos(int position)
    {
        int lineScrollOffset = this.text.length();

        if (position > lineScrollOffset)
        {
            position = lineScrollOffset;
        }

        if (position < 0)
        {
            position = 0;
        }

        this.selectionEnd = position;

        if (this.fontRendererInstance != null)
        {
            if (this.lineScrollOffset > lineScrollOffset)
            {
                this.lineScrollOffset = lineScrollOffset;
            }

            int width = this.getWidth();
            String string = this.fontRendererInstance.trimStringToWidth(this.text.substring(this.lineScrollOffset), width);
            int visibleEnd = string.length() + this.lineScrollOffset;

            if (position == this.lineScrollOffset)
            {
                this.lineScrollOffset = this.lineScrollOffset - this.fontRendererInstance.trimStringToWidth(this.text, width, true).length();
            }

            if (position > visibleEnd)
            {
                this.lineScrollOffset += position - visibleEnd;
            }
            else if (position <= this.lineScrollOffset)
            {
                this.lineScrollOffset = this.lineScrollOffset - (this.lineScrollOffset - position);
            }

            this.lineScrollOffset = MathHelper.clamp_int(this.lineScrollOffset, 0, lineScrollOffset);
        }
    }

    public void setCanLoseFocus(boolean canLoseFocusIn)
    {
        this.canLoseFocus = canLoseFocusIn;
    }

    public boolean getVisible()
    {
        return this.visible;
    }

    public void setVisible(boolean isVisible)
    {
        this.visible = isVisible;
    }
}
