package net.minecraft.client.gui;

import java.io.IOException;
import net.minecraft.client.gui.achievement.GuiAchievements;
import net.minecraft.client.gui.achievement.GuiStats;
import net.minecraft.client.resources.I18n;

public class GuiIngameMenu extends GuiScreen
{
    /**
     * 26.3 lays the pause menu out as a two column grid: 4 pixels around each button, a 50 pixel gap above the
     * first row for the title, full rows 204 wide and halves 98 wide. With 1.8.9's buttons it is 212 by 142.
     */
    private static final int GRID_WIDTH = 212;
    private static final int GRID_HEIGHT = 142;
    private int saveStep;
    private int visibleTime;

    /**
     * Place the 1.8.9 pause buttons on the 26.3 grid, centred across the screen and a quarter of the way down.
     */
    @Override
    public void initGui()
    {
        this.saveStep = 0;
        this.buttonList.clear();
        int left = (this.width - GRID_WIDTH) / 2 + 4;
        int right = left + 106;
        int top = (this.height - GRID_HEIGHT) / 4;
        this.buttonList.add(new GuiButton(4, left, top + 50, 204, 20, I18n.format("menu.returnToGame")));
        this.buttonList.add(new GuiButton(5, left, top + 74, 98, 20, I18n.format("gui.achievements")));
        this.buttonList.add(new GuiButton(6, right, top + 74, 98, 20, I18n.format("gui.stats")));
        this.buttonList.add(new GuiButton(0, left, top + 98, 98, 20, I18n.format("menu.options")));
        GuiButton shareToLanButton = new GuiButton(7, right, top + 98, 98, 20, I18n.format("menu.shareToLan"));
        shareToLanButton.enabled = this.mc.isSingleplayer() && !this.mc.getIntegratedServer().getPublic();
        this.buttonList.add(shareToLanButton);
        String quitText = I18n.format(this.mc.isIntegratedServerRunning() ? "menu.returnToMenu" : "menu.disconnect");
        this.buttonList.add(new GuiButton(1, left, top + 122, 204, 20, quitText));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException
    {
        switch (button.id)
        {
            case 0:
                this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings));
                break;

            case 1:
                boolean isIntegratedServerRunning = this.mc.isIntegratedServerRunning();
                button.enabled = false;
                this.mc.theWorld.sendQuittingDisconnectingPacket();
                this.mc.loadWorld(null);

                if (isIntegratedServerRunning)
                {
                    this.mc.displayGuiScreen(new GuiMainMenu());
                }
                else
                {
                    this.mc.displayGuiScreen(new GuiMultiplayer(new GuiMainMenu()));
                }

            case 2:
            case 3:
            default:
                break;

            case 4:
                this.mc.displayGuiScreen(null);
                this.mc.setIngameFocus();
                break;

            case 5:
                this.mc.displayGuiScreen(new GuiAchievements(this, this.mc.thePlayer.getStatFileWriter()));
                break;

            case 6:
                this.mc.displayGuiScreen(new GuiStats(this, this.mc.thePlayer.getStatFileWriter()));
                break;

            case 7:
                this.mc.displayGuiScreen(new GuiShareToLan(this));
        }
    }

    @Override
    public void updateScreen()
    {
        super.updateScreen();
        this.visibleTime++;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj, I18n.format("menu.game"), this.width / 2, 40, 16777215);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
