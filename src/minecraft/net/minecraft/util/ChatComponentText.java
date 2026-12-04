package net.minecraft.util;

public class ChatComponentText extends ChatComponentStyle
{
    private final String text;

    public ChatComponentText(String msg)
    {
        this.text = msg;
    }

    public String getChatComponentText_TextValue()
    {
        return this.text;
    }

    @Override
    public String getUnformattedTextForChat()
    {
        return this.text;
    }

    public ChatComponentText createCopy()
    {
        ChatComponentText chatComponentText = new ChatComponentText(this.text);
        chatComponentText.setChatStyle(this.getChatStyle().createShallowCopy());

        for (IChatComponent chatComponent : this.getSiblings())
        {
            chatComponentText.appendSibling(chatComponent.createCopy());
        }

        return chatComponentText;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }

        if (!(p_equals_1_ instanceof ChatComponentText))
        {
            return false;
        }

        ChatComponentText chatComponentText = (ChatComponentText)p_equals_1_;
        return this.text.equals(chatComponentText.getChatComponentText_TextValue()) && super.equals(p_equals_1_);
    }

    @Override
    public String toString()
    {
        return "TextComponent{text='" + this.text + '\'' + ", siblings=" + this.siblings + ", style=" + this.getChatStyle() + '}';
    }
}
