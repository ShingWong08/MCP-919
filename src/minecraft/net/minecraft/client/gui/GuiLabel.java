package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;

public class GuiLabel extends Gui
{
    protected int width = 200;
    protected int height = 20;
    public int x;
    public int y;
    private List<String> labels;
    public int id;
    private boolean centered;
    public boolean visible = true;
    private boolean labelBgEnabled;
    private int textColor;
    private int backColor;
    private int ulColor;
    private int brColor;
    private FontRenderer fontRenderer;
    private int border;

    public GuiLabel(FontRenderer fontRendererObj, int labelId, int xIn, int yIn, int widthIn, int heightIn, int colorIn)
    {
        this.fontRenderer = fontRendererObj;
        this.id = labelId;
        this.x = xIn;
        this.y = yIn;
        this.width = widthIn;
        this.height = heightIn;
        this.labels = Lists.newArrayList();
        this.centered = false;
        this.labelBgEnabled = false;
        this.textColor = colorIn;
        this.backColor = -1;
        this.ulColor = -1;
        this.brColor = -1;
        this.border = 0;
    }

    public void addLine(String translateKey)
    {
        this.labels.add(I18n.format(translateKey));
    }

    public GuiLabel setCentered()
    {
        this.centered = true;
        return this;
    }

    public void drawLabel(Minecraft mc, int mouseX, int mouseY)
    {
        if (this.visible)
        {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            this.drawLabelBackground(mc, mouseX, mouseY);
            int centerY = this.y + this.height / 2 + this.border / 2;
            int textTop = centerY - this.labels.size() * 10 / 2;

            for (int index = 0; index < this.labels.size(); index++)
            {
                if (this.centered)
                {
                    this.drawCenteredString(
                        this.fontRenderer, this.labels.get(index), this.x + this.width / 2, textTop + index * 10, this.textColor
                    );
                }
                else
                {
                    this.drawString(this.fontRenderer, this.labels.get(index), this.x, textTop + index * 10, this.textColor);
                }
            }
        }
    }

    protected void drawLabelBackground(Minecraft mcIn, int mouseX, int mouseY)
    {
        if (this.labelBgEnabled)
        {
            int backgroundWidth = this.width + this.border * 2;
            int backgroundHeight = this.height + this.border * 2;
            int left = this.x - this.border;
            int top = this.y - this.border;
            drawRect(left, top, left + backgroundWidth, top + backgroundHeight, this.backColor);
            this.drawHorizontalLine(left, left + backgroundWidth, top, this.ulColor);
            this.drawHorizontalLine(left, left + backgroundWidth, top + backgroundHeight, this.brColor);
            this.drawVerticalLine(left, top, top + backgroundHeight, this.ulColor);
            this.drawVerticalLine(left + backgroundWidth, top, top + backgroundHeight, this.brColor);
        }
    }
}
