package net.minecraft.util;

import com.google.common.base.Function;
import com.google.common.collect.Iterators;
import com.google.common.collect.Lists;
import java.util.Iterator;
import java.util.List;

public abstract class ChatComponentStyle implements IChatComponent
{
    protected List<IChatComponent> siblings = Lists.newArrayList();
    private ChatStyle style;

    @Override
    public IChatComponent appendSibling(IChatComponent component)
    {
        component.getChatStyle().setParentStyle(this.getChatStyle());
        this.siblings.add(component);
        return this;
    }

    @Override
    public List<IChatComponent> getSiblings()
    {
        return this.siblings;
    }

    @Override
    public IChatComponent appendText(String text)
    {
        return this.appendSibling(new ChatComponentText(text));
    }

    @Override
    public IChatComponent setChatStyle(ChatStyle style)
    {
        this.style = style;

        for (IChatComponent chatComponent : this.siblings)
        {
            chatComponent.getChatStyle().setParentStyle(this.getChatStyle());
        }

        return this;
    }

    @Override
    public ChatStyle getChatStyle()
    {
        if (this.style == null)
        {
            this.style = new ChatStyle();

            for (IChatComponent chatComponent : this.siblings)
            {
                chatComponent.getChatStyle().setParentStyle(this.style);
            }
        }

        return this.style;
    }

    @Override
    public Iterator<IChatComponent> iterator()
    {
        return Iterators.concat(Iterators.forArray(this), createDeepCopyIterator(this.siblings));
    }

    @Override
    public final String getUnformattedText()
    {
        StringBuilder stringBuilder = new StringBuilder();

        for (IChatComponent chatComponent : this)
        {
            stringBuilder.append(chatComponent.getUnformattedTextForChat());
        }

        return stringBuilder.toString();
    }

    @Override
    public final String getFormattedText()
    {
        StringBuilder stringBuilder = new StringBuilder();

        for (IChatComponent chatComponent : this)
        {
            stringBuilder.append(chatComponent.getChatStyle().getFormattingCode());
            stringBuilder.append(chatComponent.getUnformattedTextForChat());
            stringBuilder.append(EnumChatFormatting.RESET);
        }

        return stringBuilder.toString();
    }

    public static Iterator<IChatComponent> createDeepCopyIterator(Iterable<IChatComponent> components)
    {
        Iterator<IChatComponent> iterator = Iterators.concat(
                                                Iterators.transform(components.iterator(), new Function<IChatComponent, Iterator<IChatComponent>>()
        {
            public Iterator<IChatComponent> apply(IChatComponent p_apply_1_)
            {
                return p_apply_1_.iterator();
            }
        })
                                            );
        return Iterators.transform(iterator, new Function<IChatComponent, IChatComponent>()
        {
            public IChatComponent apply(IChatComponent p_apply_1_)
            {
                IChatComponent chatComponent = p_apply_1_.createCopy();
                chatComponent.setChatStyle(chatComponent.getChatStyle().createDeepCopy());
                return chatComponent;
            }
        });
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }

        if (!(p_equals_1_ instanceof ChatComponentStyle))
        {
            return false;
        }

        ChatComponentStyle chatComponentStyle = (ChatComponentStyle)p_equals_1_;
        return this.siblings.equals(chatComponentStyle.siblings) && this.getChatStyle().equals(chatComponentStyle.getChatStyle());
    }

    @Override
    public int hashCode()
    {
        return 31 * this.style.hashCode() + this.siblings.hashCode();
    }

    @Override
    public String toString()
    {
        return "BaseComponent{style=" + this.style + ", siblings=" + this.siblings + '}';
    }
}
