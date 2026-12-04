package net.minecraft.command;

import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

public class CommandEnchant extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "enchant";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.enchant.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 2)
        {
            throw new WrongUsageException("commands.enchant.usage");
        }

        EntityPlayer player = getPlayer(sender, args[0]);
        sender.setCommandStat(CommandResultStats.Type.AFFECTED_ITEMS, 0);
        int enchID;

        try
        {
            enchID = parseInt(args[1], 0);
        }
        catch (NumberInvalidException numberInvalidException)
        {
            Enchantment enchantment = Enchantment.getEnchantmentByLocation(args[1]);

            if (enchantment == null)
            {
                throw numberInvalidException;
            }

            enchID = enchantment.effectId;
        }

        int level = 1;
        ItemStack currentEquippedItem = player.getCurrentEquippedItem();

        if (currentEquippedItem == null)
        {
            throw new CommandException("commands.enchant.noItem");
        }

        Enchantment enchantmentToApply = Enchantment.getEnchantmentById(enchID);

        if (enchantmentToApply == null)
        {
            throw new NumberInvalidException("commands.enchant.notFound", enchID);
        }

        if (!enchantmentToApply.canApply(currentEquippedItem))
        {
            throw new CommandException("commands.enchant.cantEnchant");
        }

        if (args.length >= 3)
        {
            level = parseInt(args[2], enchantmentToApply.getMinLevel(), enchantmentToApply.getMaxLevel());
        }

        if (currentEquippedItem.hasTagCompound())
        {
            NBTTagList enchantmentTagList = currentEquippedItem.getEnchantmentTagList();

            if (enchantmentTagList != null)
            {
                for (int index = 0; index < enchantmentTagList.tagCount(); index++)
                {
                    int existingEnchId = enchantmentTagList.getCompoundTagAt(index).getShort("id");

                    if (Enchantment.getEnchantmentById(existingEnchId) != null)
                    {
                        Enchantment existingEnchantment = Enchantment.getEnchantmentById(existingEnchId);

                        if (!existingEnchantment.canApplyTogether(enchantmentToApply))
                        {
                            throw new CommandException(
                                "commands.enchant.cantCombine",
                                enchantmentToApply.getTranslatedName(level),
                                existingEnchantment.getTranslatedName(enchantmentTagList.getCompoundTagAt(index).getShort("lvl"))
                            );
                        }
                    }
                }
            }
        }

        currentEquippedItem.addEnchantment(enchantmentToApply, level);
        notifyOperators(sender, this, "commands.enchant.success");
        sender.setCommandStat(CommandResultStats.Type.AFFECTED_ITEMS, 1);
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, this.getListOfPlayers());
        }
        else
        {
            return args.length == 2 ? getListOfStringsMatchingLastWord(args, Enchantment.getEnchantmentLocations()) : null;
        }
    }

    protected String[] getListOfPlayers()
    {
        return MinecraftServer.getServer().getAllUsernames();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 0;
    }
}
