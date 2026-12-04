package net.minecraft.command;

import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

public class CommandReplaceItem extends CommandBase
{
    private static final Map<String, Integer> SHORTCUTS = Maps.newHashMap();

    @Override
    public String getCommandName()
    {
        return "replaceitem";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.replaceitem.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 1)
        {
            throw new WrongUsageException("commands.replaceitem.usage");
        }

        boolean isBlockTarget;

        if (args[0].equals("entity"))
        {
            isBlockTarget = false;
        }
        else
        {
            if (!args[0].equals("block"))
            {
                throw new WrongUsageException("commands.replaceitem.usage");
            }

            isBlockTarget = true;
        }

        int index;

        if (isBlockTarget)
        {
            if (args.length < 6)
            {
                throw new WrongUsageException("commands.replaceitem.block.usage");
            }

            index = 4;
        }
        else
        {
            if (args.length < 4)
            {
                throw new WrongUsageException("commands.replaceitem.entity.usage");
            }

            index = 2;
        }

        int slot = this.getSlotForShortcut(args[index++]);
        Item item;

        try
        {
            item = getItemByText(sender, args[index]);
        }
        catch (NumberInvalidException numberInvalidException)
        {
            if (Block.getBlockFromName(args[index]) != Blocks.air)
            {
                throw numberInvalidException;
            }

            item = null;
        }

        index++;
        int amount = args.length > index ? parseInt(args[index++], 1, 64) : 1;
        int meta = args.length > index ? parseInt(args[index++]) : 0;
        ItemStack itemStack = new ItemStack(item, amount, meta);

        if (args.length > index)
        {
            String unformattedText = getChatComponentFromNthArg(sender, args, index).getUnformattedText();

            try
            {
                itemStack.setTagCompound(JsonToNBT.getTagFromJson(unformattedText));
            }
            catch (NBTException nbtException)
            {
                throw new CommandException("commands.replaceitem.tagError", nbtException.getMessage());
            }
        }

        if (itemStack.getItem() == null)
        {
            itemStack = null;
        }

        if (isBlockTarget)
        {
            sender.setCommandStat(CommandResultStats.Type.AFFECTED_ITEMS, 0);
            BlockPos blockPos = parseBlockPos(sender, args, 1, false);
            World entityWorld = sender.getEntityWorld();
            TileEntity tileEntity = entityWorld.getTileEntity(blockPos);

            if (tileEntity == null || !(tileEntity instanceof IInventory))
            {
                throw new CommandException("commands.replaceitem.noContainer", blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }

            IInventory inventory = (IInventory)tileEntity;

            if (slot >= 0 && slot < inventory.getSizeInventory())
            {
                inventory.setInventorySlotContents(slot, itemStack);
            }
        }
        else
        {
            Entity entity = getEntity(sender, args[1]);
            sender.setCommandStat(CommandResultStats.Type.AFFECTED_ITEMS, 0);

            if (entity instanceof EntityPlayer)
            {
                ((EntityPlayer)entity).inventoryContainer.detectAndSendChanges();
            }

            if (!entity.replaceItemInInventory(slot, itemStack))
            {
                throw new CommandException("commands.replaceitem.failed", slot, amount, itemStack == null ? "Air" : itemStack.getChatComponent());
            }

            if (entity instanceof EntityPlayer)
            {
                ((EntityPlayer)entity).inventoryContainer.detectAndSendChanges();
            }
        }

        sender.setCommandStat(CommandResultStats.Type.AFFECTED_ITEMS, amount);
        notifyOperators(sender, this, "commands.replaceitem.success", slot, amount, itemStack == null ? "Air" : itemStack.getChatComponent());
    }

    private int getSlotForShortcut(String shortcut) throws CommandException
    {
        if (!SHORTCUTS.containsKey(shortcut))
        {
            throw new CommandException("commands.generic.parameter.invalid", shortcut);
        }
        else
        {
            return SHORTCUTS.get(shortcut);
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, "entity", "block");
        }
        else if (args.length == 2 && args[0].equals("entity"))
        {
            return getListOfStringsMatchingLastWord(args, this.getUsernames());
        }
        else if (args.length >= 2 && args.length <= 4 && args[0].equals("block"))
        {
            return getTabCompletionCoordinate(args, 1, pos);
        }
        else if ((args.length != 3 || !args[0].equals("entity")) && (args.length != 5 || !args[0].equals("block")))
        {
            return (args.length != 4 || !args[0].equals("entity")) && (args.length != 6 || !args[0].equals("block"))
                   ? null
                   : getListOfStringsMatchingLastWord(args, Item.itemRegistry.getKeys());
        }
        else
        {
            return getListOfStringsMatchingLastWord(args, SHORTCUTS.keySet());
        }
    }

    protected String[] getUsernames()
    {
        return MinecraftServer.getServer().getAllUsernames();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return args.length > 0 && args[0].equals("entity") && index == 1;
    }

    static
    {
        for (int index = 0; index < 54; index++)
        {
            SHORTCUTS.put("slot.container." + index, index);
        }

        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++)
        {
            SHORTCUTS.put("slot.hotbar." + hotbarSlot, hotbarSlot);
        }

        for (int inventorySlot = 0; inventorySlot < 27; inventorySlot++)
        {
            SHORTCUTS.put("slot.inventory." + inventorySlot, 9 + inventorySlot);
        }

        for (int enderChestSlot = 0; enderChestSlot < 27; enderChestSlot++)
        {
            SHORTCUTS.put("slot.enderchest." + enderChestSlot, 200 + enderChestSlot);
        }

        for (int villagerSlot = 0; villagerSlot < 8; villagerSlot++)
        {
            SHORTCUTS.put("slot.villager." + villagerSlot, 300 + villagerSlot);
        }

        for (int horseSlot = 0; horseSlot < 15; horseSlot++)
        {
            SHORTCUTS.put("slot.horse." + horseSlot, 500 + horseSlot);
        }

        SHORTCUTS.put("slot.weapon", 99);
        SHORTCUTS.put("slot.armor.head", 103);
        SHORTCUTS.put("slot.armor.chest", 102);
        SHORTCUTS.put("slot.armor.legs", 101);
        SHORTCUTS.put("slot.armor.feet", 100);
        SHORTCUTS.put("slot.horse.saddle", 400);
        SHORTCUTS.put("slot.horse.armor", 401);
        SHORTCUTS.put("slot.horse.chest", 499);
    }
}
