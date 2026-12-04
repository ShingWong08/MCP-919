package net.minecraft.client.gui;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import net.minecraft.client.resources.I18n;
import net.minecraft.command.server.CommandBlockLogic;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.client.platform.Keyboard;

public class GuiCommandBlock extends GuiScreen
{
    /** Logger for the command block screen (declared but unused). */
    private static final Logger logger = LogManager.getLogger();
    private GuiTextField commandTextField;
    private GuiTextField previousOutputTextField;
    private final CommandBlockLogic localCommandBlock;
    private GuiButton doneBtn;
    private GuiButton cancelBtn;
    private GuiButton outputBtn;
    private boolean trackOutput;

    public GuiCommandBlock(CommandBlockLogic commandBlockLogic)
    {
        this.localCommandBlock = commandBlockLogic;
    }

    @Override
    public void updateScreen()
    {
        this.commandTextField.updateCursorCounter();
    }

    @Override
    public void initGui()
    {
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        this.buttonList
        .add(
            this.doneBtn = new GuiButton(
            0, this.width / 2 - 4 - 150, this.height / 4 + 120 + 12, 150, 20, I18n.format("gui.done")
        )
        );
        this.buttonList
        .add(
            this.cancelBtn = new GuiButton(1, this.width / 2 + 4, this.height / 4 + 120 + 12, 150, 20, I18n.format("gui.cancel"))
        );
        this.buttonList.add(this.outputBtn = new GuiButton(4, this.width / 2 + 150 - 20, 150, 20, 20, "O"));
        this.commandTextField = new GuiTextField(2, this.fontRendererObj, this.width / 2 - 150, 50, 300, 20);
        this.commandTextField.setMaxStringLength(32767);
        this.commandTextField.setFocused(true);
        this.commandTextField.setText(this.localCommandBlock.getCommand());
        this.previousOutputTextField = new GuiTextField(3, this.fontRendererObj, this.width / 2 - 150, 150, 276, 20);
        this.previousOutputTextField.setMaxStringLength(32767);
        this.previousOutputTextField.setEnabled(false);
        this.previousOutputTextField.setText("-");
        this.trackOutput = this.localCommandBlock.shouldTrackOutput();
        this.updateCmdOutput();
        this.doneBtn.enabled = this.commandTextField.getText().trim().length() > 0;
    }

    @Override
    public void onGuiClosed()
    {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        if (button.enabled)
        {
            if (button.id == 1)
            {
                this.localCommandBlock.setTrackOutput(this.trackOutput);
                this.mc.displayGuiScreen(null);
            }
            else if (button.id == 0)
            {
                PacketBuffer packetBuffer = new PacketBuffer(Unpooled.buffer());
                packetBuffer.writeByte(this.localCommandBlock.getCommandBlockType());
                this.localCommandBlock.writeIdentifierToBuffer(packetBuffer);
                packetBuffer.writeString(this.commandTextField.getText());
                packetBuffer.writeBoolean(this.localCommandBlock.shouldTrackOutput());
                this.mc.getNetHandler().addToSendQueue(new C17PacketCustomPayload("MC|AdvCdm", packetBuffer));

                if (!this.localCommandBlock.shouldTrackOutput())
                {
                    this.localCommandBlock.setLastOutput(null);
                }

                this.mc.displayGuiScreen(null);
            }
            else if (button.id == 4)
            {
                this.localCommandBlock.setTrackOutput(!this.localCommandBlock.shouldTrackOutput());
                this.updateCmdOutput();
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException
    {
        this.commandTextField.textboxKeyTyped(typedChar, keyCode);
        this.previousOutputTextField.textboxKeyTyped(typedChar, keyCode);
        this.doneBtn.enabled = this.commandTextField.getText().trim().length() > 0;

        if (keyCode == 28 || keyCode == 156)
        {
            this.actionPerformed(this.doneBtn);
        }
        else if (keyCode == 1)
        {
            this.actionPerformed(this.cancelBtn);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException
    {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        this.commandTextField.mouseClicked(mouseX, mouseY, mouseButton);
        this.previousOutputTextField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj, I18n.format("advMode.setCommand"), this.width / 2, 20, 16777215);
        this.drawString(this.fontRendererObj, I18n.format("advMode.command"), this.width / 2 - 150, 37, 10526880);
        this.commandTextField.drawTextBox();
        int y = 75;
        int lineIndex = 0;
        this.drawString(
            this.fontRendererObj, I18n.format("advMode.nearestPlayer"), this.width / 2 - 150, y + lineIndex++ * this.fontRendererObj.FONT_HEIGHT, 10526880
        );
        this.drawString(
            this.fontRendererObj, I18n.format("advMode.randomPlayer"), this.width / 2 - 150, y + lineIndex++ * this.fontRendererObj.FONT_HEIGHT, 10526880
        );
        this.drawString(
            this.fontRendererObj, I18n.format("advMode.allPlayers"), this.width / 2 - 150, y + lineIndex++ * this.fontRendererObj.FONT_HEIGHT, 10526880
        );
        this.drawString(
            this.fontRendererObj, I18n.format("advMode.allEntities"), this.width / 2 - 150, y + lineIndex++ * this.fontRendererObj.FONT_HEIGHT, 10526880
        );
        this.drawString(this.fontRendererObj, "", this.width / 2 - 150, y + lineIndex++ * this.fontRendererObj.FONT_HEIGHT, 10526880);

        if (this.previousOutputTextField.getText().length() > 0)
        {
            y += lineIndex * this.fontRendererObj.FONT_HEIGHT + 16;
            this.drawString(this.fontRendererObj, I18n.format("advMode.previousOutput"), this.width / 2 - 150, y, 10526880);
            this.previousOutputTextField.drawTextBox();
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void updateCmdOutput()
    {
        if (this.localCommandBlock.shouldTrackOutput())
        {
            this.outputBtn.displayString = "O";

            if (this.localCommandBlock.getLastOutput() != null)
            {
                this.previousOutputTextField.setText(this.localCommandBlock.getLastOutput().getUnformattedText());
            }
        }
        else
        {
            this.outputBtn.displayString = "X";
            this.previousOutputTextField.setText("-");
        }
    }
}
