package net.minecraft.command;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.EnumDifficulty;

public class CommandDifficulty extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "difficulty";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.difficulty.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length <= 0)
        {
            throw new WrongUsageException("commands.difficulty.usage");
        }

        EnumDifficulty difficulty = this.getDifficultyFromCommand(args[0]);
        MinecraftServer.getServer().setDifficultyForAllWorlds(difficulty);
        notifyOperators(sender, this, "commands.difficulty.success", new ChatComponentTranslation(difficulty.getDifficultyResourceKey()));
    }

    protected EnumDifficulty getDifficultyFromCommand(String difficultyString) throws CommandException, NumberInvalidException
    {
        if (difficultyString.equalsIgnoreCase("peaceful") || difficultyString.equalsIgnoreCase("p"))
        {
            return EnumDifficulty.PEACEFUL;
        }
        else if (difficultyString.equalsIgnoreCase("easy") || difficultyString.equalsIgnoreCase("e"))
        {
            return EnumDifficulty.EASY;
        }
        else if (difficultyString.equalsIgnoreCase("normal") || difficultyString.equalsIgnoreCase("n"))
        {
            return EnumDifficulty.NORMAL;
        }
        else
        {
            return !difficultyString.equalsIgnoreCase("hard") && !difficultyString.equalsIgnoreCase("h")
                   ? EnumDifficulty.getDifficultyEnum(parseInt(difficultyString, 0, 3))
                   : EnumDifficulty.HARD;
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "peaceful", "easy", "normal", "hard") : null;
    }
}
