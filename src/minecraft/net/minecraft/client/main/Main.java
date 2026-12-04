package net.minecraft.client.main;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.authlib.properties.PropertyMap.Serializer;
import java.io.File;
import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.net.Proxy.Type;
import java.util.List;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;

public class Main
{
    public static void main(String[] p_main_0_)
    {
        System.setProperty("java.net.preferIPv4Stack", "true");
        OptionParser optionParser = new OptionParser();
        optionParser.allowsUnrecognizedOptions();
        optionParser.accepts("demo");
        optionParser.accepts("fullscreen");
        optionParser.accepts("checkGlErrors");
        OptionSpec<String> optionSpec = optionParser.accepts("server").withRequiredArg();
        OptionSpec<Integer> portOption = optionParser.accepts("port").withRequiredArg().ofType(Integer.class).defaultsTo(25565);
        OptionSpec<File> gameDirOption = optionParser.accepts("gameDir").withRequiredArg().ofType(File.class).defaultsTo(new File("."));
        OptionSpec<File> assetsDirOption = optionParser.accepts("assetsDir").withRequiredArg().ofType(File.class);
        OptionSpec<File> resourcePackDirOption = optionParser.accepts("resourcePackDir").withRequiredArg().ofType(File.class);
        OptionSpec<String> proxyHostOption = optionParser.accepts("proxyHost").withRequiredArg();
        OptionSpec<Integer> proxyPortOption = optionParser.accepts("proxyPort").withRequiredArg().defaultsTo("8080").ofType(Integer.class);
        OptionSpec<String> proxyUserOption = optionParser.accepts("proxyUser").withRequiredArg();
        OptionSpec<String> proxyPassOption = optionParser.accepts("proxyPass").withRequiredArg();
        OptionSpec<String> usernameOption = optionParser.accepts("username").withRequiredArg().defaultsTo("Player" + Minecraft.getSystemTime() % 1000L);
        OptionSpec<String> uuidOption = optionParser.accepts("uuid").withRequiredArg();
        OptionSpec<String> accessTokenOption = optionParser.accepts("accessToken").withRequiredArg().required();
        OptionSpec<String> versionOption = optionParser.accepts("version").withRequiredArg().required();
        OptionSpec<Integer> widthOption = optionParser.accepts("width").withRequiredArg().ofType(Integer.class).defaultsTo(854);
        OptionSpec<Integer> heightOption = optionParser.accepts("height").withRequiredArg().ofType(Integer.class).defaultsTo(480);
        OptionSpec<String> userPropertiesOption = optionParser.accepts("userProperties").withRequiredArg().defaultsTo("{}");
        OptionSpec<String> profilePropertiesOption = optionParser.accepts("profileProperties").withRequiredArg().defaultsTo("{}");
        OptionSpec<String> userTypeOption = optionParser.accepts("userType").withRequiredArg().defaultsTo("legacy");
        OptionSpec<String> nonOptionArgs = optionParser.nonOptions();
        OptionSet optionSet = optionParser.parse(p_main_0_);
        List<String> list = optionSet.valuesOf(nonOptionArgs);

        if (!list.isEmpty())
        {
            System.out.println("Completely ignored arguments: " + list);
        }

        String string = optionSet.valueOf(proxyHostOption);
        Proxy proxy = Proxy.NO_PROXY;

        if (string != null)
        {
            try
            {
                proxy = new Proxy(Type.SOCKS, new InetSocketAddress(string, optionSet.valueOf(proxyPortOption)));
            }
            catch (Exception exception)
            {
            }
        }

        final String str = optionSet.valueOf(proxyUserOption);
        final String proxyPassword = optionSet.valueOf(proxyPassOption);

        if (!proxy.equals(Proxy.NO_PROXY) && isNullOrEmpty(str) && isNullOrEmpty(proxyPassword))
        {
            Authenticator.setDefault(new Authenticator()
            {
                @Override
                protected PasswordAuthentication getPasswordAuthentication()
                {
                    return new PasswordAuthentication(str, proxyPassword.toCharArray());
                }
            });
        }

        int widthIn = optionSet.valueOf(widthOption);
        int heightIn = optionSet.valueOf(heightOption);
        boolean fullscreenIn = optionSet.has("fullscreen");
        boolean checkGlErrorsIn = optionSet.has("checkGlErrors");
        boolean isDemoIn = optionSet.has("demo");
        String versionIn = optionSet.valueOf(versionOption);
        Gson gson = new GsonBuilder().registerTypeAdapter(PropertyMap.class, new Serializer()).create();
        PropertyMap propertyMap = gson.fromJson(optionSet.valueOf(userPropertiesOption), PropertyMap.class);
        PropertyMap profileProperties = gson.fromJson(optionSet.valueOf(profilePropertiesOption), PropertyMap.class);
        File gameDir = optionSet.valueOf(gameDirOption);
        File assetsDir = optionSet.has(assetsDirOption) ? optionSet.valueOf(assetsDirOption) : new File(gameDir, "assets/");
        File resourcePackDir = optionSet.has(resourcePackDirOption) ? optionSet.valueOf(resourcePackDirOption) : new File(gameDir, "resourcepacks/");
        String playerIDIn = optionSet.has(uuidOption) ? uuidOption.value(optionSet) : usernameOption.value(optionSet);
        String serverNameIn = optionSet.valueOf(optionSpec);
        Integer integer = optionSet.valueOf(portOption);
        Session session = new Session(usernameOption.value(optionSet), playerIDIn, accessTokenOption.value(optionSet), userTypeOption.value(optionSet));
        GameConfiguration gameConfiguration = new GameConfiguration(
            new GameConfiguration.UserInformation(session, propertyMap, profileProperties, proxy),
            new GameConfiguration.DisplayInformation(widthIn, heightIn, fullscreenIn, checkGlErrorsIn),
            new GameConfiguration.FolderInformation(gameDir, resourcePackDir, assetsDir),
            new GameConfiguration.GameInformation(isDemoIn, versionIn),
            new GameConfiguration.ServerInformation(serverNameIn, integer)
        );
        Runtime.getRuntime().addShutdownHook(new Thread("Client Shutdown Thread")
        {
            @Override
            public void run()
            {
                Minecraft.stopIntegratedServer();
            }
        });
        Thread.currentThread().setName("Client thread");
        new Minecraft(gameConfiguration).run();
    }

    private static boolean isNullOrEmpty(String str)
    {
        return str != null && !str.isEmpty();
    }
}
