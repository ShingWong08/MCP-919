import java.util.Arrays;

import net.minecraft.client.main.Main;

/**
 * Starts the decompiled client the way the launcher would, from MCP's jars folder.
 * Compiled with the Minecraft sources for Java 8, so it keeps to Java 8 syntax.
 */
public class Start
{
    /**
     * What the launcher normally passes. A dev client never logs in, so any access token works;
     * --version only shows up in snooper data.
     */
    private static final String[] LAUNCHER_ARGS = {
        "--version", "mcp", "--accessToken", "0", "--assetsDir", "assets", "--assetIndex", "1.8",
        "--userProperties", "{}"
    };

    /**
     * Run Minecraft with the launcher arguments followed by the given ones.
     *
     * Parameters:
     *     Mandatory:
     *         - args (String[]): More arguments, e.g. --username Dev.
     */
    public static void main(String[] args)
    {
        String[] allArgs = Arrays.copyOf(LAUNCHER_ARGS, LAUNCHER_ARGS.length + args.length);
        System.arraycopy(args, 0, allArgs, LAUNCHER_ARGS.length, args.length);
        Main.main(allArgs);
    }
}
