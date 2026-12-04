package net.minecraft.util;

import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.EntityNotFoundException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.PlayerSelector;
import net.minecraft.entity.Entity;

public class ChatComponentProcessor
{
    public static IChatComponent processComponent(ICommandSender commandSender, IChatComponent component, Entity entityIn) throws CommandException
    {
        IChatComponent chatComponent = null;

        if (component instanceof ChatComponentScore)
        {
            ChatComponentScore chatComponentScore = (ChatComponentScore)component;
            String name = chatComponentScore.getName();

            if (PlayerSelector.hasArguments(name))
            {
                List<Entity> list = PlayerSelector.matchEntities(commandSender, name, Entity.class);

                if (list.size() != 1)
                {
                    throw new EntityNotFoundException();
                }

                name = list.get(0).getName();
            }

            chatComponent = entityIn != null && name.equals("*")
                             ? new ChatComponentScore(entityIn.getName(), chatComponentScore.getObjective())
                             : new ChatComponentScore(name, chatComponentScore.getObjective());
            ((ChatComponentScore)chatComponent).setValue(chatComponentScore.getUnformattedTextForChat());
        }
        else if (component instanceof ChatComponentSelector)
        {
            String selector = ((ChatComponentSelector)component).getSelector();
            chatComponent = PlayerSelector.matchEntitiesToChatComponent(commandSender, selector);

            if (chatComponent == null)
            {
                chatComponent = new ChatComponentText("");
            }
        }
        else if (component instanceof ChatComponentText)
        {
            chatComponent = new ChatComponentText(((ChatComponentText)component).getChatComponentText_TextValue());
        }
        else
        {
            if (!(component instanceof ChatComponentTranslation))
            {
                return component;
            }

            Object[] formatArgs = ((ChatComponentTranslation)component).getFormatArgs();

            for (int index = 0; index < formatArgs.length; index++)
            {
                Object object = formatArgs[index];

                if (object instanceof IChatComponent)
                {
                    formatArgs[index] = processComponent(commandSender, (IChatComponent)object, entityIn);
                }
            }

            chatComponent = new ChatComponentTranslation(((ChatComponentTranslation)component).getKey(), formatArgs);
        }

        ChatStyle chatStyle = component.getChatStyle();

        if (chatStyle != null)
        {
            chatComponent.setChatStyle(chatStyle.createShallowCopy());
        }

        for (IChatComponent sibling : component.getSiblings())
        {
            chatComponent.appendSibling(processComponent(commandSender, sibling, entityIn));
        }

        return chatComponent;
    }
}
