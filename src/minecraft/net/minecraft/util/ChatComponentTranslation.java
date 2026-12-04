package net.minecraft.util;

import com.google.common.collect.Iterators;
import com.google.common.collect.Lists;
import java.util.Arrays;
import java.util.IllegalFormatException;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatComponentTranslation extends ChatComponentStyle
{
    private final String key;
    private final Object[] formatArgs;
    private final Object syncLock = new Object();
    private long lastTranslationUpdateTimeInMilliseconds = -1L;
    List<IChatComponent> children = Lists.newArrayList();
    public static final Pattern stringVariablePattern = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    public ChatComponentTranslation(String translationKey, Object... args)
    {
        this.key = translationKey;
        this.formatArgs = args;

        for (Object object : args)
        {
            if (object instanceof IChatComponent)
            {
                ((IChatComponent)object).getChatStyle().setParentStyle(this.getChatStyle());
            }
        }
    }

    synchronized void ensureInitialized()
    {
        synchronized (this.syncLock)
        {
            long lastTranslationUpdateTimeInMilliseconds = StatCollector.getLastTranslationUpdateTimeInMilliseconds();

            if (lastTranslationUpdateTimeInMilliseconds == this.lastTranslationUpdateTimeInMilliseconds)
            {
                return;
            }

            this.lastTranslationUpdateTimeInMilliseconds = lastTranslationUpdateTimeInMilliseconds;
            this.children.clear();
        }

        try
        {
            this.initializeFromFormat(StatCollector.translateToLocal(this.key));
        }
        catch (ChatComponentTranslationFormatException chatComponentTranslationFormatException)
        {
            this.children.clear();

            try
            {
                this.initializeFromFormat(StatCollector.translateToFallback(this.key));
            }
            catch (ChatComponentTranslationFormatException fallbackException)
            {
                throw chatComponentTranslationFormatException;
            }
        }
    }

    protected void initializeFromFormat(String format)
    {
        boolean unusedFlag = false;
        Matcher matcher = stringVariablePattern.matcher(format);
        int nextArgIndex = 0;
        int parsePosition = 0;

        try
        {
            while (matcher.find(parsePosition))
            {
                int matchStart = matcher.start();
                int matchEnd = matcher.end();

                if (matchStart > parsePosition)
                {
                    ChatComponentText chatComponentText = new ChatComponentText(String.format(format.substring(parsePosition, matchStart)));
                    chatComponentText.getChatStyle().setParentStyle(this.getChatStyle());
                    this.children.add(chatComponentText);
                }

                String string = matcher.group(2);
                String placeholder = format.substring(matchStart, matchEnd);

                if ("%".equals(string) && "%%".equals(placeholder))
                {
                    ChatComponentText percentText = new ChatComponentText("%");
                    percentText.getChatStyle().setParentStyle(this.getChatStyle());
                    this.children.add(percentText);
                }
                else
                {
                    if (!"s".equals(string))
                    {
                        throw new ChatComponentTranslationFormatException(this, "Unsupported format: '" + placeholder + "'");
                    }

                    String argNumberText = matcher.group(1);
                    int index = argNumberText != null ? Integer.parseInt(argNumberText) - 1 : nextArgIndex++;

                    if (index < this.formatArgs.length)
                    {
                        this.children.add(this.getFormatArgumentAsComponent(index));
                    }
                }

                parsePosition = matchEnd;
            }

            if (parsePosition < format.length())
            {
                ChatComponentText trailingText = new ChatComponentText(String.format(format.substring(parsePosition)));
                trailingText.getChatStyle().setParentStyle(this.getChatStyle());
                this.children.add(trailingText);
            }
        }
        catch (IllegalFormatException illegalFormatException)
        {
            throw new ChatComponentTranslationFormatException(this, illegalFormatException);
        }
    }

    private IChatComponent getFormatArgumentAsComponent(int index)
    {
        if (index >= this.formatArgs.length)
        {
            throw new ChatComponentTranslationFormatException(this, index);
        }

        Object object = this.formatArgs[index];
        IChatComponent chatComponent;

        if (object instanceof IChatComponent)
        {
            chatComponent = (IChatComponent)object;
        }
        else
        {
            chatComponent = new ChatComponentText(object == null ? "null" : object.toString());
            chatComponent.getChatStyle().setParentStyle(this.getChatStyle());
        }

        return chatComponent;
    }

    @Override
    public IChatComponent setChatStyle(ChatStyle style)
    {
        super.setChatStyle(style);

        for (Object object : this.formatArgs)
        {
            if (object instanceof IChatComponent)
            {
                ((IChatComponent)object).getChatStyle().setParentStyle(this.getChatStyle());
            }
        }

        if (this.lastTranslationUpdateTimeInMilliseconds > -1L)
        {
            for (IChatComponent chatComponent : this.children)
            {
                chatComponent.getChatStyle().setParentStyle(style);
            }
        }

        return this;
    }

    @Override
    public Iterator<IChatComponent> iterator()
    {
        this.ensureInitialized();
        return Iterators.concat(createDeepCopyIterator(this.children), createDeepCopyIterator(this.siblings));
    }

    @Override
    public String getUnformattedTextForChat()
    {
        this.ensureInitialized();
        StringBuilder stringBuilder = new StringBuilder();

        for (IChatComponent chatComponent : this.children)
        {
            stringBuilder.append(chatComponent.getUnformattedTextForChat());
        }

        return stringBuilder.toString();
    }

    public ChatComponentTranslation createCopy()
    {
        Object[] objects = new Object[this.formatArgs.length];

        for (int index = 0; index < this.formatArgs.length; index++)
        {
            if (this.formatArgs[index] instanceof IChatComponent)
            {
                objects[index] = ((IChatComponent)this.formatArgs[index]).createCopy();
            }
            else
            {
                objects[index] = this.formatArgs[index];
            }
        }

        ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation(this.key, objects);
        chatComponentTranslation.setChatStyle(this.getChatStyle().createShallowCopy());

        for (IChatComponent chatComponent : this.getSiblings())
        {
            chatComponentTranslation.appendSibling(chatComponent.createCopy());
        }

        return chatComponentTranslation;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }

        if (!(p_equals_1_ instanceof ChatComponentTranslation))
        {
            return false;
        }

        ChatComponentTranslation chatComponentTranslation = (ChatComponentTranslation)p_equals_1_;
        return Arrays.equals(this.formatArgs, chatComponentTranslation.formatArgs)
               && this.key.equals(chatComponentTranslation.key)
               && super.equals(p_equals_1_);
    }

    @Override
    public int hashCode()
    {
        int hash = super.hashCode();
        hash = 31 * hash + this.key.hashCode();
        return 31 * hash + Arrays.hashCode(this.formatArgs);
    }

    @Override
    public String toString()
    {
        return "TranslatableComponent{key='"
               + this.key
               + '\''
               + ", args="
               + Arrays.toString(this.formatArgs)
               + ", siblings="
               + this.siblings
               + ", style="
               + this.getChatStyle()
               + '}';
    }

    public String getKey()
    {
        return this.key;
    }

    public Object[] getFormatArgs()
    {
        return this.formatArgs;
    }
}
