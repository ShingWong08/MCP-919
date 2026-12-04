package net.minecraft.crash;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;

public class CrashReportCategory
{
    private final CrashReport crashReport;
    private final String name;
    private final List<CrashReportCategory.Entry> children = Lists.newArrayList();
    private StackTraceElement[] stackTrace = new StackTraceElement[0];

    public CrashReportCategory(CrashReport report, String name)
    {
        this.crashReport = report;
        this.name = name;
    }

    public static String getCoordinateInfo(double x, double y, double z)
    {
        return String.format("%.2f,%.2f,%.2f - %s", x, y, z, getCoordinateInfo(new BlockPos(x, y, z)));
    }

    public static String getCoordinateInfo(BlockPos pos)
    {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        StringBuilder stringBuilder = new StringBuilder();

        try
        {
            stringBuilder.append(String.format("World: (%d,%d,%d)", x, y, z));
        }
        catch (Throwable worldLocError)
        {
            stringBuilder.append("(Error finding world loc)");
        }

        stringBuilder.append(", ");

        try
        {
            int chunkX = x >> 4;
            int chunkZ = z >> 4;
            int localX = x & 15;
            int sectionY = y >> 4;
            int localZ = z & 15;
            int chunkMinBlockX = chunkX << 4;
            int chunkMinBlockZ = chunkZ << 4;
            int chunkMaxBlockX = (chunkX + 1 << 4) - 1;
            int chunkMaxBlockZ = (chunkZ + 1 << 4) - 1;
            stringBuilder.append(String.format("Chunk: (at %d,%d,%d in %d,%d; contains blocks %d,0,%d to %d,255,%d)", localX, sectionY, localZ, chunkX, chunkZ, chunkMinBlockX, chunkMinBlockZ, chunkMaxBlockX, chunkMaxBlockZ));
        }
        catch (Throwable chunkLocError)
        {
            stringBuilder.append("(Error finding chunk loc)");
        }

        stringBuilder.append(", ");

        try
        {
            int regionX = x >> 9;
            int regionZ = z >> 9;
            int regionMinChunkX = regionX << 5;
            int regionMinChunkZ = regionZ << 5;
            int regionMaxChunkX = (regionX + 1 << 5) - 1;
            int regionMaxChunkZ = (regionZ + 1 << 5) - 1;
            int regionMinBlockX = regionX << 9;
            int regionMinBlockZ = regionZ << 9;
            int regionMaxBlockX = (regionX + 1 << 9) - 1;
            int regionMaxBlockZ = (regionZ + 1 << 9) - 1;
            stringBuilder.append(
                String.format("Region: (%d,%d; contains chunks %d,%d to %d,%d, blocks %d,0,%d to %d,255,%d)", regionX, regionZ, regionMinChunkX, regionMinChunkZ, regionMaxChunkX, regionMaxChunkZ, regionMinBlockX, regionMinBlockZ, regionMaxBlockX, regionMaxBlockZ)
            );
        }
        catch (Throwable throwable)
        {
            stringBuilder.append("(Error finding world loc)");
        }

        return stringBuilder.toString();
    }

    public void addCrashSectionCallable(String sectionName, Callable<String> callable)
    {
        try
        {
            this.addCrashSection(sectionName, callable.call());
        }
        catch (Throwable throwable)
        {
            this.addCrashSectionThrowable(sectionName, throwable);
        }
    }

    public void addCrashSection(String sectionName, Object value)
    {
        this.children.add(new CrashReportCategory.Entry(sectionName, value));
    }

    public void addCrashSectionThrowable(String sectionName, Throwable throwable)
    {
        this.addCrashSection(sectionName, throwable);
    }

    public int getPrunedStackTrace(int size)
    {
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();

        if (stackTrace.length <= 0)
        {
            return 0;
        }

        this.stackTrace = new StackTraceElement[stackTrace.length - 3 - size];
        System.arraycopy(stackTrace, 3 + size, this.stackTrace, 0, this.stackTrace.length);
        return this.stackTrace.length;
    }

    public boolean firstTwoElementsOfStackTraceMatch(StackTraceElement s1, StackTraceElement s2)
    {
        if (this.stackTrace.length != 0 && s1 != null)
        {
            StackTraceElement stackTraceElement = this.stackTrace[0];

            if (stackTraceElement.isNativeMethod() == s1.isNativeMethod()
                    && stackTraceElement.getClassName().equals(s1.getClassName())
                    && stackTraceElement.getFileName().equals(s1.getFileName())
                    && stackTraceElement.getMethodName().equals(s1.getMethodName()))
            {
                if (s2 != null != this.stackTrace.length > 1)
                {
                    return false;
                }

                if (s2 != null && !this.stackTrace[1].equals(s2))
                {
                    return false;
                }

                this.stackTrace[0] = s1;
                return true;
            }
            else
            {
                return false;
            }
        }
        else
        {
            return false;
        }
    }

    public void trimStackTraceEntriesFromBottom(int amount)
    {
        StackTraceElement[] stackTraceElements = new StackTraceElement[this.stackTrace.length - amount];
        System.arraycopy(this.stackTrace, 0, stackTraceElements, 0, stackTraceElements.length);
        this.stackTrace = stackTraceElements;
    }

    public void appendToStringBuilder(StringBuilder builder)
    {
        builder.append("-- ").append(this.name).append(" --\n");
        builder.append("Details:");

        for (CrashReportCategory.Entry crashreportcategory$entry : this.children)
        {
            builder.append("\n\t");
            builder.append(crashreportcategory$entry.getKey());
            builder.append(": ");
            builder.append(crashreportcategory$entry.getValue());
        }

        if (this.stackTrace != null && this.stackTrace.length > 0)
        {
            builder.append("\nStacktrace:");

            for (StackTraceElement stackTraceElement : this.stackTrace)
            {
                builder.append("\n\tat ");
                builder.append(stackTraceElement.toString());
            }
        }
    }

    public StackTraceElement[] getStackTrace()
    {
        return this.stackTrace;
    }

    public static void addBlockInfo(CrashReportCategory category, final BlockPos pos, final Block blockIn, final int blockData)
    {
        final int id = Block.getIdFromBlock(blockIn);
        category.addCrashSectionCallable("Block type", new Callable<String>()
        {
            public String call() throws Exception
            {
                try
                {
                    return String.format("ID #%d (%s // %s)", id, blockIn.getUnlocalizedName(), blockIn.getClass().getCanonicalName());
                }
                catch (Throwable throwable)
                {
                    return "ID #" + id;
                }
            }
        });
        category.addCrashSectionCallable("Block data value", new Callable<String>()
        {
            public String call() throws Exception
            {
                if (blockData < 0)
                {
                    return "Unknown? (Got " + blockData + ")";
                }

                String string = String.format("%4s", Integer.toBinaryString(blockData)).replace(" ", "0");
                return String.format("%1$d / 0x%1$X / 0b%2$s", blockData, string);
            }
        });
        category.addCrashSectionCallable("Block location", new Callable<String>()
        {
            public String call() throws Exception
            {
                return CrashReportCategory.getCoordinateInfo(pos);
            }
        });
    }

    public static void addBlockInfo(CrashReportCategory category, final BlockPos pos, final IBlockState state)
    {
        category.addCrashSectionCallable("Block", new Callable<String>()
        {
            public String call() throws Exception
            {
                return state.toString();
            }
        });
        category.addCrashSectionCallable("Block location", new Callable<String>()
        {
            public String call() throws Exception
            {
                return CrashReportCategory.getCoordinateInfo(pos);
            }
        });
    }

    static class Entry
    {
        private final String key;
        private final String value;

        public Entry(String key, Object value)
        {
            this.key = key;

            if (value == null)
            {
                this.value = "~~NULL~~";
            }
            else if (value instanceof Throwable)
            {
                Throwable throwable = (Throwable)value;
                this.value = "~~ERROR~~ " + throwable.getClass().getSimpleName() + ": " + throwable.getMessage();
            }
            else
            {
                this.value = value.toString();
            }
        }

        public String getKey()
        {
            return this.key;
        }

        public String getValue()
        {
            return this.value;
        }
    }
}
