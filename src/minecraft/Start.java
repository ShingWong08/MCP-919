import java.util.Arrays;

import net.minecraft.client.main.Main;

public class Start
{
    private static final String[] LAUNCHER_ARGS =
    {
        "--version", "mcp", "--accessToken", "0", "--assetsDir", "assets",
        "--userProperties", "{}"
    };

    public static void main(String[] args)
    {
        String[] allArgs = Arrays.copyOf(LAUNCHER_ARGS, LAUNCHER_ARGS.length + args.length);
        System.arraycopy(args, 0, allArgs, LAUNCHER_ARGS.length, args.length);
        Main.main(allArgs);
    }
}
