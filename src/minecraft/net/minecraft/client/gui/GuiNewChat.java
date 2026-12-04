package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiNewChat extends Gui
{
    private static final Logger logger = LogManager.getLogger();
    private final Minecraft mc;
    private final List<String> sentMessages = Lists.newArrayList();
    private final List<ChatLine> chatLines = Lists.newArrayList();
    private final List<ChatLine> drawnChatLines = Lists.newArrayList();
    private int scrollPos;
    private boolean isScrolled;

    public GuiNewChat(Minecraft mcIn)
    {
        this.mc = mcIn;
    }

    public void drawChat(int updateCounter)
    {
        if (this.mc.gameSettings.chatVisibility != EntityPlayer.EnumChatVisibility.HIDDEN)
        {
            int lineCount = this.getLineCount();
            boolean isChatOpen = false;
            int drawnLineCount = 0;
            int size = this.drawnChatLines.size();
            float chatOpacity = this.mc.gameSettings.chatOpacity * 0.9F + 0.1F;

            if (size > 0)
            {
                if (this.getChatOpen())
                {
                    isChatOpen = true;
                }

                float chatScale = this.getChatScale();
                int scaledChatWidth = MathHelper.ceiling_float_int(this.getChatWidth() / chatScale);
                GlStateManager.pushMatrix();
                GlStateManager.translate(2.0F, 20.0F, 0.0F);
                GlStateManager.scale(chatScale, chatScale, 1.0F);

                for (int index = 0; index + this.scrollPos < this.drawnChatLines.size() && index < lineCount; index++)
                {
                    ChatLine chatLine = this.drawnChatLines.get(index + this.scrollPos);

                    if (chatLine != null)
                    {
                        int lineAge = updateCounter - chatLine.getUpdatedCounter();

                        if (lineAge < 200 || isChatOpen)
                        {
                            double fadeFactor = lineAge / 200.0;
                            fadeFactor = 1.0 - fadeFactor;
                            fadeFactor *= 10.0;
                            fadeFactor = MathHelper.clamp_double(fadeFactor, 0.0, 1.0);
                            fadeFactor *= fadeFactor;
                            int lineAlpha = (int)(255.0 * fadeFactor);

                            if (isChatOpen)
                            {
                                lineAlpha = 255;
                            }

                            lineAlpha = (int)(lineAlpha * chatOpacity);
                            drawnLineCount++;

                            if (lineAlpha > 3)
                            {
                                int left = 0;
                                int bottom = -index * 9;
                                drawRect(left, bottom - 9, left + scaledChatWidth + 4, bottom, lineAlpha / 2 << 24);
                                String formattedText = chatLine.getChatComponent().getFormattedText();
                                GlStateManager.enableBlend();
                                this.mc.fontRendererObj.drawStringWithShadow(formattedText, left, bottom - 8, 16777215 + (lineAlpha << 24));
                                GlStateManager.disableAlpha();
                                GlStateManager.disableBlend();
                            }
                        }
                    }
                }

                if (isChatOpen)
                {
                    int fontHeight = this.mc.fontRendererObj.FONT_HEIGHT;
                    GlStateManager.translate(-3.0F, 0.0F, 0.0F);
                    int totalHeight = size * fontHeight + size;
                    int visibleHeight = drawnLineCount * fontHeight + drawnLineCount;
                    int scrollBarOffset = this.scrollPos * visibleHeight / size;
                    int scrollBarLength = visibleHeight * visibleHeight / totalHeight;

                    if (totalHeight != visibleHeight)
                    {
                        int scrollBarAlpha = scrollBarOffset > 0 ? 170 : 96;
                        int scrollBarColor = this.isScrolled ? 13382451 : 3355562;
                        drawRect(0, -scrollBarOffset, 2, -scrollBarOffset - scrollBarLength, scrollBarColor + (scrollBarAlpha << 24));
                        drawRect(2, -scrollBarOffset, 1, -scrollBarOffset - scrollBarLength, 13421772 + (scrollBarAlpha << 24));
                    }
                }

                GlStateManager.popMatrix();
            }
        }
    }

    public void clearChatMessages()
    {
        this.drawnChatLines.clear();
        this.chatLines.clear();
        this.sentMessages.clear();
    }

    public void printChatMessage(IChatComponent chatComponent)
    {
        this.printChatMessageWithOptionalDeletion(chatComponent, 0);
    }

    public void printChatMessageWithOptionalDeletion(IChatComponent chatComponent, int chatLineId)
    {
        this.setChatLine(chatComponent, chatLineId, this.mc.ingameGUI.getUpdateCounter(), false);
        logger.info("[CHAT] " + chatComponent.getUnformattedText());
    }

    private void setChatLine(IChatComponent chatComponent, int chatLineId, int updateCounter, boolean displayOnly)
    {
        if (chatLineId != 0)
        {
            this.deleteChatLine(chatLineId);
        }

        int maxTextLenght = MathHelper.floor_float(this.getChatWidth() / this.getChatScale());
        List<IChatComponent> list = GuiUtilRenderComponents.splitText(chatComponent, maxTextLenght, this.mc.fontRendererObj, false, false);
        boolean chatOpen = this.getChatOpen();

        for (IChatComponent lineComponent : list)
        {
            if (chatOpen && this.scrollPos > 0)
            {
                this.isScrolled = true;
                this.scroll(1);
            }

            this.drawnChatLines.add(0, new ChatLine(updateCounter, lineComponent, chatLineId));
        }

        while (this.drawnChatLines.size() > 100)
        {
            this.drawnChatLines.remove(this.drawnChatLines.size() - 1);
        }

        if (!displayOnly)
        {
            this.chatLines.add(0, new ChatLine(updateCounter, chatComponent, chatLineId));

            while (this.chatLines.size() > 100)
            {
                this.chatLines.remove(this.chatLines.size() - 1);
            }
        }
    }

    public void refreshChat()
    {
        this.drawnChatLines.clear();
        this.resetScroll();

        for (int index = this.chatLines.size() - 1; index >= 0; index--)
        {
            ChatLine chatLine = this.chatLines.get(index);
            this.setChatLine(chatLine.getChatComponent(), chatLine.getChatLineID(), chatLine.getUpdatedCounter(), true);
        }
    }

    public List<String> getSentMessages()
    {
        return this.sentMessages;
    }

    public void addToSentMessages(String message)
    {
        if (this.sentMessages.isEmpty() || !this.sentMessages.get(this.sentMessages.size() - 1).equals(message))
        {
            this.sentMessages.add(message);
        }
    }

    public void resetScroll()
    {
        this.scrollPos = 0;
        this.isScrolled = false;
    }

    public void scroll(int amount)
    {
        this.scrollPos += amount;
        int size = this.drawnChatLines.size();

        if (this.scrollPos > size - this.getLineCount())
        {
            this.scrollPos = size - this.getLineCount();
        }

        if (this.scrollPos <= 0)
        {
            this.scrollPos = 0;
            this.isScrolled = false;
        }
    }

    public IChatComponent getChatComponent(int mouseX, int mouseY)
    {
        if (!this.getChatOpen())
        {
            return null;
        }

        ScaledResolution scaledResolution = new ScaledResolution(this.mc);
        int scaleFactor = scaledResolution.getScaleFactor();
        float chatScale = this.getChatScale();
        int chatX = mouseX / scaleFactor - 3;
        int chatY = mouseY / scaleFactor - 27;
        chatX = MathHelper.floor_float(chatX / chatScale);
        chatY = MathHelper.floor_float(chatY / chatScale);

        if (chatX >= 0 && chatY >= 0)
        {
            int visibleLines = Math.min(this.getLineCount(), this.drawnChatLines.size());

            if (chatX <= MathHelper.floor_float(this.getChatWidth() / this.getChatScale()) && chatY < this.mc.fontRendererObj.FONT_HEIGHT * visibleLines + visibleLines)
            {
                int lineIndex = chatY / this.mc.fontRendererObj.FONT_HEIGHT + this.scrollPos;

                if (lineIndex >= 0 && lineIndex < this.drawnChatLines.size())
                {
                    ChatLine chatLine = this.drawnChatLines.get(lineIndex);
                    int accumulatedWidth = 0;

                    for (IChatComponent chatComponent : chatLine.getChatComponent())
                    {
                        if (chatComponent instanceof ChatComponentText)
                        {
                            accumulatedWidth += this.mc
                                  .fontRendererObj
                                  .getStringWidth(GuiUtilRenderComponents.removeTextColorsIfConfigured(((ChatComponentText)chatComponent).getChatComponentText_TextValue(), false));

                            if (accumulatedWidth > chatX)
                            {
                                return chatComponent;
                            }
                        }
                    }
                }

                return null;
            }
            else
            {
                return null;
            }
        }
        else
        {
            return null;
        }
    }

    public boolean getChatOpen()
    {
        return this.mc.currentScreen instanceof GuiChat;
    }

    public void deleteChatLine(int id)
    {
        Iterator<ChatLine> iterator = this.drawnChatLines.iterator();

        while (iterator.hasNext())
        {
            ChatLine chatLine = iterator.next();

            if (chatLine.getChatLineID() == id)
            {
                iterator.remove();
            }
        }

        iterator = this.chatLines.iterator();

        while (iterator.hasNext())
        {
            ChatLine savedChatLine = iterator.next();

            if (savedChatLine.getChatLineID() == id)
            {
                iterator.remove();
                break;
            }
        }
    }

    public int getChatWidth()
    {
        return calculateChatboxWidth(this.mc.gameSettings.chatWidth);
    }

    public int getChatHeight()
    {
        return calculateChatboxHeight(this.getChatOpen() ? this.mc.gameSettings.chatHeightFocused : this.mc.gameSettings.chatHeightUnfocused);
    }

    public float getChatScale()
    {
        return this.mc.gameSettings.chatScale;
    }

    public static int calculateChatboxWidth(float scale)
    {
        int maxWidth = 320;
        int minWidth = 40;
        return MathHelper.floor_float(scale * (maxWidth - minWidth) + minWidth);
    }

    public static int calculateChatboxHeight(float scale)
    {
        int maxHeight = 180;
        int minHeight = 20;
        return MathHelper.floor_float(scale * (maxHeight - minHeight) + minHeight);
    }

    public int getLineCount()
    {
        return this.getChatHeight() / 9;
    }
}
