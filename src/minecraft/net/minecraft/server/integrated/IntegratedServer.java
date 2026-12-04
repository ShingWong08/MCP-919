package net.minecraft.server.integrated;

import com.google.common.collect.Lists;
import com.google.common.util.concurrent.Futures;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.Callable;
import net.minecraft.client.ClientBrandRetriever;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ThreadLanServerPing;
import net.minecraft.command.ServerCommandManager;
import net.minecraft.crash.CrashReport;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.profiler.PlayerUsageSnooper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.CryptManager;
import net.minecraft.util.HttpUtil;
import net.minecraft.util.Util;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldManager;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldServerMulti;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.demo.DemoWorldServer;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.WorldInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class IntegratedServer extends MinecraftServer
{
    private static final Logger logger = LogManager.getLogger();
    private final Minecraft mc;
    private final WorldSettings theWorldSettings;
    private boolean isGamePaused;
    private boolean isPublic;
    private ThreadLanServerPing lanServerPing;

    public IntegratedServer(Minecraft mcIn)
    {
        super(mcIn.getProxy(), new File(mcIn.mcDataDir, USER_CACHE_FILE.getName()));
        this.mc = mcIn;
        this.theWorldSettings = null;
    }

    public IntegratedServer(Minecraft mcIn, String folderName, String worldName, WorldSettings settings)
    {
        super(new File(mcIn.mcDataDir, "saves"), mcIn.getProxy(), new File(mcIn.mcDataDir, USER_CACHE_FILE.getName()));
        this.setServerOwner(mcIn.getSession().getUsername());
        this.setFolderName(folderName);
        this.setWorldName(worldName);
        this.setDemo(mcIn.isDemo());
        this.canCreateBonusChest(settings.isBonusChestEnabled());
        this.setBuildLimit(256);
        this.setConfigManager(new IntegratedPlayerList(this));
        this.mc = mcIn;
        this.theWorldSettings = this.isDemo() ? DemoWorldServer.demoWorldSettings : settings;
    }

    @Override
    protected ServerCommandManager createNewCommandManager()
    {
        return new IntegratedServerCommandManager();
    }

    @Override
    protected void loadAllWorlds(String saveName, String worldNameIn, long seed, WorldType type, String worldNameIn2)
    {
        this.convertMapIfNeeded(saveName);
        this.worldServers = new WorldServer[3];
        this.timeOfLastDimensionTick = new long[this.worldServers.length][100];
        ISaveHandler saveLoader = this.getActiveAnvilConverter().getSaveLoader(saveName, true);
        this.setResourcePackFromWorld(this.getFolderName(), saveLoader);
        WorldInfo worldInfo = saveLoader.loadWorldInfo();

        if (worldInfo == null)
        {
            worldInfo = new WorldInfo(this.theWorldSettings, worldNameIn);
        }
        else
        {
            worldInfo.setWorldName(worldNameIn);
        }

        for (int index = 0; index < this.worldServers.length; index++)
        {
            int dimensionId = 0;

            if (index == 1)
            {
                dimensionId = -1;
            }

            if (index == 2)
            {
                dimensionId = 1;
            }

            if (index == 0)
            {
                if (this.isDemo())
                {
                    this.worldServers[index] = (WorldServer)new DemoWorldServer(this, saveLoader, worldInfo, dimensionId, this.theProfiler).init();
                }
                else
                {
                    this.worldServers[index] = (WorldServer)new WorldServer(this, saveLoader, worldInfo, dimensionId, this.theProfiler).init();
                }

                this.worldServers[index].initialize(this.theWorldSettings);
            }
            else
            {
                this.worldServers[index] = (WorldServer)new WorldServerMulti(this, saveLoader, dimensionId, this.worldServers[0], this.theProfiler).init();
            }

            this.worldServers[index].addWorldAccess(new WorldManager(this, this.worldServers[index]));
        }

        this.getConfigurationManager().setPlayerManager(this.worldServers);

        if (this.worldServers[0].getWorldInfo().getDifficulty() == null)
        {
            this.setDifficultyForAllWorlds(this.mc.gameSettings.difficulty);
        }

        this.initialWorldChunkLoad();
    }

    @Override
    protected boolean startServer() throws IOException
    {
        logger.info("Starting integrated minecraft server version 1.8.9");
        this.setOnlineMode(true);
        this.setCanSpawnAnimals(true);
        this.setCanSpawnNPCs(true);
        this.setAllowPvp(true);
        this.setAllowFlight(true);
        logger.info("Generating keypair");
        this.setKeyPair(CryptManager.generateKeyPair());
        this.loadAllWorlds(
            this.getFolderName(), this.getWorldName(), this.theWorldSettings.getSeed(), this.theWorldSettings.getTerrainType(), this.theWorldSettings.getWorldName()
        );
        this.setMOTD(this.getServerOwner() + " - " + this.worldServers[0].getWorldInfo().getWorldName());
        return true;
    }

    @Override
    public void tick()
    {
        boolean isGamePaused = this.isGamePaused;
        this.isGamePaused = Minecraft.getMinecraft().getNetHandler() != null && Minecraft.getMinecraft().isGamePaused();

        if (!isGamePaused && this.isGamePaused)
        {
            logger.info("Saving and pausing game...");
            this.getConfigurationManager().saveAllPlayerData();
            this.saveAllWorlds(false);
        }

        if (this.isGamePaused)
        {
            synchronized (this.futureTaskQueue)
            {
                while (!this.futureTaskQueue.isEmpty())
                {
                    Util.runTask(this.futureTaskQueue.poll(), logger);
                }
            }
        }
        else
        {
            super.tick();

            if (this.mc.gameSettings.renderDistanceChunks != this.getConfigurationManager().getViewDistance())
            {
                logger.info("Changing view distance to {}, from {}", this.mc.gameSettings.renderDistanceChunks, this.getConfigurationManager().getViewDistance());
                this.getConfigurationManager().setViewDistance(this.mc.gameSettings.renderDistanceChunks);
            }

            if (this.mc.theWorld != null)
            {
                WorldInfo worldInfo = this.worldServers[0].getWorldInfo();
                WorldInfo clientWorldInfo = this.mc.theWorld.getWorldInfo();

                if (!worldInfo.isDifficultyLocked() && clientWorldInfo.getDifficulty() != worldInfo.getDifficulty())
                {
                    logger.info("Changing difficulty to {}, from {}", clientWorldInfo.getDifficulty(), worldInfo.getDifficulty());
                    this.setDifficultyForAllWorlds(clientWorldInfo.getDifficulty());
                }
                else if (clientWorldInfo.isDifficultyLocked() && !worldInfo.isDifficultyLocked())
                {
                    logger.info("Locking difficulty to {}", new Object[] {clientWorldInfo.getDifficulty()});

                    for (WorldServer worldServer : this.worldServers)
                    {
                        if (worldServer != null)
                        {
                            worldServer.getWorldInfo().setDifficultyLocked(true);
                        }
                    }
                }
            }
        }
    }

    @Override
    public boolean canStructuresSpawn()
    {
        return false;
    }

    @Override
    public WorldSettings.GameType getGameType()
    {
        return this.theWorldSettings.getGameType();
    }

    @Override
    public EnumDifficulty getDifficulty()
    {
        return this.mc.theWorld.getWorldInfo().getDifficulty();
    }

    @Override
    public boolean isHardcore()
    {
        return this.theWorldSettings.getHardcoreEnabled();
    }

    @Override
    public boolean shouldBroadcastRconToOps()
    {
        return true;
    }

    @Override
    public boolean shouldBroadcastConsoleToOps()
    {
        return true;
    }

    @Override
    public File getDataDirectory()
    {
        return this.mc.mcDataDir;
    }

    @Override
    public boolean isDedicatedServer()
    {
        return false;
    }

    @Override
    public boolean shouldUseNativeTransport()
    {
        return false;
    }

    @Override
    protected void finalTick(CrashReport report)
    {
        this.mc.crashed(report);
    }

    @Override
    public CrashReport addServerInfoToCrashReport(CrashReport report)
    {
        report = super.addServerInfoToCrashReport(report);
        report.getCategory().addCrashSectionCallable("Type", new Callable<String>()
        {
            public String call() throws Exception
            {
                return "Integrated Server (map_client.txt)";
            }
        });
        report.getCategory()
        .addCrashSectionCallable(
            "Is Modded",
            new Callable<String>()
            {
                public String call() throws Exception
                {
                    String clientModName = ClientBrandRetriever.getClientModName();

                    if (!clientModName.equals("vanilla"))
                    {
                        return "Definitely; Client brand changed to '" + clientModName + "'";
                    }
                    else
                    {
                        clientModName = IntegratedServer.this.getServerModName();

                        if (!clientModName.equals("vanilla"))
                        {
                            return "Definitely; Server brand changed to '" + clientModName + "'";
                        }
                        else
                        {
                            return Minecraft.class.getSigners() == null
                                   ? "Very likely; Jar signature invalidated"
                                   : "Probably not. Jar signature remains and both client + server brands are untouched.";
                        }
                    }
                }
            }
        );
        return report;
    }

    @Override
    public void setDifficultyForAllWorlds(EnumDifficulty difficulty)
    {
        super.setDifficultyForAllWorlds(difficulty);

        if (this.mc.theWorld != null)
        {
            this.mc.theWorld.getWorldInfo().setDifficulty(difficulty);
        }
    }

    @Override
    public void addServerStatsToSnooper(PlayerUsageSnooper playerSnooper)
    {
        super.addServerStatsToSnooper(playerSnooper);
        playerSnooper.addClientStat("snooper_partner", this.mc.getPlayerUsageSnooper().getUniqueID());
    }

    @Override
    public boolean isSnooperEnabled()
    {
        return Minecraft.getMinecraft().isSnooperEnabled();
    }

    @Override
    public String shareToLAN(WorldSettings.GameType type, boolean allowCheats)
    {
        try
        {
            int port = -1;

            try
            {
                port = HttpUtil.getSuitableLanPort();
            }
            catch (IOException ioException)
            {
            }

            if (port <= 0)
            {
                port = 25564;
            }

            this.getNetworkSystem().addLanEndpoint(null, port);
            logger.info("Started on " + port);
            this.isPublic = true;
            this.lanServerPing = new ThreadLanServerPing(this.getMOTD(), port + "");
            this.lanServerPing.start();
            this.getConfigurationManager().setGameType(type);
            this.getConfigurationManager().setCommandsAllowedForAll(allowCheats);
            return port + "";
        }
        catch (IOException lanBindException)
        {
            return null;
        }
    }

    @Override
    public void stopServer()
    {
        super.stopServer();

        if (this.lanServerPing != null)
        {
            this.lanServerPing.interrupt();
            this.lanServerPing = null;
        }
    }

    @Override
    public void initiateShutdown()
    {
        Futures.getUnchecked(this.addScheduledTask(new Runnable()
        {
            @Override
            public void run()
            {
                for (EntityPlayerMP entityPlayerMP : Lists.newArrayList(IntegratedServer.this.getConfigurationManager().getPlayerList()))
                {
                    IntegratedServer.this.getConfigurationManager().playerLoggedOut(entityPlayerMP);
                }
            }
        }));
        super.initiateShutdown();

        if (this.lanServerPing != null)
        {
            this.lanServerPing.interrupt();
            this.lanServerPing = null;
        }
    }

    public void setStaticInstance()
    {
        this.setInstance();
    }

    public boolean getPublic()
    {
        return this.isPublic;
    }

    @Override
    public void setGameType(WorldSettings.GameType gameMode)
    {
        this.getConfigurationManager().setGameType(gameMode);
    }

    @Override
    public boolean isCommandBlockEnabled()
    {
        return true;
    }

    @Override
    public int getOpPermissionLevel()
    {
        return 4;
    }
}
