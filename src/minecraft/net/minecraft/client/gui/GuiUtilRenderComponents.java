package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public class GuiUtilRenderComponents
{
    public static String removeTextColorsIfConfigured(String text, boolean forceColor)
    {
        return !forceColor && !Minecraft.getMinecraft().gameSettings.chatColours ? EnumChatFormatting.getTextWithoutFormattingCodes(text) : text;
    }

    public static List<IChatComponent> splitText(
        IChatComponent textComponent, int maxTextLenght, FontRenderer fontRendererIn, boolean trimSpace, boolean forceTextColor
    )
    {
        int lineWidth = 0;
        IChatComponent chatComponent = new ChatComponentText("");
        List<IChatComponent> list = Lists.newArrayList();
        List<IChatComponent> pendingComponents = Lists.newArrayList(textComponent);

        for (int index = 0; index < pendingComponents.size(); index++)
        {
            IChatComponent currentComponent = pendingComponents.get(index);
            String unformattedText = currentComponent.getUnformattedTextForChat();
            boolean endsLine = false;

            if (unformattedText.contains("\n"))
            {
                int newlineIndex = unformattedText.indexOf(10);
                String msg = unformattedText.substring(newlineIndex + 1);
                unformattedText = unformattedText.substring(0, newlineIndex + 1);
                ChatComponentText chatComponentText = new ChatComponentText(msg);
                chatComponentText.setChatStyle(currentComponent.getChatStyle().createShallowCopy());
                pendingComponents.add(index + 1, chatComponentText);
                endsLine = true;
            }

            String text = removeTextColorsIfConfigured(currentComponent.getChatStyle().getFormattingCode() + unformattedText, forceTextColor);
            String trimmedText = text.endsWith("\n") ? text.substring(0, text.length() - 1) : text;
            int stringWidth = fontRendererIn.getStringWidth(trimmedText);
            ChatComponentText lineSegment = new ChatComponentText(trimmedText);
            lineSegment.setChatStyle(currentComponent.getChatStyle().createShallowCopy());

            if (lineWidth + stringWidth > maxTextLenght)
            {
                String string = fontRendererIn.trimStringToWidth(text, maxTextLenght - lineWidth, false);
                String overflowText = string.length() < text.length() ? text.substring(string.length()) : null;

                if (overflowText != null && overflowText.length() > 0)
                {
                    int splitIndex = string.lastIndexOf(" ");

                    if (splitIndex >= 0 && fontRendererIn.getStringWidth(text.substring(0, splitIndex)) > 0)
                    {
                        string = text.substring(0, splitIndex);

                        if (trimSpace)
                        {
                            splitIndex++;
                        }

                        overflowText = text.substring(splitIndex);
                    }
                    else if (lineWidth > 0 && !text.contains(" "))
                    {
                        string = "";
                        overflowText = text;
                    }

                    ChatComponentText overflowComponent = new ChatComponentText(overflowText);
                    overflowComponent.setChatStyle(currentComponent.getChatStyle().createShallowCopy());
                    pendingComponents.add(index + 1, overflowComponent);
                }

                text = string;
                stringWidth = fontRendererIn.getStringWidth(text);
                lineSegment = new ChatComponentText(text);
                lineSegment.setChatStyle(currentComponent.getChatStyle().createShallowCopy());
                endsLine = true;
            }

            if (lineWidth + stringWidth <= maxTextLenght)
            {
                lineWidth += stringWidth;
                chatComponent.appendSibling(lineSegment);
            }
            else
            {
                endsLine = true;
            }

            if (endsLine)
            {
                list.add(chatComponent);
                lineWidth = 0;
                chatComponent = new ChatComponentText("");
            }
        }

        list.add(chatComponent);
        return list;
    }
}
