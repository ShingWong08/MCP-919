package net.minecraft.command;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import net.minecraft.profiler.Profiler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CommandDebug extends CommandBase
{
    private static final Logger logger = LogManager.getLogger();
    private long profileStartTime;
    private int profileStartTick;

    @Override
    public String getCommandName()
    {
        return "debug";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 3;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.debug.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 1)
        {
            throw new WrongUsageException("commands.debug.usage");
        }

        if (args[0].equals("start"))
        {
            if (args.length != 1)
            {
                throw new WrongUsageException("commands.debug.usage");
            }

            notifyOperators(sender, this, "commands.debug.start");
            MinecraftServer.getServer().enableProfiling();
            this.profileStartTime = MinecraftServer.getCurrentTimeMillis();
            this.profileStartTick = MinecraftServer.getServer().getTickCounter();
        }
        else
        {
            if (!args[0].equals("stop"))
            {
                throw new WrongUsageException("commands.debug.usage");
            }

            if (args.length != 1)
            {
                throw new WrongUsageException("commands.debug.usage");
            }

            if (!MinecraftServer.getServer().theProfiler.profilingEnabled)
            {
                throw new CommandException("commands.debug.notStarted");
            }

            long currentTimeMillis = MinecraftServer.getCurrentTimeMillis();
            int tickCounter = MinecraftServer.getServer().getTickCounter();
            long timeSpan = currentTimeMillis - this.profileStartTime;
            int tickSpan = tickCounter - this.profileStartTick;
            this.saveProfileResults(timeSpan, tickSpan);
            MinecraftServer.getServer().theProfiler.profilingEnabled = false;
            notifyOperators(sender, this, "commands.debug.stop", (float)timeSpan / 1000.0F, tickSpan);
        }
    }

    private void saveProfileResults(long timeSpan, int tickSpan)
    {
        File resultsFile = new File(
            MinecraftServer.getServer().getFile("debug"), "profile-results-" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".txt"
        );
        resultsFile.getParentFile().mkdirs();

        try
        {
            FileWriter fileWriter = new FileWriter(resultsFile);
            fileWriter.write(this.getProfileResults(timeSpan, tickSpan));
            fileWriter.close();
        }
        catch (Throwable throwable)
        {
            logger.error("Could not save profiler results to " + resultsFile, throwable);
        }
    }

    private String getProfileResults(long timeSpan, int tickSpan)
    {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("---- Minecraft Profiler Results ----\n");
        stringBuilder.append("// ");
        stringBuilder.append(getWittyComment());
        stringBuilder.append("\n\n");
        stringBuilder.append("Time span: ").append(timeSpan).append(" ms\n");
        stringBuilder.append("Tick span: ").append(tickSpan).append(" ticks\n");
        stringBuilder.append("// This is approximately ")
        .append(String.format("%.2f", tickSpan / ((float)timeSpan / 1000.0F)))
        .append(" ticks per second. It should be ")
        .append(20)
        .append(" ticks per second\n\n");
        stringBuilder.append("--- BEGIN PROFILE DUMP ---\n\n");
        this.appendProfilerSection(0, "root", stringBuilder);
        stringBuilder.append("--- END PROFILE DUMP ---\n\n");
        return stringBuilder.toString();
    }

    /**
     * Recursively appends the profiler results under the named section to the builder, indented by depth.
     */
    private void appendProfilerSection(int depth, String profilerName, StringBuilder stringBuilder)
    {
        List<Profiler.Result> profilingData = MinecraftServer.getServer().theProfiler.getProfilingData(profilerName);

        if (profilingData != null && profilingData.size() >= 3)
        {
            for (int index = 1; index < profilingData.size(); index++)
            {
                Profiler.Result profiler$result = profilingData.get(index);
                stringBuilder.append(String.format("[%02d] ", depth));

                for (int indentLevel = 0; indentLevel < depth; indentLevel++)
                {
                    stringBuilder.append(" ");
                }

                stringBuilder.append(profiler$result.profilerName)
                .append(" - ")
                .append(String.format("%.2f", profiler$result.usePercentage))
                .append("%/")
                .append(String.format("%.2f", profiler$result.totalUsePercentage))
                .append("%\n");

                if (!profiler$result.profilerName.equals("unspecified"))
                {
                    try
                    {
                        this.appendProfilerSection(depth + 1, profilerName + "." + profiler$result.profilerName, stringBuilder);
                    }
                    catch (Exception exception)
                    {
                        stringBuilder.append("[[ EXCEPTION ").append(exception).append(" ]]");
                    }
                }
            }
        }
    }

    private static String getWittyComment()
    {
        String[] strings = new String[]
        {
            "Shiny numbers!",
            "Am I not running fast enough? :(",
            "I'm working as hard as I can!",
            "Will I ever be good enough for you? :(",
            "Speedy. Zoooooom!",
            "Hello world",
            "40% better than a crash report.",
            "Now with extra numbers",
            "Now with less numbers",
            "Now with the same numbers",
            "You should add flames to things, it makes them go faster!",
            "Do you feel the need for... optimization?",
            "*cracks redstone whip*",
            "Maybe if you treated it better then it'll have more motivation to work faster! Poor server."
        };

        try
        {
            return strings[(int)(System.nanoTime() % strings.length)];
        }
        catch (Throwable throwable)
        {
            return "Witty comment unavailable :(";
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "start", "stop") : null;
    }
}
