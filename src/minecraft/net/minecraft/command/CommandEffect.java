package net.minecraft.command;

import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentTranslation;

public class CommandEffect extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "effect";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.effect.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 2)
        {
            throw new WrongUsageException("commands.effect.usage");
        }

        EntityLivingBase entity = getEntity(sender, args[0], EntityLivingBase.class);

        if (args[1].equals("clear"))
        {
            if (entity.getActivePotionEffects().isEmpty())
            {
                throw new CommandException("commands.effect.failure.notActive.all", entity.getName());
            }

            entity.clearActivePotions();
            notifyOperators(sender, this, "commands.effect.success.removed.all", entity.getName());
        }
        else
        {
            int id;

            try
            {
                id = parseInt(args[1], 1);
            }
            catch (NumberInvalidException numberInvalidException)
            {
                Potion potion = Potion.getPotionFromResourceLocation(args[1]);

                if (potion == null)
                {
                    throw numberInvalidException;
                }

                id = potion.id;
            }

            int effectDuration = 600;
            int msgParams = 30;
            int effectAmplifier = 0;

            if (id >= 0 && id < Potion.potionTypes.length && Potion.potionTypes[id] != null)
            {
                Potion potionType = Potion.potionTypes[id];

                if (args.length >= 3)
                {
                    msgParams = parseInt(args[2], 0, 1000000);

                    if (potionType.isInstant())
                    {
                        effectDuration = msgParams;
                    }
                    else
                    {
                        effectDuration = msgParams * 20;
                    }
                }
                else if (potionType.isInstant())
                {
                    effectDuration = 1;
                }

                if (args.length >= 4)
                {
                    effectAmplifier = parseInt(args[3], 0, 255);
                }

                boolean showParticles = true;

                if (args.length >= 5 && "true".equalsIgnoreCase(args[4]))
                {
                    showParticles = false;
                }

                if (msgParams > 0)
                {
                    PotionEffect potionEffect = new PotionEffect(id, effectDuration, effectAmplifier, false, showParticles);
                    entity.addPotionEffect(potionEffect);
                    notifyOperators(
                        sender,
                        this,
                        "commands.effect.success",
                        new ChatComponentTranslation(potionEffect.getEffectName()),
                        id,
                        effectAmplifier,
                        entity.getName(),
                        msgParams
                    );
                }
                else if (entity.isPotionActive(id))
                {
                    entity.removePotionEffect(id);
                    notifyOperators(
                        sender, this, "commands.effect.success.removed", new ChatComponentTranslation(potionType.getName()), entity.getName()
                    );
                }
                else
                {
                    throw new CommandException(
                        "commands.effect.failure.notActive", new ChatComponentTranslation(potionType.getName()), entity.getName()
                    );
                }
            }
            else
            {
                throw new NumberInvalidException("commands.effect.notFound", id);
            }
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, this.getAllUsernames());
        }
        else if (args.length == 2)
        {
            return getListOfStringsMatchingLastWord(args, Potion.getPotionLocations());
        }
        else
        {
            return args.length == 5 ? getListOfStringsMatchingLastWord(args, "true", "false") : null;
        }
    }

    protected String[] getAllUsernames()
    {
        return MinecraftServer.getServer().getAllUsernames();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 0;
    }
}
