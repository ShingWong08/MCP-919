package net.minecraft.server;

import com.google.common.base.Charsets;
import com.google.common.collect.Lists;
import com.google.common.collect.Queues;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListenableFutureTask;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufOutputStream;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.base64.Base64;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.Proxy;
import java.security.KeyPair;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import javax.imageio.ImageIO;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandManager;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.ServerCommandManager;
import net.minecraft.crash.CrashReport;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.NetworkSystem;
import net.minecraft.network.ServerStatusResponse;
import net.minecraft.network.play.server.S03PacketTimeUpdate;
import net.minecraft.profiler.IPlayerUsage;
import net.minecraft.profiler.PlayerUsageSnooper;
import net.minecraft.profiler.Profiler;
import net.minecraft.server.management.PlayerProfileCache;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.util.IThreadListener;
import net.minecraft.util.ITickable;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ReportedException;
import net.minecraft.util.Util;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.MinecraftException;
import net.minecraft.world.World;
import net.minecraft.world.WorldManager;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldServerMulti;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.storage.AnvilSaveConverter;
import net.minecraft.world.demo.DemoWorldServer;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.WorldInfo;
import org.apache.commons.lang3.Validate;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class MinecraftServer implements Runnable, ICommandSender, IThreadListener, IPlayerUsage
{
    private static final Logger logger = LogManager.getLogger();
    public static final File USER_CACHE_FILE = new File("usercache.json");
    private static MinecraftServer mcServer;
    private final ISaveFormat anvilConverterForAnvilFile;
    private final PlayerUsageSnooper usageSnooper = new PlayerUsageSnooper("server", this, getCurrentTimeMillis());
    private final File anvilFile;
    private final List<ITickable> playersOnline = Lists.newArrayList();
    protected final ICommandManager commandManager;
    public final Profiler theProfiler = new Profiler();
    private final NetworkSystem networkSystem;
    private final ServerStatusResponse statusResponse = new ServerStatusResponse();
    private final Random random = new Random();
    private int serverPort = -1;
    public WorldServer[] worldServers;
    private ServerConfigurationManager serverConfigManager;
    private boolean serverRunning = true;
    private boolean serverStopped;
    private int tickCounter;
    protected final Proxy serverProxy;
    public String currentTask;
    public int percentDone;
    private boolean onlineMode;
    private boolean canSpawnAnimals;
    private boolean canSpawnNPCs;
    private boolean pvpEnabled;
    private boolean allowFlight;
    private String motd;
    private int buildLimit;
    private int maxPlayerIdleMinutes = 0;
    public final long[] tickTimeArray = new long[100];
    public long[][] timeOfLastDimensionTick;
    private KeyPair serverKeyPair;
    private String serverOwner;
    private String folderName;
    private String worldName;
    private boolean isDemo;
    private boolean enableBonusChest;
    private boolean worldIsBeingDeleted;
    private String resourcePackUrl = "";
    private String resourcePackHash = "";
    private boolean serverIsRunning;
    private long timeOfLastWarning;
    private String userMessage;
    private boolean startProfiling;
    private boolean isGamemodeForced;
    private final SessionService sessionService;
    private long nanoTimeSinceStatusRefresh = 0L;
    private final GameProfileRepository profileRepo;
    private final PlayerProfileCache profileCache;
    protected final Queue<FutureTask<?>> futureTaskQueue = Queues.newArrayDeque();
    private Thread serverThread;
    private long currentTime = getCurrentTimeMillis();

    public MinecraftServer(Proxy proxy, File workDir)
    {
        this.serverProxy = proxy;
        mcServer = this;
        this.anvilFile = null;
        this.networkSystem = null;
        this.profileCache = new PlayerProfileCache(this, workDir);
        this.commandManager = null;
        this.anvilConverterForAnvilFile = null;
        MinecraftServicesDiscoveryService discoveryService = MinecraftServicesDiscoveryService.create(proxy);
        this.sessionService = discoveryService.createMinecraftSessionService();
        this.profileRepo = discoveryService.createProfileRepository();
    }

    public MinecraftServer(File workDir, Proxy proxy, File profileCacheDir)
    {
        this.serverProxy = proxy;
        mcServer = this;
        this.anvilFile = workDir;
        this.networkSystem = new NetworkSystem(this);
        this.profileCache = new PlayerProfileCache(this, profileCacheDir);
        this.commandManager = this.createNewCommandManager();
        this.anvilConverterForAnvilFile = new AnvilSaveConverter(workDir);
        MinecraftServicesDiscoveryService discoveryService = MinecraftServicesDiscoveryService.create(proxy);
        this.sessionService = discoveryService.createMinecraftSessionService();
        this.profileRepo = discoveryService.createProfileRepository();
    }

    protected ServerCommandManager createNewCommandManager()
    {
        return new ServerCommandManager();
    }

    protected abstract boolean startServer() throws IOException;

    protected void convertMapIfNeeded(String worldNameIn)
    {
        if (this.getActiveAnvilConverter().isOldMapFormat(worldNameIn))
        {
            logger.info("Converting map!");
            this.setUserMessage("menu.convertingLevel");
            this.getActiveAnvilConverter().convertMapFormat(worldNameIn, new IProgressUpdate()
            {
                private long startTime = MinecraftServer.getCurrentTimeMillis();
                @Override
                public void displaySavingString(String message)
                {
                }
                @Override
                public void resetProgressAndMessage(String message)
                {
                }
                @Override
                public void setLoadingProgress(int progress)
                {
                    if (MinecraftServer.getCurrentTimeMillis() - this.startTime >= 1000L)
                    {
                        this.startTime = MinecraftServer.getCurrentTimeMillis();
                        MinecraftServer.logger.info("Converting... " + progress + "%");
                    }
                }
                @Override
                public void setDoneWorking()
                {
                }
                @Override
                public void displayLoadingString(String message)
                {
                }
            });
        }
    }

    protected synchronized void setUserMessage(String message)
    {
        this.userMessage = message;
    }

    public synchronized String getUserMessage()
    {
        return this.userMessage;
    }

    protected void loadAllWorlds(String saveName, String worldNameIn, long seed, WorldType type, String worldNameIn2)
    {
        this.convertMapIfNeeded(saveName);
        this.setUserMessage("menu.loadingLevel");
        this.worldServers = new WorldServer[3];
        this.timeOfLastDimensionTick = new long[this.worldServers.length][100];
        ISaveHandler saveLoader = this.anvilConverterForAnvilFile.getSaveLoader(saveName, true);
        this.setResourcePackFromWorld(this.getFolderName(), saveLoader);
        WorldInfo worldInfo = saveLoader.loadWorldInfo();
        WorldSettings worldSettings;

        if (worldInfo == null)
        {
            if (this.isDemo())
            {
                worldSettings = DemoWorldServer.demoWorldSettings;
            }
            else
            {
                worldSettings = new WorldSettings(seed, this.getGameType(), this.canStructuresSpawn(), this.isHardcore(), type);
                worldSettings.setWorldName(worldNameIn2);

                if (this.enableBonusChest)
                {
                    worldSettings.enableBonusChest();
                }
            }

            worldInfo = new WorldInfo(worldSettings, worldNameIn);
        }
        else
        {
            worldInfo.setWorldName(worldNameIn);
            worldSettings = new WorldSettings(worldInfo);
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

                this.worldServers[index].initialize(worldSettings);
            }
            else
            {
                this.worldServers[index] = (WorldServer)new WorldServerMulti(this, saveLoader, dimensionId, this.worldServers[0], this.theProfiler).init();
            }

            this.worldServers[index].addWorldAccess(new WorldManager(this, this.worldServers[index]));

            if (!this.isSinglePlayer())
            {
                this.worldServers[index].getWorldInfo().setGameType(this.getGameType());
            }
        }

        this.serverConfigManager.setPlayerManager(this.worldServers);
        this.setDifficultyForAllWorlds(this.getDifficulty());
        this.initialWorldChunkLoad();
    }

    protected void initialWorldChunkLoad()
    {
        int chunkSizeBlocks = 16;
        int chunkBitShift = 4;
        int spawnRadiusBlocks = 192;
        int totalChunkCount = 625;
        int loadedChunkCount = 0;
        this.setUserMessage("menu.generatingTerrain");
        int dimensionIndex = 0;
        logger.info("Preparing start region for level " + dimensionIndex);
        WorldServer worldServer = this.worldServers[dimensionIndex];
        BlockPos spawnPoint = worldServer.getSpawnPoint();
        long currentTimeMillis = getCurrentTimeMillis();

        for (int index = -192; index <= 192 && this.isServerRunning(); index += 16)
        {
            for (int offsetZ = -192; offsetZ <= 192 && this.isServerRunning(); offsetZ += 16)
            {
                long nowMillis = getCurrentTimeMillis();

                if (nowMillis - currentTimeMillis > 1000L)
                {
                    this.outputPercentRemaining("Preparing spawn area", loadedChunkCount * 100 / 625);
                    currentTimeMillis = nowMillis;
                }

                loadedChunkCount++;
                worldServer.theChunkProviderServer.loadChunk(spawnPoint.getX() + index >> 4, spawnPoint.getZ() + offsetZ >> 4);
            }
        }

        this.clearCurrentTask();
    }

    protected void setResourcePackFromWorld(String worldNameIn, ISaveHandler saveHandlerIn)
    {
        File resourcePackFile = new File(saveHandlerIn.getWorldDirectory(), "resources.zip");

        if (resourcePackFile.isFile())
        {
            this.setResourcePack("level://" + worldNameIn + "/" + resourcePackFile.getName(), "");
        }
    }

    public abstract boolean canStructuresSpawn();

    public abstract WorldSettings.GameType getGameType();

    public abstract EnumDifficulty getDifficulty();

    public abstract boolean isHardcore();

    public abstract int getOpPermissionLevel();

    public abstract boolean shouldBroadcastRconToOps();

    public abstract boolean shouldBroadcastConsoleToOps();

    protected void outputPercentRemaining(String message, int percent)
    {
        this.currentTask = message;
        this.percentDone = percent;
        logger.info(message + ": " + percent + "%");
    }

    protected void clearCurrentTask()
    {
        this.currentTask = null;
        this.percentDone = 0;
    }

    protected void saveAllWorlds(boolean dontLog)
    {
        if (!this.worldIsBeingDeleted)
        {
            for (WorldServer worldServer : this.worldServers)
            {
                if (worldServer != null)
                {
                    if (!dontLog)
                    {
                        logger.info("Saving chunks for level '" + worldServer.getWorldInfo().getWorldName() + "'/" + worldServer.provider.getDimensionName());
                    }

                    try
                    {
                        worldServer.saveAllChunks(true, null);
                    }
                    catch (MinecraftException minecraftException)
                    {
                        logger.warn(minecraftException.getMessage());
                    }
                }
            }
        }
    }

    public void stopServer()
    {
        if (!this.worldIsBeingDeleted)
        {
            logger.info("Stopping server");

            if (this.getNetworkSystem() != null)
            {
                this.getNetworkSystem().terminateEndpoints();
            }

            if (this.serverConfigManager != null)
            {
                logger.info("Saving players");
                this.serverConfigManager.saveAllPlayerData();
                this.serverConfigManager.removeAllPlayers();
            }

            if (this.worldServers != null)
            {
                logger.info("Saving worlds");
                this.saveAllWorlds(false);

                for (int index = 0; index < this.worldServers.length; index++)
                {
                    WorldServer worldServer = this.worldServers[index];
                    worldServer.flush();
                }
            }

            if (this.usageSnooper.isSnooperRunning())
            {
                this.usageSnooper.stopSnooper();
            }
        }
    }

    public boolean isServerRunning()
    {
        return this.serverRunning;
    }

    public void initiateShutdown()
    {
        this.serverRunning = false;
    }

    protected void setInstance()
    {
        mcServer = this;
    }

    @Override
    public void run()
    {
        try
        {
            if (this.startServer())
            {
                this.currentTime = getCurrentTimeMillis();
                long unprocessedMillis = 0L;
                this.statusResponse.setServerDescription(new ChatComponentText(this.motd));
                this.statusResponse.setProtocolVersionInfo(new ServerStatusResponse.MinecraftProtocolVersionIdentifier("1.8.9", 47));
                this.addFaviconToStatusResponse(this.statusResponse);

                while (this.serverRunning)
                {
                    long currentTimeMillis = getCurrentTimeMillis();
                    long elapsedMillis = currentTimeMillis - this.currentTime;

                    if (elapsedMillis > 2000L && this.currentTime - this.timeOfLastWarning >= 15000L)
                    {
                        logger.warn(
                            "Can't keep up! Did the system time change, or is the server overloaded? Running {}ms behind, skipping {} tick(s)", elapsedMillis, elapsedMillis / 50L
                        );
                        elapsedMillis = 2000L;
                        this.timeOfLastWarning = this.currentTime;
                    }

                    if (elapsedMillis < 0L)
                    {
                        logger.warn("Time ran backwards! Did the system time change?");
                        elapsedMillis = 0L;
                    }

                    unprocessedMillis += elapsedMillis;
                    this.currentTime = currentTimeMillis;

                    if (this.worldServers[0].areAllPlayersAsleep())
                    {
                        this.tick();
                        unprocessedMillis = 0L;
                    }
                    else
                    {
                        while (unprocessedMillis > 50L)
                        {
                            unprocessedMillis -= 50L;
                            this.tick();
                        }
                    }

                    Thread.sleep(Math.max(1L, 50L - unprocessedMillis));
                    this.serverIsRunning = true;
                }
            }
            else
            {
                this.finalTick(null);
            }
        }
        catch (Throwable unexpectedException)
        {
            logger.error("Encountered an unexpected exception", unexpectedException);
            CrashReport crashReport = null;

            if (unexpectedException instanceof ReportedException)
            {
                crashReport = this.addServerInfoToCrashReport(((ReportedException)unexpectedException).getCrashReport());
            }
            else
            {
                crashReport = this.addServerInfoToCrashReport(new CrashReport("Exception in server tick loop", unexpectedException));
            }

            File crashReportFile = new File(
                new File(this.getDataDirectory(), "crash-reports"), "crash-" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + "-server.txt"
            );

            if (crashReport.saveToFile(crashReportFile))
            {
                logger.error("This crash report has been saved to: " + crashReportFile.getAbsolutePath());
            }
            else
            {
                logger.error("We were unable to save this crash report to disk.");
            }

            this.finalTick(crashReport);
        }
        finally
        {
            try
            {
                this.serverStopped = true;
                this.stopServer();
            }
            catch (Throwable throwable)
            {
                logger.error("Exception stopping the server", throwable);
            }
            finally
            {
                this.systemExitNow();
            }
        }
    }

    private void addFaviconToStatusResponse(ServerStatusResponse response)
    {
        File file = this.getFile("server-icon.png");

        if (file.isFile())
        {
            ByteBuf byteBuf = Unpooled.buffer();

            try
            {
                BufferedImage bufferedImage = ImageIO.read(file);
                Validate.validState(bufferedImage.getWidth() == 64, "Must be 64 pixels wide");
                Validate.validState(bufferedImage.getHeight() == 64, "Must be 64 pixels high");
                ImageIO.write(bufferedImage, "PNG", new ByteBufOutputStream(byteBuf));
                ByteBuf base64Buf = Base64.encode(byteBuf);
                response.setFavicon("data:image/png;base64," + base64Buf.toString(Charsets.UTF_8));
            }
            catch (Exception exception)
            {
                logger.error("Couldn't load server icon", exception);
            }
            finally
            {
                byteBuf.release();
            }
        }
    }

    public File getDataDirectory()
    {
        return new File(".");
    }

    protected void finalTick(CrashReport report)
    {
    }

    protected void systemExitNow()
    {
    }

    public void tick()
    {
        long nanoTimeSinceStatusRefresh = System.nanoTime();
        this.tickCounter++;

        if (this.startProfiling)
        {
            this.startProfiling = false;
            this.theProfiler.profilingEnabled = true;
            this.theProfiler.clearProfiling();
        }

        this.theProfiler.startSection("root");
        this.updateTimeLightAndEntities();

        if (nanoTimeSinceStatusRefresh - this.nanoTimeSinceStatusRefresh >= 5000000000L)
        {
            this.nanoTimeSinceStatusRefresh = nanoTimeSinceStatusRefresh;
            this.statusResponse.setPlayerCountData(new ServerStatusResponse.PlayerCountData(this.getMaxPlayers(), this.getCurrentPlayerCount()));
            GameProfile[] gameProfiles = new GameProfile[Math.min(this.getCurrentPlayerCount(), 12)];
            int randomIntegerInRange = MathHelper.getRandomIntegerInRange(this.random, 0, this.getCurrentPlayerCount() - gameProfiles.length);

            for (int index = 0; index < gameProfiles.length; index++)
            {
                gameProfiles[index] = this.serverConfigManager.getPlayerList().get(randomIntegerInRange + index).getGameProfile();
            }

            Collections.shuffle(Arrays.asList(gameProfiles));
            this.statusResponse.getPlayerCountData().setPlayers(gameProfiles);
        }

        if (this.tickCounter % 900 == 0)
        {
            this.theProfiler.startSection("save");
            this.serverConfigManager.saveAllPlayerData();
            this.saveAllWorlds(true);
            this.theProfiler.endSection();
        }

        this.theProfiler.startSection("tallying");
        this.tickTimeArray[this.tickCounter % 100] = System.nanoTime() - nanoTimeSinceStatusRefresh;
        this.theProfiler.endSection();
        this.theProfiler.startSection("snooper");

        if (!this.usageSnooper.isSnooperRunning() && this.tickCounter > 100)
        {
            this.usageSnooper.startSnooper();
        }

        if (this.tickCounter % 6000 == 0)
        {
            this.usageSnooper.addMemoryStatsToSnooper();
        }

        this.theProfiler.endSection();
        this.theProfiler.endSection();
    }

    public void updateTimeLightAndEntities()
    {
        this.theProfiler.startSection("jobs");

        synchronized (this.futureTaskQueue)
        {
            while (!this.futureTaskQueue.isEmpty())
            {
                Util.runTask(this.futureTaskQueue.poll(), logger);
            }
        }

        this.theProfiler.endStartSection("levels");

        for (int index = 0; index < this.worldServers.length; index++)
        {
            long tickStartNanos = System.nanoTime();

            if (index == 0 || this.getAllowNether())
            {
                WorldServer worldServer = this.worldServers[index];
                this.theProfiler.startSection(worldServer.getWorldInfo().getWorldName());

                if (this.tickCounter % 20 == 0)
                {
                    this.theProfiler.startSection("timeSync");
                    this.serverConfigManager
                    .sendPacketToAllPlayersInDimension(
                        new S03PacketTimeUpdate(worldServer.getTotalWorldTime(), worldServer.getWorldTime(), worldServer.getGameRules().getBoolean("doDaylightCycle")),
                        worldServer.provider.getDimensionId()
                    );
                    this.theProfiler.endSection();
                }

                this.theProfiler.startSection("tick");

                try
                {
                    worldServer.tick();
                }
                catch (Throwable worldTickException)
                {
                    CrashReport crashReport = CrashReport.makeCrashReport(worldTickException, "Exception ticking world");
                    worldServer.addWorldInfoToCrashReport(crashReport);
                    throw new ReportedException(crashReport);
                }

                try
                {
                    worldServer.updateEntities();
                }
                catch (Throwable throwable)
                {
                    CrashReport entitiesCrashReport = CrashReport.makeCrashReport(throwable, "Exception ticking world entities");
                    worldServer.addWorldInfoToCrashReport(entitiesCrashReport);
                    throw new ReportedException(entitiesCrashReport);
                }

                this.theProfiler.endSection();
                this.theProfiler.startSection("tracker");
                worldServer.getEntityTracker().updateTrackedEntities();
                this.theProfiler.endSection();
                this.theProfiler.endSection();
            }

            this.timeOfLastDimensionTick[index][this.tickCounter % 100] = System.nanoTime() - tickStartNanos;
        }

        this.theProfiler.endStartSection("connection");
        this.getNetworkSystem().networkTick();
        this.theProfiler.endStartSection("players");
        this.serverConfigManager.onTick();
        this.theProfiler.endStartSection("tickables");

        for (int tickableIndex = 0; tickableIndex < this.playersOnline.size(); tickableIndex++)
        {
            this.playersOnline.get(tickableIndex).update();
        }

        this.theProfiler.endSection();
    }

    public boolean getAllowNether()
    {
        return true;
    }

    public void startServerThread()
    {
        this.serverThread = new Thread(this, "Server thread");
        this.serverThread.start();
    }

    public File getFile(String fileName)
    {
        return new File(this.getDataDirectory(), fileName);
    }

    public void logWarning(String msg)
    {
        logger.warn(msg);
    }

    public WorldServer worldServerForDimension(int dimension)
    {
        if (dimension == -1)
        {
            return this.worldServers[1];
        }
        else
        {
            return dimension == 1 ? this.worldServers[2] : this.worldServers[0];
        }
    }

    public String getMinecraftVersion()
    {
        return "1.8.9";
    }

    public int getCurrentPlayerCount()
    {
        return this.serverConfigManager.getCurrentPlayerCount();
    }

    public int getMaxPlayers()
    {
        return this.serverConfigManager.getMaxPlayers();
    }

    public String[] getAllUsernames()
    {
        return this.serverConfigManager.getAllUsernames();
    }

    public GameProfile[] getGameProfiles()
    {
        return this.serverConfigManager.getAllProfiles();
    }

    public String getServerModName()
    {
        return "vanilla";
    }

    public CrashReport addServerInfoToCrashReport(CrashReport report)
    {
        report.getCategory().addCrashSectionCallable("Profiler Position", new Callable<String>()
        {
            public String call() throws Exception
            {
                return MinecraftServer.this.theProfiler.profilingEnabled ? MinecraftServer.this.theProfiler.getNameOfLastSection() : "N/A (disabled)";
            }
        });

        if (this.serverConfigManager != null)
        {
            report.getCategory()
            .addCrashSectionCallable(
                "Player Count",
                new Callable<String>()
                {
                    public String call()
                    {
                        return MinecraftServer.this.serverConfigManager.getCurrentPlayerCount()
                               + " / "
                               + MinecraftServer.this.serverConfigManager.getMaxPlayers()
                               + "; "
                               + MinecraftServer.this.serverConfigManager.getPlayerList();
                    }
                }
            );
        }

        return report;
    }

    public List<String> getTabCompletions(ICommandSender sender, String input, BlockPos pos)
    {
        List<String> list = Lists.newArrayList();

        if (input.startsWith("/"))
        {
            input = input.substring(1);
            boolean isCompletingCommandName = !input.contains(" ");
            List<String> tabCompletionOptions = this.commandManager.getTabCompletionOptions(sender, input, pos);

            if (tabCompletionOptions != null)
            {
                for (String string : tabCompletionOptions)
                {
                    if (isCompletingCommandName)
                    {
                        list.add("/" + string);
                    }
                    else
                    {
                        list.add(string);
                    }
                }
            }

            return list;
        }
        else
        {
            String[] strings = input.split(" ", -1);
            String original = strings[strings.length - 1];

            for (String region : this.serverConfigManager.getAllUsernames())
            {
                if (CommandBase.doesStringStartWith(original, region))
                {
                    list.add(region);
                }
            }

            return list;
        }
    }

    public static MinecraftServer getServer()
    {
        return mcServer;
    }

    public boolean isAnvilFileSet()
    {
        return this.anvilFile != null;
    }

    @Override
    public String getName()
    {
        return "Server";
    }

    @Override
    public void addChatMessage(IChatComponent component)
    {
        logger.info(component.getUnformattedText());
    }

    @Override
    public boolean canCommandSenderUseCommand(int permLevel, String commandName)
    {
        return true;
    }

    public ICommandManager getCommandManager()
    {
        return this.commandManager;
    }

    public KeyPair getKeyPair()
    {
        return this.serverKeyPair;
    }

    public String getServerOwner()
    {
        return this.serverOwner;
    }

    public void setServerOwner(String owner)
    {
        this.serverOwner = owner;
    }

    public boolean isSinglePlayer()
    {
        return this.serverOwner != null;
    }

    public String getFolderName()
    {
        return this.folderName;
    }

    public void setFolderName(String name)
    {
        this.folderName = name;
    }

    public void setWorldName(String worldName)
    {
        this.worldName = worldName;
    }

    public String getWorldName()
    {
        return this.worldName;
    }

    public void setKeyPair(KeyPair keyPair)
    {
        this.serverKeyPair = keyPair;
    }

    public void setDifficultyForAllWorlds(EnumDifficulty difficulty)
    {
        for (int index = 0; index < this.worldServers.length; index++)
        {
            World world = this.worldServers[index];

            if (world != null)
            {
                if (world.getWorldInfo().isHardcoreModeEnabled())
                {
                    world.getWorldInfo().setDifficulty(EnumDifficulty.HARD);
                    world.setAllowedSpawnTypes(true, true);
                }
                else if (this.isSinglePlayer())
                {
                    world.getWorldInfo().setDifficulty(difficulty);
                    world.setAllowedSpawnTypes(world.getDifficulty() != EnumDifficulty.PEACEFUL, true);
                }
                else
                {
                    world.getWorldInfo().setDifficulty(difficulty);
                    world.setAllowedSpawnTypes(this.allowSpawnMonsters(), this.canSpawnAnimals);
                }
            }
        }
    }

    protected boolean allowSpawnMonsters()
    {
        return true;
    }

    public boolean isDemo()
    {
        return this.isDemo;
    }

    public void setDemo(boolean demo)
    {
        this.isDemo = demo;
    }

    public void canCreateBonusChest(boolean enable)
    {
        this.enableBonusChest = enable;
    }

    public ISaveFormat getActiveAnvilConverter()
    {
        return this.anvilConverterForAnvilFile;
    }

    public void deleteWorldAndStopServer()
    {
        this.worldIsBeingDeleted = true;
        this.getActiveAnvilConverter().flushCache();

        for (int index = 0; index < this.worldServers.length; index++)
        {
            WorldServer worldServer = this.worldServers[index];

            if (worldServer != null)
            {
                worldServer.flush();
            }
        }

        this.getActiveAnvilConverter().deleteWorldDirectory(this.worldServers[0].getSaveHandler().getWorldDirectoryName());
        this.initiateShutdown();
    }

    public String getResourcePackUrl()
    {
        return this.resourcePackUrl;
    }

    public String getResourcePackHash()
    {
        return this.resourcePackHash;
    }

    public void setResourcePack(String url, String hash)
    {
        this.resourcePackUrl = url;
        this.resourcePackHash = hash;
    }

    @Override
    public void addServerStatsToSnooper(PlayerUsageSnooper playerSnooper)
    {
        playerSnooper.addClientStat("whitelist_enabled", false);
        playerSnooper.addClientStat("whitelist_count", 0);

        if (this.serverConfigManager != null)
        {
            playerSnooper.addClientStat("players_current", this.getCurrentPlayerCount());
            playerSnooper.addClientStat("players_max", this.getMaxPlayers());
            playerSnooper.addClientStat("players_seen", this.serverConfigManager.getAvailablePlayerDat().length);
        }

        playerSnooper.addClientStat("uses_auth", this.onlineMode);
        playerSnooper.addClientStat("gui_state", this.getGuiEnabled() ? "enabled" : "disabled");
        playerSnooper.addClientStat("run_time", (getCurrentTimeMillis() - playerSnooper.getMinecraftStartTimeMillis()) / 60L * 1000L);
        playerSnooper.addClientStat("avg_tick_ms", (int)(MathHelper.average(this.tickTimeArray) * 1.0E-6));
        int statValue = 0;

        if (this.worldServers != null)
        {
            for (int index = 0; index < this.worldServers.length; index++)
            {
                if (this.worldServers[index] != null)
                {
                    WorldServer worldServer = this.worldServers[index];
                    WorldInfo worldInfo = worldServer.getWorldInfo();
                    playerSnooper.addClientStat("world[" + statValue + "][dimension]", worldServer.provider.getDimensionId());
                    playerSnooper.addClientStat("world[" + statValue + "][mode]", worldInfo.getGameType());
                    playerSnooper.addClientStat("world[" + statValue + "][difficulty]", worldServer.getDifficulty());
                    playerSnooper.addClientStat("world[" + statValue + "][hardcore]", worldInfo.isHardcoreModeEnabled());
                    playerSnooper.addClientStat("world[" + statValue + "][generator_name]", worldInfo.getTerrainType().getWorldTypeName());
                    playerSnooper.addClientStat("world[" + statValue + "][generator_version]", worldInfo.getTerrainType().getGeneratorVersion());
                    playerSnooper.addClientStat("world[" + statValue + "][height]", this.buildLimit);
                    playerSnooper.addClientStat("world[" + statValue + "][chunks_loaded]", worldServer.getChunkProvider().getLoadedChunkCount());
                    statValue++;
                }
            }
        }

        playerSnooper.addClientStat("worlds", statValue);
    }

    @Override
    public void addServerTypeToSnooper(PlayerUsageSnooper playerSnooper)
    {
        playerSnooper.addStatToSnooper("singleplayer", this.isSinglePlayer());
        playerSnooper.addStatToSnooper("server_brand", this.getServerModName());
        playerSnooper.addStatToSnooper("gui_supported", GraphicsEnvironment.isHeadless() ? "headless" : "supported");
        playerSnooper.addStatToSnooper("dedicated", this.isDedicatedServer());
    }

    @Override
    public boolean isSnooperEnabled()
    {
        return true;
    }

    public abstract boolean isDedicatedServer();

    public boolean isServerInOnlineMode()
    {
        return this.onlineMode;
    }

    public void setOnlineMode(boolean online)
    {
        this.onlineMode = online;
    }

    public boolean getCanSpawnAnimals()
    {
        return this.canSpawnAnimals;
    }

    public void setCanSpawnAnimals(boolean spawnAnimals)
    {
        this.canSpawnAnimals = spawnAnimals;
    }

    public boolean getCanSpawnNPCs()
    {
        return this.canSpawnNPCs;
    }

    public abstract boolean shouldUseNativeTransport();

    public void setCanSpawnNPCs(boolean spawnNpcs)
    {
        this.canSpawnNPCs = spawnNpcs;
    }

    public boolean isPVPEnabled()
    {
        return this.pvpEnabled;
    }

    public void setAllowPvp(boolean allowPvp)
    {
        this.pvpEnabled = allowPvp;
    }

    public boolean isFlightAllowed()
    {
        return this.allowFlight;
    }

    public void setAllowFlight(boolean allow)
    {
        this.allowFlight = allow;
    }

    public abstract boolean isCommandBlockEnabled();

    public String getMOTD()
    {
        return this.motd;
    }

    public void setMOTD(String motdIn)
    {
        this.motd = motdIn;
    }

    public int getBuildLimit()
    {
        return this.buildLimit;
    }

    public void setBuildLimit(int maxBuildHeight)
    {
        this.buildLimit = maxBuildHeight;
    }

    public boolean isServerStopped()
    {
        return this.serverStopped;
    }

    public ServerConfigurationManager getConfigurationManager()
    {
        return this.serverConfigManager;
    }

    public void setConfigManager(ServerConfigurationManager configManager)
    {
        this.serverConfigManager = configManager;
    }

    public void setGameType(WorldSettings.GameType gameMode)
    {
        for (int index = 0; index < this.worldServers.length; index++)
        {
            getServer().worldServers[index].getWorldInfo().setGameType(gameMode);
        }
    }

    public NetworkSystem getNetworkSystem()
    {
        return this.networkSystem;
    }

    public boolean serverIsInRunLoop()
    {
        return this.serverIsRunning;
    }

    public boolean getGuiEnabled()
    {
        return false;
    }

    public abstract String shareToLAN(WorldSettings.GameType type, boolean allowCheats);

    public int getTickCounter()
    {
        return this.tickCounter;
    }

    public void enableProfiling()
    {
        this.startProfiling = true;
    }

    public PlayerUsageSnooper getPlayerUsageSnooper()
    {
        return this.usageSnooper;
    }

    @Override
    public BlockPos getPosition()
    {
        return BlockPos.ORIGIN;
    }

    @Override
    public Vec3 getPositionVector()
    {
        return new Vec3(0.0, 0.0, 0.0);
    }

    @Override
    public World getEntityWorld()
    {
        return this.worldServers[0];
    }

    @Override
    public Entity getCommandSenderEntity()
    {
        return null;
    }

    public int getSpawnProtectionSize()
    {
        return 16;
    }

    public boolean isBlockProtected(World worldIn, BlockPos pos, EntityPlayer playerIn)
    {
        return false;
    }

    public boolean getForceGamemode()
    {
        return this.isGamemodeForced;
    }

    public Proxy getServerProxy()
    {
        return this.serverProxy;
    }

    public static long getCurrentTimeMillis()
    {
        return System.currentTimeMillis();
    }

    public int getMaxPlayerIdleMinutes()
    {
        return this.maxPlayerIdleMinutes;
    }

    public void setPlayerIdleTimeout(int idleTimeout)
    {
        this.maxPlayerIdleMinutes = idleTimeout;
    }

    @Override
    public IChatComponent getDisplayName()
    {
        return new ChatComponentText(this.getName());
    }

    public boolean isAnnouncingPlayerAchievements()
    {
        return true;
    }

    public SessionService getMinecraftSessionService()
    {
        return this.sessionService;
    }

    public GameProfileRepository getGameProfileRepository()
    {
        return this.profileRepo;
    }

    public PlayerProfileCache getPlayerProfileCache()
    {
        return this.profileCache;
    }

    public ServerStatusResponse getServerStatusResponse()
    {
        return this.statusResponse;
    }

    public void refreshStatusNextTick()
    {
        this.nanoTimeSinceStatusRefresh = 0L;
    }

    public Entity getEntityFromUuid(UUID uuid)
    {
        for (WorldServer worldServer : this.worldServers)
        {
            if (worldServer != null)
            {
                Entity entity = worldServer.getEntityFromUuid(uuid);

                if (entity != null)
                {
                    return entity;
                }
            }
        }

        return null;
    }

    @Override
    public boolean sendCommandFeedback()
    {
        return getServer().worldServers[0].getGameRules().getBoolean("sendCommandFeedback");
    }

    @Override
    public void setCommandStat(CommandResultStats.Type type, int amount)
    {
    }

    public int getMaxWorldSize()
    {
        return 29999984;
    }

    public <V> ListenableFuture<V> callFromMainThread(Callable<V> callable)
    {
        Validate.notNull(callable);

        if (!this.isCallingFromMinecraftThread() && !this.isServerStopped())
        {
            ListenableFutureTask<V> listenableFutureTask = ListenableFutureTask.create(callable);

            synchronized (this.futureTaskQueue)
            {
                this.futureTaskQueue.add(listenableFutureTask);
                return listenableFutureTask;
            }
        }
        else
        {
            try
            {
                return Futures.immediateFuture(callable.call());
            }
            catch (Exception exception)
            {
                return Futures.immediateFailedFuture(exception);
            }
        }
    }

    @Override
    public ListenableFuture<Object> addScheduledTask(Runnable runnableToSchedule)
    {
        Validate.notNull(runnableToSchedule);
        return this.callFromMainThread(Executors.callable(runnableToSchedule));
    }

    @Override
    public boolean isCallingFromMinecraftThread()
    {
        return Thread.currentThread() == this.serverThread;
    }

    public int getNetworkCompressionTreshold()
    {
        return 256;
    }
}
