package net.minecraft.util;

public class ChatComponentSelector extends ChatComponentStyle
{
    private final String selector;

    public ChatComponentSelector(String selectorIn)
    {
        this.selector = selectorIn;
    }

    public String getSelector()
    {
        return this.selector;
    }

    @Override
    public String getUnformattedTextForChat()
    {
        return this.selector;
    }

    public ChatComponentSelector createCopy()
    {
        ChatComponentSelector chatComponentSelector = new ChatComponentSelector(this.selector);
        chatComponentSelector.setChatStyle(this.getChatStyle().createShallowCopy());

        for (IChatComponent chatComponent : this.getSiblings())
        {
            chatComponentSelector.appendSibling(chatComponent.createCopy());
        }

        return chatComponentSelector;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }

        if (!(p_equals_1_ instanceof ChatComponentSelector))
        {
            return false;
        }

        ChatComponentSelector chatComponentSelector = (ChatComponentSelector)p_equals_1_;
        return this.selector.equals(chatComponentSelector.selector) && super.equals(p_equals_1_);
    }

    @Override
    public String toString()
    {
        return "SelectorComponent{pattern='" + this.selector + '\'' + ", siblings=" + this.siblings + ", style=" + this.getChatStyle() + '}';
    }
}
