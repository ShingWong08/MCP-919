package net.minecraft.util;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import org.apache.logging.log4j.Logger;

public class Util
{
    // Stands in for a player's UUID while only the name is known: authlib's GameProfile refuses null.
    public static final UUID NIL_UUID = new UUID(0L, 0L);

    public static Util.EnumOS getOSType()
    {
        String string = System.getProperty("os.name").toLowerCase();

        if (string.contains("win"))
        {
            return Util.EnumOS.WINDOWS;
        }
        else if (string.contains("mac"))
        {
            return Util.EnumOS.OSX;
        }
        else if (string.contains("solaris"))
        {
            return Util.EnumOS.SOLARIS;
        }
        else if (string.contains("sunos"))
        {
            return Util.EnumOS.SOLARIS;
        }
        else if (string.contains("linux"))
        {
            return Util.EnumOS.LINUX;
        }
        else
        {
            return string.contains("unix") ? Util.EnumOS.LINUX : Util.EnumOS.UNKNOWN;
        }
    }

    public static <V> V runTask(FutureTask<V> task, Logger logger)
    {
        try
        {
            task.run();
            return task.get();
        }
        catch (ExecutionException executionException)
        {
            logger.fatal("Error executing task", executionException);
        }
        catch (InterruptedException interruptedException)
        {
            logger.fatal("Error executing task", interruptedException);
        }

        return null;
    }

    public enum EnumOS
    {
        LINUX,
        SOLARIS,
        WINDOWS,
        OSX,
        UNKNOWN;
    }
}
