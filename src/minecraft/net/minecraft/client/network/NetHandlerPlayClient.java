package net.minecraft.client.network;

import com.google.common.util.concurrent.MoreExecutors;
import com.google.common.collect.Maps;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.client.ClientBrandRetriever;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.GuardianSound;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiScreenDemo;
import net.minecraft.client.gui.GuiWinGame;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.gui.IProgressMeter;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.EntityPickupFX;
import net.minecraft.client.player.inventory.ContainerLocalMenu;
import net.minecraft.client.player.inventory.LocalBlockIntercommunication;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.DataWatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.NpcMerchant;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.item.EntityEnderEye;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityExpBottle;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Items;
import net.minecraft.inventory.AnimalChest;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.PacketThreadUtil;
import net.minecraft.network.play.INetHandlerPlayClient;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C0FPacketConfirmTransaction;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.client.C19PacketResourcePackStatus;
import net.minecraft.network.play.server.S00PacketKeepAlive;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S03PacketTimeUpdate;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import net.minecraft.network.play.server.S05PacketSpawnPosition;
import net.minecraft.network.play.server.S06PacketUpdateHealth;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S09PacketHeldItemChange;
import net.minecraft.network.play.server.S0APacketUseBed;
import net.minecraft.network.play.server.S0BPacketAnimation;
import net.minecraft.network.play.server.S0CPacketSpawnPlayer;
import net.minecraft.network.play.server.S0DPacketCollectItem;
import net.minecraft.network.play.server.S0EPacketSpawnObject;
import net.minecraft.network.play.server.S0FPacketSpawnMob;
import net.minecraft.network.play.server.S10PacketSpawnPainting;
import net.minecraft.network.play.server.S11PacketSpawnExperienceOrb;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S13PacketDestroyEntities;
import net.minecraft.network.play.server.S14PacketEntity;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.network.play.server.S19PacketEntityHeadLook;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.network.play.server.S1BPacketEntityAttach;
import net.minecraft.network.play.server.S1CPacketEntityMetadata;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.network.play.server.S1FPacketSetExperience;
import net.minecraft.network.play.server.S20PacketEntityProperties;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.network.play.server.S22PacketMultiBlockChange;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.network.play.server.S24PacketBlockAction;
import net.minecraft.network.play.server.S25PacketBlockBreakAnim;
import net.minecraft.network.play.server.S26PacketMapChunkBulk;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.network.play.server.S28PacketEffect;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.network.play.server.S2CPacketSpawnGlobalEntity;
import net.minecraft.network.play.server.S2DPacketOpenWindow;
import net.minecraft.network.play.server.S2EPacketCloseWindow;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.network.play.server.S30PacketWindowItems;
import net.minecraft.network.play.server.S31PacketWindowProperty;
import net.minecraft.network.play.server.S32PacketConfirmTransaction;
import net.minecraft.network.play.server.S33PacketUpdateSign;
import net.minecraft.network.play.server.S34PacketMaps;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.network.play.server.S36PacketSignEditorOpen;
import net.minecraft.network.play.server.S37PacketStatistics;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.network.play.server.S39PacketPlayerAbilities;
import net.minecraft.network.play.server.S3APacketTabComplete;
import net.minecraft.network.play.server.S3BPacketScoreboardObjective;
import net.minecraft.network.play.server.S3CPacketUpdateScore;
import net.minecraft.network.play.server.S3DPacketDisplayScoreboard;
import net.minecraft.network.play.server.S3EPacketTeams;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.network.play.server.S40PacketDisconnect;
import net.minecraft.network.play.server.S41PacketServerDifficulty;
import net.minecraft.network.play.server.S42PacketCombatEvent;
import net.minecraft.network.play.server.S43PacketCamera;
import net.minecraft.network.play.server.S44PacketWorldBorder;
import net.minecraft.network.play.server.S45PacketTitle;
import net.minecraft.network.play.server.S46PacketSetCompressionLevel;
import net.minecraft.network.play.server.S47PacketPlayerListHeaderFooter;
import net.minecraft.network.play.server.S48PacketResourcePackSend;
import net.minecraft.network.play.server.S49PacketUpdateEntityNBT;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.stats.Achievement;
import net.minecraft.stats.AchievementList;
import net.minecraft.stats.StatBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StringUtils;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.Explosion;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.MapData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class NetHandlerPlayClient implements INetHandlerPlayClient
{
    private static final Logger logger = LogManager.getLogger();
    private final NetworkManager netManager;
    private final GameProfile profile;
    private final GuiScreen guiScreenServer;
    private Minecraft gameController;
    private WorldClient clientWorldController;
    private boolean doneLoadingTerrain;
    private final Map<UUID, NetworkPlayerInfo> playerInfoMap = Maps.newHashMap();
    public int currentServerMaxPlayers = 20;
    private boolean hasStatistics = false;
    private final Random avRandomizer = new Random();

    public NetHandlerPlayClient(Minecraft mcIn, GuiScreen previousGuiScreen, NetworkManager networkManagerIn, GameProfile profileIn)
    {
        this.gameController = mcIn;
        this.guiScreenServer = previousGuiScreen;
        this.netManager = networkManagerIn;
        this.profile = profileIn;
    }

    public void cleanup()
    {
        this.clientWorldController = null;
    }

    @Override
    public void handleJoinGame(S01PacketJoinGame packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.playerController = new PlayerControllerMP(this.gameController, this);
        this.clientWorldController = new WorldClient(
            this,
            new WorldSettings(0L, packetIn.getGameType(), false, packetIn.isHardcoreMode(), packetIn.getWorldType()),
            packetIn.getDimension(),
            packetIn.getDifficulty(),
            this.gameController.mcProfiler
        );
        this.gameController.gameSettings.difficulty = packetIn.getDifficulty();
        this.gameController.loadWorld(this.clientWorldController);
        this.gameController.thePlayer.dimension = packetIn.getDimension();
        this.gameController.displayGuiScreen(new GuiDownloadTerrain(this));
        this.gameController.thePlayer.setEntityId(packetIn.getEntityId());
        this.currentServerMaxPlayers = packetIn.getMaxPlayers();
        this.gameController.thePlayer.setReducedDebug(packetIn.isReducedDebugInfo());
        this.gameController.playerController.setGameType(packetIn.getGameType());
        this.gameController.gameSettings.sendSettingsToServer();
        this.netManager
        .sendPacket(new C17PacketCustomPayload("MC|Brand", new PacketBuffer(Unpooled.buffer()).writeString(ClientBrandRetriever.getClientModName())));
    }

    @Override
    public void handleSpawnObject(S0EPacketSpawnObject packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        double x = packetIn.getX() / 32.0;
        double y = packetIn.getY() / 32.0;
        double z = packetIn.getZ() / 32.0;
        Entity entity = null;

        if (packetIn.getType() == 10)
        {
            entity = EntityMinecart.getMinecart(this.clientWorldController, x, y, z, EntityMinecart.EnumMinecartType.byNetworkID(packetIn.getData()));
        }
        else if (packetIn.getType() == 90)
        {
            Entity anglerEntity = this.clientWorldController.getEntityByID(packetIn.getData());

            if (anglerEntity instanceof EntityPlayer)
            {
                entity = new EntityFishHook(this.clientWorldController, x, y, z, (EntityPlayer)anglerEntity);
            }

            packetIn.setData(0);
        }
        else if (packetIn.getType() == 60)
        {
            entity = new EntityArrow(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 61)
        {
            entity = new EntitySnowball(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 71)
        {
            entity = new EntityItemFrame(
                this.clientWorldController,
                new BlockPos(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)),
                EnumFacing.getHorizontal(packetIn.getData())
            );
            packetIn.setData(0);
        }
        else if (packetIn.getType() == 77)
        {
            entity = new EntityLeashKnot(this.clientWorldController, new BlockPos(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)));
            packetIn.setData(0);
        }
        else if (packetIn.getType() == 65)
        {
            entity = new EntityEnderPearl(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 72)
        {
            entity = new EntityEnderEye(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 76)
        {
            entity = new EntityFireworkRocket(this.clientWorldController, x, y, z, null);
        }
        else if (packetIn.getType() == 63)
        {
            entity = new EntityLargeFireball(
                this.clientWorldController, x, y, z, packetIn.getSpeedX() / 8000.0, packetIn.getSpeedY() / 8000.0, packetIn.getSpeedZ() / 8000.0
            );
            packetIn.setData(0);
        }
        else if (packetIn.getType() == 64)
        {
            entity = new EntitySmallFireball(
                this.clientWorldController, x, y, z, packetIn.getSpeedX() / 8000.0, packetIn.getSpeedY() / 8000.0, packetIn.getSpeedZ() / 8000.0
            );
            packetIn.setData(0);
        }
        else if (packetIn.getType() == 66)
        {
            entity = new EntityWitherSkull(
                this.clientWorldController, x, y, z, packetIn.getSpeedX() / 8000.0, packetIn.getSpeedY() / 8000.0, packetIn.getSpeedZ() / 8000.0
            );
            packetIn.setData(0);
        }
        else if (packetIn.getType() == 62)
        {
            entity = new EntityEgg(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 73)
        {
            entity = new EntityPotion(this.clientWorldController, x, y, z, packetIn.getData());
            packetIn.setData(0);
        }
        else if (packetIn.getType() == 75)
        {
            entity = new EntityExpBottle(this.clientWorldController, x, y, z);
            packetIn.setData(0);
        }
        else if (packetIn.getType() == 1)
        {
            entity = new EntityBoat(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 50)
        {
            entity = new EntityTNTPrimed(this.clientWorldController, x, y, z, null);
        }
        else if (packetIn.getType() == 78)
        {
            entity = new EntityArmorStand(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 51)
        {
            entity = new EntityEnderCrystal(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 2)
        {
            entity = new EntityItem(this.clientWorldController, x, y, z);
        }
        else if (packetIn.getType() == 70)
        {
            entity = new EntityFallingBlock(this.clientWorldController, x, y, z, Block.getStateById(packetIn.getData() & 65535));
            packetIn.setData(0);
        }

        if (entity != null)
        {
            entity.serverPosX = packetIn.getX();
            entity.serverPosY = packetIn.getY();
            entity.serverPosZ = packetIn.getZ();
            entity.rotationPitch = packetIn.getPitch() * 360 / 256.0F;
            entity.rotationYaw = packetIn.getYaw() * 360 / 256.0F;
            Entity[] parts = entity.getParts();

            if (parts != null)
            {
                int entityIdOffset = packetIn.getEntityID() - entity.getEntityId();

                for (int index = 0; index < parts.length; index++)
                {
                    parts[index].setEntityId(parts[index].getEntityId() + entityIdOffset);
                }
            }

            entity.setEntityId(packetIn.getEntityID());
            this.clientWorldController.addEntityToWorld(packetIn.getEntityID(), entity);

            if (packetIn.getData() > 0)
            {
                if (packetIn.getType() == 60)
                {
                    Entity arrowShooter = this.clientWorldController.getEntityByID(packetIn.getData());

                    if (arrowShooter instanceof EntityLivingBase && entity instanceof EntityArrow)
                    {
                        ((EntityArrow)entity).shootingEntity = arrowShooter;
                    }
                }

                entity.setVelocity(packetIn.getSpeedX() / 8000.0, packetIn.getSpeedY() / 8000.0, packetIn.getSpeedZ() / 8000.0);
            }
        }
    }

    @Override
    public void handleSpawnExperienceOrb(S11PacketSpawnExperienceOrb packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = new EntityXPOrb(
            this.clientWorldController,
            packetIn.getX() / 32.0,
            packetIn.getY() / 32.0,
            packetIn.getZ() / 32.0,
            packetIn.getXPValue()
        );
        entity.serverPosX = packetIn.getX();
        entity.serverPosY = packetIn.getY();
        entity.serverPosZ = packetIn.getZ();
        entity.rotationYaw = 0.0F;
        entity.rotationPitch = 0.0F;
        entity.setEntityId(packetIn.getEntityID());
        this.clientWorldController.addEntityToWorld(packetIn.getEntityID(), entity);
    }

    @Override
    public void handleSpawnGlobalEntity(S2CPacketSpawnGlobalEntity packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        double posX = packetIn.getX() / 32.0;
        double posY = packetIn.getY() / 32.0;
        double posZ = packetIn.getZ() / 32.0;
        Entity entity = null;

        if (packetIn.getType() == 1)
        {
            entity = new EntityLightningBolt(this.clientWorldController, posX, posY, posZ);
        }

        if (entity != null)
        {
            entity.serverPosX = packetIn.getX();
            entity.serverPosY = packetIn.getY();
            entity.serverPosZ = packetIn.getZ();
            entity.rotationYaw = 0.0F;
            entity.rotationPitch = 0.0F;
            entity.setEntityId(packetIn.getEntityId());
            this.clientWorldController.addWeatherEffect(entity);
        }
    }

    @Override
    public void handleSpawnPainting(S10PacketSpawnPainting packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPainting entityPainting = new EntityPainting(
            this.clientWorldController, packetIn.getPosition(), packetIn.getFacing(), packetIn.getTitle()
        );
        this.clientWorldController.addEntityToWorld(packetIn.getEntityID(), entityPainting);
    }

    @Override
    public void handleEntityVelocity(S12PacketEntityVelocity packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityID());

        if (entity != null)
        {
            entity.setVelocity(packetIn.getMotionX() / 8000.0, packetIn.getMotionY() / 8000.0, packetIn.getMotionZ() / 8000.0);
        }
    }

    @Override
    public void handleEntityMetadata(S1CPacketEntityMetadata packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityId());

        if (entity != null && packetIn.getDataManagerEntries() != null)
        {
            entity.getDataWatcher().updateWatchedObjectsFromList(packetIn.getDataManagerEntries());
        }
    }

    @Override
    public void handleSpawnPlayer(S0CPacketSpawnPlayer packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        double x = packetIn.getX() / 32.0;
        double y = packetIn.getY() / 32.0;
        double z = packetIn.getZ() / 32.0;
        float yaw = packetIn.getYaw() * 360 / 256.0F;
        float pitch = packetIn.getPitch() * 360 / 256.0F;
        EntityOtherPlayerMP entityOtherPlayerMP = new EntityOtherPlayerMP(
            this.gameController.theWorld, this.getPlayerInfo(packetIn.getPlayer()).getGameProfile()
        );
        entityOtherPlayerMP.prevPosX = entityOtherPlayerMP.lastTickPosX = entityOtherPlayerMP.serverPosX = packetIn.getX();
        entityOtherPlayerMP.prevPosY = entityOtherPlayerMP.lastTickPosY = entityOtherPlayerMP.serverPosY = packetIn.getY();
        entityOtherPlayerMP.prevPosZ = entityOtherPlayerMP.lastTickPosZ = entityOtherPlayerMP.serverPosZ = packetIn.getZ();
        int currentItemID = packetIn.getCurrentItemID();

        if (currentItemID == 0)
        {
            entityOtherPlayerMP.inventory.mainInventory[entityOtherPlayerMP.inventory.currentItem] = null;
        }
        else
        {
            entityOtherPlayerMP.inventory.mainInventory[entityOtherPlayerMP.inventory.currentItem] = new ItemStack(Item.getItemById(currentItemID), 1, 0);
        }

        entityOtherPlayerMP.setPositionAndRotation(x, y, z, yaw, pitch);
        this.clientWorldController.addEntityToWorld(packetIn.getEntityID(), entityOtherPlayerMP);
        List<DataWatcher.WatchableObject> dataManagerEntries = packetIn.getDataManagerEntries();

        if (dataManagerEntries != null)
        {
            entityOtherPlayerMP.getDataWatcher().updateWatchedObjectsFromList(dataManagerEntries);
        }
    }

    @Override
    public void handleEntityTeleport(S18PacketEntityTeleport packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityId());

        if (entity != null)
        {
            entity.serverPosX = packetIn.getX();
            entity.serverPosY = packetIn.getY();
            entity.serverPosZ = packetIn.getZ();
            double x = entity.serverPosX / 32.0;
            double y = entity.serverPosY / 32.0;
            double z = entity.serverPosZ / 32.0;
            float yaw = packetIn.getYaw() * 360 / 256.0F;
            float pitch = packetIn.getPitch() * 360 / 256.0F;

            if (!(Math.abs(entity.posX - x) >= 0.03125)
                    && !(Math.abs(entity.posY - y) >= 0.015625)
                    && !(Math.abs(entity.posZ - z) >= 0.03125))
            {
                entity.setPositionAndRotation2(entity.posX, entity.posY, entity.posZ, yaw, pitch, 3, true);
            }
            else
            {
                entity.setPositionAndRotation2(x, y, z, yaw, pitch, 3, true);
            }

            entity.onGround = packetIn.getOnGround();
        }
    }

    @Override
    public void handleHeldItemChange(S09PacketHeldItemChange packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if (packetIn.getHeldItemHotbarIndex() >= 0 && packetIn.getHeldItemHotbarIndex() < InventoryPlayer.getHotbarSize())
        {
            this.gameController.thePlayer.inventory.currentItem = packetIn.getHeldItemHotbarIndex();
        }
    }

    @Override
    public void handleEntityMovement(S14PacketEntity packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = packetIn.getEntity(this.clientWorldController);

        if (entity != null)
        {
            entity.serverPosX = entity.serverPosX + packetIn.getDeltaX();
            entity.serverPosY = entity.serverPosY + packetIn.getDeltaY();
            entity.serverPosZ = entity.serverPosZ + packetIn.getDeltaZ();
            double x = entity.serverPosX / 32.0;
            double y = entity.serverPosY / 32.0;
            double z = entity.serverPosZ / 32.0;
            float yaw = packetIn.isRotating() ? packetIn.getYaw() * 360 / 256.0F : entity.rotationYaw;
            float pitch = packetIn.isRotating() ? packetIn.getPitch() * 360 / 256.0F : entity.rotationPitch;
            entity.setPositionAndRotation2(x, y, z, yaw, pitch, 3, false);
            entity.onGround = packetIn.getOnGround();
        }
    }

    @Override
    public void handleEntityHeadLook(S19PacketEntityHeadLook packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = packetIn.getEntity(this.clientWorldController);

        if (entity != null)
        {
            float rotation = packetIn.getYaw() * 360 / 256.0F;
            entity.setRotationYawHead(rotation);
        }
    }

    @Override
    public void handleDestroyEntities(S13PacketDestroyEntities packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        for (int index = 0; index < packetIn.getEntityIDs().length; index++)
        {
            this.clientWorldController.removeEntityFromWorld(packetIn.getEntityIDs()[index]);
        }
    }

    @Override
    public void handlePlayerPosLook(S08PacketPlayerPosLook packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPlayer thePlayer = this.gameController.thePlayer;
        double x = packetIn.getX();
        double y = packetIn.getY();
        double z = packetIn.getZ();
        float yaw = packetIn.getYaw();
        float pitch = packetIn.getPitch();

        if (packetIn.getFlags().contains(S08PacketPlayerPosLook.EnumFlags.X))
        {
            x += thePlayer.posX;
        }
        else
        {
            thePlayer.motionX = 0.0;
        }

        if (packetIn.getFlags().contains(S08PacketPlayerPosLook.EnumFlags.Y))
        {
            y += thePlayer.posY;
        }
        else
        {
            thePlayer.motionY = 0.0;
        }

        if (packetIn.getFlags().contains(S08PacketPlayerPosLook.EnumFlags.Z))
        {
            z += thePlayer.posZ;
        }
        else
        {
            thePlayer.motionZ = 0.0;
        }

        if (packetIn.getFlags().contains(S08PacketPlayerPosLook.EnumFlags.X_ROT))
        {
            pitch += thePlayer.rotationPitch;
        }

        if (packetIn.getFlags().contains(S08PacketPlayerPosLook.EnumFlags.Y_ROT))
        {
            yaw += thePlayer.rotationYaw;
        }

        thePlayer.setPositionAndRotation(x, y, z, yaw, pitch);
        this.netManager
        .sendPacket(
            new C03PacketPlayer.C06PacketPlayerPosLook(
                thePlayer.posX,
                thePlayer.getEntityBoundingBox().minY,
                thePlayer.posZ,
                thePlayer.rotationYaw,
                thePlayer.rotationPitch,
                false
            )
        );

        if (!this.doneLoadingTerrain)
        {
            this.gameController.thePlayer.prevPosX = this.gameController.thePlayer.posX;
            this.gameController.thePlayer.prevPosY = this.gameController.thePlayer.posY;
            this.gameController.thePlayer.prevPosZ = this.gameController.thePlayer.posZ;
            this.doneLoadingTerrain = true;
            this.gameController.displayGuiScreen(null);
        }
    }

    @Override
    public void handleMultiBlockChange(S22PacketMultiBlockChange packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        for (S22PacketMultiBlockChange.BlockUpdateData s22packetmultiblockchange$blockupdatedata : packetIn.getChangedBlocks())
        {
            this.clientWorldController
            .invalidateRegionAndSetBlock(s22packetmultiblockchange$blockupdatedata.getPos(), s22packetmultiblockchange$blockupdatedata.getBlockState());
        }
    }

    @Override
    public void handleChunkData(S21PacketChunkData packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if (packetIn.isFullChunk())
        {
            if (packetIn.getExtractedSize() == 0)
            {
                this.clientWorldController.doPreChunk(packetIn.getChunkX(), packetIn.getChunkZ(), false);
                return;
            }

            this.clientWorldController.doPreChunk(packetIn.getChunkX(), packetIn.getChunkZ(), true);
        }

        this.clientWorldController
        .invalidateBlockReceiveRegion(
            packetIn.getChunkX() << 4,
            0,
            packetIn.getChunkZ() << 4,
            (packetIn.getChunkX() << 4) + 15,
            256,
            (packetIn.getChunkZ() << 4) + 15
        );
        Chunk chunk = this.clientWorldController.getChunkFromChunkCoords(packetIn.getChunkX(), packetIn.getChunkZ());
        chunk.fillChunk(packetIn.getExtractedDataBytes(), packetIn.getExtractedSize(), packetIn.isFullChunk());
        this.clientWorldController
        .markBlockRangeForRenderUpdate(
            packetIn.getChunkX() << 4,
            0,
            packetIn.getChunkZ() << 4,
            (packetIn.getChunkX() << 4) + 15,
            256,
            (packetIn.getChunkZ() << 4) + 15
        );

        if (!packetIn.isFullChunk() || !(this.clientWorldController.provider instanceof WorldProviderSurface))
        {
            chunk.resetRelightChecks();
        }
    }

    @Override
    public void handleBlockChange(S23PacketBlockChange packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.clientWorldController.invalidateRegionAndSetBlock(packetIn.getBlockPosition(), packetIn.getBlockState());
    }

    @Override
    public void handleDisconnect(S40PacketDisconnect packetIn)
    {
        this.netManager.closeChannel(packetIn.getReason());
    }

    @Override
    public void onDisconnect(IChatComponent reason)
    {
        this.gameController.loadWorld(null);

        if (this.guiScreenServer != null)
        {
            this.gameController.displayGuiScreen(new GuiDisconnected(this.guiScreenServer, "disconnect.lost", reason));
        }
        else
        {
            this.gameController.displayGuiScreen(new GuiDisconnected(new GuiMultiplayer(new GuiMainMenu()), "disconnect.lost", reason));
        }
    }

    public void addToSendQueue(Packet packetIn)
    {
        this.netManager.sendPacket(packetIn);
    }

    @Override
    public void handleCollectItem(S0DPacketCollectItem packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getCollectedItemEntityID());
        EntityLivingBase entityLivingBase = (EntityLivingBase)this.clientWorldController.getEntityByID(packetIn.getEntityID());

        if (entityLivingBase == null)
        {
            entityLivingBase = this.gameController.thePlayer;
        }

        if (entity != null)
        {
            if (entity instanceof EntityXPOrb)
            {
                this.clientWorldController
                .playSoundAtEntity(entity, "random.orb", 0.2F, ((this.avRandomizer.nextFloat() - this.avRandomizer.nextFloat()) * 0.7F + 1.0F) * 2.0F);
            }
            else
            {
                this.clientWorldController
                .playSoundAtEntity(entity, "random.pop", 0.2F, ((this.avRandomizer.nextFloat() - this.avRandomizer.nextFloat()) * 0.7F + 1.0F) * 2.0F);
            }

            this.gameController.effectRenderer.addEffect(new EntityPickupFX(this.clientWorldController, entity, entityLivingBase, 0.5F));
            this.clientWorldController.removeEntityFromWorld(packetIn.getCollectedItemEntityID());
        }
    }

    @Override
    public void handleChat(S02PacketChat packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if (packetIn.getType() == 2)
        {
            this.gameController.ingameGUI.setRecordPlaying(packetIn.getChatComponent(), false);
        }
        else
        {
            this.gameController.ingameGUI.getChatGUI().printChatMessage(packetIn.getChatComponent());
        }
    }

    @Override
    public void handleAnimation(S0BPacketAnimation packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityID());

        if (entity != null)
        {
            if (packetIn.getAnimationType() == 0)
            {
                EntityLivingBase entityLivingBase = (EntityLivingBase)entity;
                entityLivingBase.swingItem();
            }
            else if (packetIn.getAnimationType() == 1)
            {
                entity.performHurtAnimation();
            }
            else if (packetIn.getAnimationType() == 2)
            {
                EntityPlayer entityPlayer = (EntityPlayer)entity;
                entityPlayer.wakeUpPlayer(false, false, false);
            }
            else if (packetIn.getAnimationType() == 4)
            {
                this.gameController.effectRenderer.emitParticleAtEntity(entity, EnumParticleTypes.CRIT);
            }
            else if (packetIn.getAnimationType() == 5)
            {
                this.gameController.effectRenderer.emitParticleAtEntity(entity, EnumParticleTypes.CRIT_MAGIC);
            }
        }
    }

    @Override
    public void handleUseBed(S0APacketUseBed packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        packetIn.getPlayer(this.clientWorldController).trySleep(packetIn.getBedPosition());
    }

    @Override
    public void handleSpawnMob(S0FPacketSpawnMob packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        double x = packetIn.getX() / 32.0;
        double y = packetIn.getY() / 32.0;
        double z = packetIn.getZ() / 32.0;
        float yaw = packetIn.getYaw() * 360 / 256.0F;
        float pitch = packetIn.getPitch() * 360 / 256.0F;
        EntityLivingBase entityLivingBase = (EntityLivingBase)EntityList.createEntityByID(packetIn.getEntityType(), this.gameController.theWorld);
        entityLivingBase.serverPosX = packetIn.getX();
        entityLivingBase.serverPosY = packetIn.getY();
        entityLivingBase.serverPosZ = packetIn.getZ();
        entityLivingBase.renderYawOffset = entityLivingBase.rotationYawHead = packetIn.getHeadPitch() * 360 / 256.0F;
        Entity[] parts = entityLivingBase.getParts();

        if (parts != null)
        {
            int entityIdOffset = packetIn.getEntityID() - entityLivingBase.getEntityId();

            for (int index = 0; index < parts.length; index++)
            {
                parts[index].setEntityId(parts[index].getEntityId() + entityIdOffset);
            }
        }

        entityLivingBase.setEntityId(packetIn.getEntityID());
        entityLivingBase.setPositionAndRotation(x, y, z, yaw, pitch);
        entityLivingBase.motionX = packetIn.getVelocityX() / 8000.0F;
        entityLivingBase.motionY = packetIn.getVelocityY() / 8000.0F;
        entityLivingBase.motionZ = packetIn.getVelocityZ() / 8000.0F;
        this.clientWorldController.addEntityToWorld(packetIn.getEntityID(), entityLivingBase);
        List<DataWatcher.WatchableObject> dataManagerEntries = packetIn.getDataManagerEntries();

        if (dataManagerEntries != null)
        {
            entityLivingBase.getDataWatcher().updateWatchedObjectsFromList(dataManagerEntries);
        }
    }

    @Override
    public void handleTimeUpdate(S03PacketTimeUpdate packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.theWorld.setTotalWorldTime(packetIn.getTotalWorldTime());
        this.gameController.theWorld.setWorldTime(packetIn.getWorldTime());
    }

    @Override
    public void handleSpawnPosition(S05PacketSpawnPosition packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.thePlayer.setSpawnPoint(packetIn.getSpawnPos(), true);
        this.gameController.theWorld.getWorldInfo().setSpawn(packetIn.getSpawnPos());
    }

    @Override
    public void handleEntityAttach(S1BPacketEntityAttach packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityId());
        Entity vehicleEntity = this.clientWorldController.getEntityByID(packetIn.getVehicleEntityId());

        if (packetIn.getLeash() == 0)
        {
            boolean hasJustMounted = false;

            if (packetIn.getEntityId() == this.gameController.thePlayer.getEntityId())
            {
                entity = this.gameController.thePlayer;

                if (vehicleEntity instanceof EntityBoat)
                {
                    ((EntityBoat)vehicleEntity).setIsBoatEmpty(false);
                }

                hasJustMounted = entity.ridingEntity == null && vehicleEntity != null;
            }
            else if (vehicleEntity instanceof EntityBoat)
            {
                ((EntityBoat)vehicleEntity).setIsBoatEmpty(true);
            }

            if (entity == null)
            {
                return;
            }

            entity.mountEntity(vehicleEntity);

            if (hasJustMounted)
            {
                GameSettings gameSettings = this.gameController.gameSettings;
                this.gameController
                .ingameGUI
                .setRecordPlaying(I18n.format("mount.onboard", GameSettings.getKeyDisplayString(gameSettings.keyBindSneak.getKeyCode())), false);
            }
        }
        else if (packetIn.getLeash() == 1 && entity instanceof EntityLiving)
        {
            if (vehicleEntity != null)
            {
                ((EntityLiving)entity).setLeashedToEntity(vehicleEntity, false);
            }
            else
            {
                ((EntityLiving)entity).clearLeashed(false, false);
            }
        }
    }

    @Override
    public void handleEntityStatus(S19PacketEntityStatus packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = packetIn.getEntity(this.clientWorldController);

        if (entity != null)
        {
            if (packetIn.getOpCode() == 21)
            {
                this.gameController.getSoundHandler().playSound(new GuardianSound((EntityGuardian)entity));
            }
            else
            {
                entity.handleStatusUpdate(packetIn.getOpCode());
            }
        }
    }

    @Override
    public void handleUpdateHealth(S06PacketUpdateHealth packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.thePlayer.setPlayerSPHealth(packetIn.getHealth());
        this.gameController.thePlayer.getFoodStats().setFoodLevel(packetIn.getFoodLevel());
        this.gameController.thePlayer.getFoodStats().setFoodSaturationLevel(packetIn.getSaturationLevel());
    }

    @Override
    public void handleSetExperience(S1FPacketSetExperience packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.thePlayer.setXPStats(packetIn.getExperienceBar(), packetIn.getTotalExperience(), packetIn.getLevel());
    }

    @Override
    public void handleRespawn(S07PacketRespawn packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if (packetIn.getDimensionID() != this.gameController.thePlayer.dimension)
        {
            this.doneLoadingTerrain = false;
            Scoreboard scoreboard = this.clientWorldController.getScoreboard();
            this.clientWorldController = new WorldClient(
                this,
                new WorldSettings(
                    0L, packetIn.getGameType(), false, this.gameController.theWorld.getWorldInfo().isHardcoreModeEnabled(), packetIn.getWorldType()
                ),
                packetIn.getDimensionID(),
                packetIn.getDifficulty(),
                this.gameController.mcProfiler
            );
            this.clientWorldController.setWorldScoreboard(scoreboard);
            this.gameController.loadWorld(this.clientWorldController);
            this.gameController.thePlayer.dimension = packetIn.getDimensionID();
            this.gameController.displayGuiScreen(new GuiDownloadTerrain(this));
        }

        this.gameController.setDimensionAndSpawnPlayer(packetIn.getDimensionID());
        this.gameController.playerController.setGameType(packetIn.getGameType());
    }

    @Override
    public void handleExplosion(S27PacketExplosion packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Explosion explosion = new Explosion(
            this.gameController.theWorld,
            null,
            packetIn.getX(),
            packetIn.getY(),
            packetIn.getZ(),
            packetIn.getStrength(),
            packetIn.getAffectedBlockPositions()
        );
        explosion.doExplosionB(true);
        this.gameController.thePlayer.motionX = this.gameController.thePlayer.motionX + packetIn.getMotionX();
        this.gameController.thePlayer.motionY = this.gameController.thePlayer.motionY + packetIn.getMotionY();
        this.gameController.thePlayer.motionZ = this.gameController.thePlayer.motionZ + packetIn.getMotionZ();
    }

    @Override
    public void handleOpenWindow(S2DPacketOpenWindow packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPlayerSP thePlayer = this.gameController.thePlayer;

        if ("minecraft:container".equals(packetIn.getGuiId()))
        {
            thePlayer.displayGUIChest(new InventoryBasic(packetIn.getWindowTitle(), packetIn.getSlotCount()));
            thePlayer.openContainer.windowId = packetIn.getWindowId();
        }
        else if ("minecraft:villager".equals(packetIn.getGuiId()))
        {
            thePlayer.displayVillagerTradeGui(new NpcMerchant(thePlayer, packetIn.getWindowTitle()));
            thePlayer.openContainer.windowId = packetIn.getWindowId();
        }
        else if ("EntityHorse".equals(packetIn.getGuiId()))
        {
            Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityId());

            if (entity instanceof EntityHorse)
            {
                thePlayer.displayGUIHorse((EntityHorse)entity, new AnimalChest(packetIn.getWindowTitle(), packetIn.getSlotCount()));
                thePlayer.openContainer.windowId = packetIn.getWindowId();
            }
        }
        else if (!packetIn.hasSlots())
        {
            thePlayer.displayGui(new LocalBlockIntercommunication(packetIn.getGuiId(), packetIn.getWindowTitle()));
            thePlayer.openContainer.windowId = packetIn.getWindowId();
        }
        else
        {
            ContainerLocalMenu containerLocalMenu = new ContainerLocalMenu(packetIn.getGuiId(), packetIn.getWindowTitle(), packetIn.getSlotCount());
            thePlayer.displayGUIChest(containerLocalMenu);
            thePlayer.openContainer.windowId = packetIn.getWindowId();
        }
    }

    @Override
    public void handleSetSlot(S2FPacketSetSlot packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPlayer thePlayer = this.gameController.thePlayer;

        if (packetIn.getWindowId() == -1)
        {
            thePlayer.inventory.setItemStack(packetIn.getItemStack());
        }
        else
        {
            boolean isOtherCreativeTab = false;

            if (this.gameController.currentScreen instanceof GuiContainerCreative)
            {
                GuiContainerCreative guiContainerCreative = (GuiContainerCreative)this.gameController.currentScreen;
                isOtherCreativeTab = guiContainerCreative.getSelectedTabIndex() != CreativeTabs.tabInventory.getTabIndex();
            }

            if (packetIn.getWindowId() == 0 && packetIn.getSlot() >= 36 && packetIn.getSlot() < 45)
            {
                ItemStack stack = thePlayer.inventoryContainer.getSlot(packetIn.getSlot()).getStack();

                if (packetIn.getItemStack() != null && (stack == null || stack.stackSize < packetIn.getItemStack().stackSize))
                {
                    packetIn.getItemStack().animationsToGo = 5;
                }

                thePlayer.inventoryContainer.putStackInSlot(packetIn.getSlot(), packetIn.getItemStack());
            }
            else if (packetIn.getWindowId() == thePlayer.openContainer.windowId && (packetIn.getWindowId() != 0 || !isOtherCreativeTab))
            {
                thePlayer.openContainer.putStackInSlot(packetIn.getSlot(), packetIn.getItemStack());
            }
        }
    }

    @Override
    public void handleConfirmTransaction(S32PacketConfirmTransaction packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Container container = null;
        EntityPlayer thePlayer = this.gameController.thePlayer;

        if (packetIn.getWindowId() == 0)
        {
            container = thePlayer.inventoryContainer;
        }
        else if (packetIn.getWindowId() == thePlayer.openContainer.windowId)
        {
            container = thePlayer.openContainer;
        }

        if (container != null && !packetIn.wasAccepted())
        {
            this.addToSendQueue(new C0FPacketConfirmTransaction(packetIn.getWindowId(), packetIn.getActionNumber(), true));
        }
    }

    @Override
    public void handleWindowItems(S30PacketWindowItems packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPlayer thePlayer = this.gameController.thePlayer;

        if (packetIn.getWindowId() == 0)
        {
            thePlayer.inventoryContainer.putStacksInSlots(packetIn.getItemStacks());
        }
        else if (packetIn.getWindowId() == thePlayer.openContainer.windowId)
        {
            thePlayer.openContainer.putStacksInSlots(packetIn.getItemStacks());
        }
    }

    @Override
    public void handleSignEditorOpen(S36PacketSignEditorOpen packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        TileEntity tileEntity = this.clientWorldController.getTileEntity(packetIn.getSignPosition());

        if (!(tileEntity instanceof TileEntitySign))
        {
            tileEntity = new TileEntitySign();
            tileEntity.setWorldObj(this.clientWorldController);
            tileEntity.setPos(packetIn.getSignPosition());
        }

        this.gameController.thePlayer.openEditSign((TileEntitySign)tileEntity);
    }

    @Override
    public void handleUpdateSign(S33PacketUpdateSign packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        boolean isSignFound = false;

        if (this.gameController.theWorld.isBlockLoaded(packetIn.getPos()))
        {
            TileEntity tileEntity = this.gameController.theWorld.getTileEntity(packetIn.getPos());

            if (tileEntity instanceof TileEntitySign)
            {
                TileEntitySign tileEntitySign = (TileEntitySign)tileEntity;

                if (tileEntitySign.getIsEditable())
                {
                    System.arraycopy(packetIn.getLines(), 0, tileEntitySign.signText, 0, 4);
                    tileEntitySign.markDirty();
                }

                isSignFound = true;
            }
        }

        if (!isSignFound && this.gameController.thePlayer != null)
        {
            this.gameController
            .thePlayer
            .addChatMessage(
                new ChatComponentText(
                    "Unable to locate sign at "
                    + packetIn.getPos().getX()
                    + ", "
                    + packetIn.getPos().getY()
                    + ", "
                    + packetIn.getPos().getZ()
                )
            );
        }
    }

    @Override
    public void handleUpdateTileEntity(S35PacketUpdateTileEntity packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if (this.gameController.theWorld.isBlockLoaded(packetIn.getPos()))
        {
            TileEntity tileEntity = this.gameController.theWorld.getTileEntity(packetIn.getPos());
            int tileEntityType = packetIn.getTileEntityType();

            if (tileEntityType == 1 && tileEntity instanceof TileEntityMobSpawner
                    || tileEntityType == 2 && tileEntity instanceof TileEntityCommandBlock
                    || tileEntityType == 3 && tileEntity instanceof TileEntityBeacon
                    || tileEntityType == 4 && tileEntity instanceof TileEntitySkull
                    || tileEntityType == 5 && tileEntity instanceof TileEntityFlowerPot
                    || tileEntityType == 6 && tileEntity instanceof TileEntityBanner)
            {
                tileEntity.readFromNBT(packetIn.getNbtCompound());
            }
        }
    }

    @Override
    public void handleWindowProperty(S31PacketWindowProperty packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPlayer thePlayer = this.gameController.thePlayer;

        if (thePlayer.openContainer != null && thePlayer.openContainer.windowId == packetIn.getWindowId())
        {
            thePlayer.openContainer.updateProgressBar(packetIn.getVarIndex(), packetIn.getVarValue());
        }
    }

    @Override
    public void handleEntityEquipment(S04PacketEntityEquipment packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityID());

        if (entity != null)
        {
            entity.setCurrentItemOrArmor(packetIn.getEquipmentSlot(), packetIn.getItemStack());
        }
    }

    @Override
    public void handleCloseWindow(S2EPacketCloseWindow packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.thePlayer.closeScreenAndDropStack();
    }

    @Override
    public void handleBlockAction(S24PacketBlockAction packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController
        .theWorld
        .addBlockEvent(packetIn.getBlockPosition(), packetIn.getBlockType(), packetIn.getData1(), packetIn.getData2());
    }

    @Override
    public void handleBlockBreakAnim(S25PacketBlockBreakAnim packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.theWorld.sendBlockBreakProgress(packetIn.getBreakerId(), packetIn.getPosition(), packetIn.getProgress());
    }

    @Override
    public void handleMapChunkBulk(S26PacketMapChunkBulk packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        for (int index = 0; index < packetIn.getChunkCount(); index++)
        {
            int chunkX = packetIn.getChunkX(index);
            int chunkZ = packetIn.getChunkZ(index);
            this.clientWorldController.doPreChunk(chunkX, chunkZ, true);
            this.clientWorldController.invalidateBlockReceiveRegion(chunkX << 4, 0, chunkZ << 4, (chunkX << 4) + 15, 256, (chunkZ << 4) + 15);
            Chunk chunk = this.clientWorldController.getChunkFromChunkCoords(chunkX, chunkZ);
            chunk.fillChunk(packetIn.getChunkBytes(index), packetIn.getChunkSize(index), true);
            this.clientWorldController.markBlockRangeForRenderUpdate(chunkX << 4, 0, chunkZ << 4, (chunkX << 4) + 15, 256, (chunkZ << 4) + 15);

            if (!(this.clientWorldController.provider instanceof WorldProviderSurface))
            {
                chunk.resetRelightChecks();
            }
        }
    }

    @Override
    public void handleChangeGameState(S2BPacketChangeGameState packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPlayer thePlayer = this.gameController.thePlayer;
        int gameState = packetIn.getGameState();
        float value = packetIn.getValue();
        int idIn = MathHelper.floor_float(value + 0.5F);

        if (gameState >= 0 && gameState < S2BPacketChangeGameState.MESSAGE_NAMES.length && S2BPacketChangeGameState.MESSAGE_NAMES[gameState] != null)
        {
            thePlayer.addChatComponentMessage(new ChatComponentTranslation(S2BPacketChangeGameState.MESSAGE_NAMES[gameState]));
        }

        if (gameState == 1)
        {
            this.clientWorldController.getWorldInfo().setRaining(true);
            this.clientWorldController.setRainStrength(0.0F);
        }
        else if (gameState == 2)
        {
            this.clientWorldController.getWorldInfo().setRaining(false);
            this.clientWorldController.setRainStrength(1.0F);
        }
        else if (gameState == 3)
        {
            this.gameController.playerController.setGameType(WorldSettings.GameType.getByID(idIn));
        }
        else if (gameState == 4)
        {
            this.gameController.displayGuiScreen(new GuiWinGame());
        }
        else if (gameState == 5)
        {
            GameSettings gameSettings = this.gameController.gameSettings;

            if (value == 0.0F)
            {
                this.gameController.displayGuiScreen(new GuiScreenDemo());
            }
            else if (value == 101.0F)
            {
                this.gameController
                .ingameGUI
                .getChatGUI()
                .printChatMessage(
                    new ChatComponentTranslation(
                        "demo.help.movement",
                        GameSettings.getKeyDisplayString(gameSettings.keyBindForward.getKeyCode()),
                        GameSettings.getKeyDisplayString(gameSettings.keyBindLeft.getKeyCode()),
                        GameSettings.getKeyDisplayString(gameSettings.keyBindBack.getKeyCode()),
                        GameSettings.getKeyDisplayString(gameSettings.keyBindRight.getKeyCode())
                    )
                );
            }
            else if (value == 102.0F)
            {
                this.gameController
                .ingameGUI
                .getChatGUI()
                .printChatMessage(new ChatComponentTranslation("demo.help.jump", GameSettings.getKeyDisplayString(gameSettings.keyBindJump.getKeyCode())));
            }
            else if (value == 103.0F)
            {
                this.gameController
                .ingameGUI
                .getChatGUI()
                .printChatMessage(new ChatComponentTranslation("demo.help.inventory", GameSettings.getKeyDisplayString(gameSettings.keyBindInventory.getKeyCode())));
            }
        }
        else if (gameState == 6)
        {
            this.clientWorldController
            .playSound(
                thePlayer.posX,
                thePlayer.posY + thePlayer.getEyeHeight(),
                thePlayer.posZ,
                "random.successful_hit",
                0.18F,
                0.45F,
                false
            );
        }
        else if (gameState == 7)
        {
            this.clientWorldController.setRainStrength(value);
        }
        else if (gameState == 8)
        {
            this.clientWorldController.setThunderStrength(value);
        }
        else if (gameState == 10)
        {
            this.clientWorldController
            .spawnParticle(EnumParticleTypes.MOB_APPEARANCE, thePlayer.posX, thePlayer.posY, thePlayer.posZ, 0.0, 0.0, 0.0);
            this.clientWorldController
            .playSound(thePlayer.posX, thePlayer.posY, thePlayer.posZ, "mob.guardian.curse", 1.0F, 1.0F, false);
        }
    }

    @Override
    public void handleMaps(S34PacketMaps packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        MapData mapData = ItemMap.loadMapData(packetIn.getMapId(), this.gameController.theWorld);
        packetIn.setMapdataTo(mapData);
        this.gameController.entityRenderer.getMapItemRenderer().updateMapTexture(mapData);
    }

    @Override
    public void handleEffect(S28PacketEffect packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if (packetIn.isSoundServerwide())
        {
            this.gameController.theWorld.playBroadcastSound(packetIn.getSoundType(), packetIn.getSoundPos(), packetIn.getSoundData());
        }
        else
        {
            this.gameController.theWorld.playAuxSFX(packetIn.getSoundType(), packetIn.getSoundPos(), packetIn.getSoundData());
        }
    }

    @Override
    public void handleStatistics(S37PacketStatistics packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        boolean hasUnlockedAchievement = false;

        for (Entry<StatBase, Integer> entry : packetIn.getStatisticMap().entrySet())
        {
            StatBase key = entry.getKey();
            int value = entry.getValue();

            if (key.isAchievement() && value > 0)
            {
                if (this.hasStatistics && this.gameController.thePlayer.getStatFileWriter().readStat(key) == 0)
                {
                    Achievement achievement = (Achievement)key;
                    this.gameController.guiAchievement.displayAchievement(achievement);

                    if (key == AchievementList.openInventory)
                    {
                        this.gameController.gameSettings.showInventoryAchievementHint = false;
                        this.gameController.gameSettings.saveOptions();
                    }
                }

                hasUnlockedAchievement = true;
            }

            this.gameController.thePlayer.getStatFileWriter().unlockAchievement(this.gameController.thePlayer, key, value);
        }

        if (!this.hasStatistics && !hasUnlockedAchievement && this.gameController.gameSettings.showInventoryAchievementHint)
        {
            this.gameController.guiAchievement.displayUnformattedAchievement(AchievementList.openInventory);
        }

        this.hasStatistics = true;

        if (this.gameController.currentScreen instanceof IProgressMeter)
        {
            ((IProgressMeter)this.gameController.currentScreen).doneLoading();
        }
    }

    @Override
    public void handleEntityEffect(S1DPacketEntityEffect packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityId());

        if (entity instanceof EntityLivingBase)
        {
            PotionEffect potionEffect = new PotionEffect(
                packetIn.getEffectId(), packetIn.getDuration(), packetIn.getAmplifier(), false, packetIn.shouldShowParticles()
            );
            potionEffect.setPotionDurationMax(packetIn.isMaxDuration());
            ((EntityLivingBase)entity).addPotionEffect(potionEffect);
        }
    }

    /**
     * The client used combat events only to tag Twitch broadcasts, which are gone, so it ignores them.
     */
    @Override
    public void handleCombatEvent(S42PacketCombatEvent packetIn)
    {
    }

    @Override
    public void handleServerDifficulty(S41PacketServerDifficulty packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController.theWorld.getWorldInfo().setDifficulty(packetIn.getDifficulty());
        this.gameController.theWorld.getWorldInfo().setDifficultyLocked(packetIn.isDifficultyLocked());
    }

    @Override
    public void handleCamera(S43PacketCamera packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = packetIn.getEntity(this.clientWorldController);

        if (entity != null)
        {
            this.gameController.setRenderViewEntity(entity);
        }
    }

    @Override
    public void handleWorldBorder(S44PacketWorldBorder packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        packetIn.applyToBorder(this.clientWorldController.getWorldBorder());
    }

    @Override
    public void handleTitle(S45PacketTitle packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        S45PacketTitle.Type s45packettitle$type = packetIn.getType();
        String title = null;
        String subTitle = null;
        String string = packetIn.getMessage() != null ? packetIn.getMessage().getFormattedText() : "";

        switch (s45packettitle$type)
        {
            case TITLE:
                title = string;
                break;

            case SUBTITLE:
                subTitle = string;
                break;

            case RESET:
                this.gameController.ingameGUI.displayTitle("", "", -1, -1, -1);
                this.gameController.ingameGUI.setDefaultTitlesTimes();
                return;
        }

        this.gameController.ingameGUI.displayTitle(title, subTitle, packetIn.getFadeInTime(), packetIn.getDisplayTime(), packetIn.getFadeOutTime());
    }

    @Override
    public void handleSetCompressionLevel(S46PacketSetCompressionLevel packetIn)
    {
        if (!this.netManager.isLocalChannel())
        {
            this.netManager.setCompressionTreshold(packetIn.getThreshold());
        }
    }

    @Override
    public void handlePlayerListHeaderFooter(S47PacketPlayerListHeaderFooter packetIn)
    {
        this.gameController
        .ingameGUI
        .getTabList()
        .setHeader(packetIn.getHeader().getFormattedText().length() == 0 ? null : packetIn.getHeader());
        this.gameController
        .ingameGUI
        .getTabList()
        .setFooter(packetIn.getFooter().getFormattedText().length() == 0 ? null : packetIn.getFooter());
    }

    @Override
    public void handleRemoveEntityEffect(S1EPacketRemoveEntityEffect packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityId());

        if (entity instanceof EntityLivingBase)
        {
            ((EntityLivingBase)entity).removePotionEffectClient(packetIn.getEffectId());
        }
    }

    @Override
    public void handlePlayerListItem(S38PacketPlayerListItem packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        for (S38PacketPlayerListItem.AddPlayerData s38packetplayerlistitem$addplayerdata : packetIn.getEntries())
        {
            if (packetIn.getAction() == S38PacketPlayerListItem.Action.REMOVE_PLAYER)
            {
                this.playerInfoMap.remove(s38packetplayerlistitem$addplayerdata.getProfile().id());
            }
            else
            {
                NetworkPlayerInfo networkPlayerInfo = this.playerInfoMap.get(s38packetplayerlistitem$addplayerdata.getProfile().id());

                if (packetIn.getAction() == S38PacketPlayerListItem.Action.ADD_PLAYER)
                {
                    networkPlayerInfo = new NetworkPlayerInfo(s38packetplayerlistitem$addplayerdata);
                    this.playerInfoMap.put(networkPlayerInfo.getGameProfile().id(), networkPlayerInfo);
                }

                if (networkPlayerInfo != null)
                {
                    switch (packetIn.getAction())
                    {
                        case ADD_PLAYER:
                            networkPlayerInfo.setGameType(s38packetplayerlistitem$addplayerdata.getGameMode());
                            networkPlayerInfo.setResponseTime(s38packetplayerlistitem$addplayerdata.getPing());
                            break;

                        case UPDATE_GAME_MODE:
                            networkPlayerInfo.setGameType(s38packetplayerlistitem$addplayerdata.getGameMode());
                            break;

                        case UPDATE_LATENCY:
                            networkPlayerInfo.setResponseTime(s38packetplayerlistitem$addplayerdata.getPing());
                            break;

                        case UPDATE_DISPLAY_NAME:
                            networkPlayerInfo.setDisplayName(s38packetplayerlistitem$addplayerdata.getDisplayName());
                    }
                }
            }
        }
    }

    @Override
    public void handleKeepAlive(S00PacketKeepAlive packetIn)
    {
        this.addToSendQueue(new C00PacketKeepAlive(packetIn.getId()));
    }

    @Override
    public void handlePlayerAbilities(S39PacketPlayerAbilities packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        EntityPlayer thePlayer = this.gameController.thePlayer;
        thePlayer.capabilities.isFlying = packetIn.isFlying();
        thePlayer.capabilities.isCreativeMode = packetIn.isCreativeMode();
        thePlayer.capabilities.disableDamage = packetIn.isInvulnerable();
        thePlayer.capabilities.allowFlying = packetIn.isAllowFlying();
        thePlayer.capabilities.setFlySpeed(packetIn.getFlySpeed());
        thePlayer.capabilities.setPlayerWalkSpeed(packetIn.getWalkSpeed());
    }

    @Override
    public void handleTabComplete(S3APacketTabComplete packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        String[] matches = packetIn.getMatches();

        if (this.gameController.currentScreen instanceof GuiChat)
        {
            GuiChat guiChat = (GuiChat)this.gameController.currentScreen;
            guiChat.onAutocompleteResponse(matches);
        }
    }

    @Override
    public void handleSoundEffect(S29PacketSoundEffect packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        this.gameController
        .theWorld
        .playSound(
            packetIn.getX(),
            packetIn.getY(),
            packetIn.getZ(),
            packetIn.getSoundName(),
            packetIn.getVolume(),
            packetIn.getPitch(),
            false
        );
    }

    @Override
    public void handleResourcePack(S48PacketResourcePackSend packetIn)
    {
        final String url = packetIn.getURL();
        final String hash = packetIn.getHash();

        if (url.startsWith("level://"))
        {
            String string = url.substring("level://".length());
            File savesDir = new File(this.gameController.mcDataDir, "saves");
            File levelPackFile = new File(savesDir, string);

            if (levelPackFile.isFile())
            {
                this.netManager.sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.ACCEPTED));
                Futures.addCallback(
                    this.gameController.getResourcePackRepository().setResourcePackInstance(levelPackFile),
                    new FutureCallback<Object>()
                    {
                        @Override
                        public void onSuccess(Object p_onSuccess_1_)
                        {
                            NetHandlerPlayClient.this.netManager
                            .sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.SUCCESSFULLY_LOADED));
                        }
                        @Override
                        public void onFailure(Throwable p_onFailure_1_)
                        {
                            NetHandlerPlayClient.this.netManager
                            .sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.FAILED_DOWNLOAD));
                        }
                    }, MoreExecutors.directExecutor()
                );
            }
            else
            {
                this.netManager.sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.FAILED_DOWNLOAD));
            }
        }
        else
        {
            if (this.gameController.getCurrentServerData() != null && this.gameController.getCurrentServerData().getResourceMode() == ServerData.ServerResourceMode.ENABLED)
            {
                this.netManager.sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.ACCEPTED));
                Futures.addCallback(
                    this.gameController.getResourcePackRepository().downloadResourcePack(url, hash),
                    new FutureCallback<Object>()
                    {
                        @Override
                        public void onSuccess(Object p_onSuccess_1_)
                        {
                            NetHandlerPlayClient.this.netManager
                            .sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.SUCCESSFULLY_LOADED));
                        }
                        @Override
                        public void onFailure(Throwable p_onFailure_1_)
                        {
                            NetHandlerPlayClient.this.netManager
                            .sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.FAILED_DOWNLOAD));
                        }
                    }, MoreExecutors.directExecutor()
                );
            }
            else if (this.gameController.getCurrentServerData() != null && this.gameController.getCurrentServerData().getResourceMode() != ServerData.ServerResourceMode.PROMPT)
            {
                this.netManager.sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.DECLINED));
            }
            else
            {
                this.gameController
                .addScheduledTask(
                    new Runnable()
                    {
                        @Override
                        public void run()
                        {
                            NetHandlerPlayClient.this.gameController
                            .displayGuiScreen(
                                new GuiYesNo(
                                    new GuiYesNoCallback()
                                    {
                                        @Override
                                        public void confirmClicked(boolean result, int id)
                                        {
                                            NetHandlerPlayClient.this.gameController = Minecraft.getMinecraft();

                                            if (result)
                                            {
                                                if (NetHandlerPlayClient.this.gameController.getCurrentServerData() != null)
                                                {
                                                    NetHandlerPlayClient.this.gameController.getCurrentServerData().setResourceMode(ServerData.ServerResourceMode.ENABLED);
                                                }

                                                NetHandlerPlayClient.this.netManager
                                                .sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.ACCEPTED));
                                                Futures.addCallback(
                                                    NetHandlerPlayClient.this.gameController.getResourcePackRepository().downloadResourcePack(url, hash),
                                                    new FutureCallback<Object>()
                                                    {
                                                        @Override
                                                        public void onSuccess(Object p_onSuccess_1_)
                                                        {
                                                            NetHandlerPlayClient.this.netManager
                                                            .sendPacket(
                                                                new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.SUCCESSFULLY_LOADED)
                                                            );
                                                        }
                                                        @Override
                                                        public void onFailure(Throwable p_onFailure_1_)
                                                        {
                                                            NetHandlerPlayClient.this.netManager
                                                            .sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.FAILED_DOWNLOAD));
                                                        }
                                                    }, MoreExecutors.directExecutor()
                                                );
                                            }
                                            else
                                            {
                                                if (NetHandlerPlayClient.this.gameController.getCurrentServerData() != null)
                                                {
                                                    NetHandlerPlayClient.this.gameController.getCurrentServerData().setResourceMode(ServerData.ServerResourceMode.DISABLED);
                                                }

                                                NetHandlerPlayClient.this.netManager
                                                .sendPacket(new C19PacketResourcePackStatus(hash, C19PacketResourcePackStatus.Action.DECLINED));
                                            }

                                            ServerList.saveSingleServer(NetHandlerPlayClient.this.gameController.getCurrentServerData());
                                            NetHandlerPlayClient.this.gameController.displayGuiScreen(null);
                                        }
                                    },
                                    I18n.format("multiplayer.texturePrompt.line1"),
                                    I18n.format("multiplayer.texturePrompt.line2"),
                                    0
                                )
                            );
                        }
                    }
                );
            }
        }
    }

    @Override
    public void handleEntityNBT(S49PacketUpdateEntityNBT packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = packetIn.getEntity(this.clientWorldController);

        if (entity != null)
        {
            entity.clientUpdateEntityNBT(packetIn.getTagCompound());
        }
    }

    @Override
    public void handleCustomPayload(S3FPacketCustomPayload packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if ("MC|TrList".equals(packetIn.getChannelName()))
        {
            PacketBuffer bufferData = packetIn.getBufferData();

            try
            {
                int windowId = bufferData.readInt();
                GuiScreen currentScreen = this.gameController.currentScreen;

                if (currentScreen != null && currentScreen instanceof GuiMerchant && windowId == this.gameController.thePlayer.openContainer.windowId)
                {
                    IMerchant merchant = ((GuiMerchant)currentScreen).getMerchant();
                    MerchantRecipeList merchantRecipeList = MerchantRecipeList.readFromBuf(bufferData);
                    merchant.setRecipes(merchantRecipeList);
                }
            }
            catch (IOException ioException)
            {
                logger.error("Couldn't load trade info", ioException);
            }
            finally
            {
                bufferData.release();
            }
        }
        else if ("MC|Brand".equals(packetIn.getChannelName()))
        {
            this.gameController.thePlayer.setClientBrand(packetIn.getBufferData().readStringFromBuffer(32767));
        }
        else if ("MC|BOpen".equals(packetIn.getChannelName()))
        {
            ItemStack currentEquippedItem = this.gameController.thePlayer.getCurrentEquippedItem();

            if (currentEquippedItem != null && currentEquippedItem.getItem() == Items.written_book)
            {
                this.gameController.displayGuiScreen(new GuiScreenBook(this.gameController.thePlayer, currentEquippedItem, false));
            }
        }
    }

    @Override
    public void handleScoreboardObjective(S3BPacketScoreboardObjective packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Scoreboard scoreboard = this.clientWorldController.getScoreboard();

        if (packetIn.getAction() == 0)
        {
            ScoreObjective scoreObjective = scoreboard.addScoreObjective(packetIn.getObjectiveName(), IScoreObjectiveCriteria.DUMMY);
            scoreObjective.setDisplayName(packetIn.getObjectiveValue());
            scoreObjective.setRenderType(packetIn.getRenderType());
        }
        else
        {
            ScoreObjective objective = scoreboard.getObjective(packetIn.getObjectiveName());

            if (packetIn.getAction() == 1)
            {
                scoreboard.removeObjective(objective);
            }
            else if (packetIn.getAction() == 2)
            {
                objective.setDisplayName(packetIn.getObjectiveValue());
                objective.setRenderType(packetIn.getRenderType());
            }
        }
    }

    @Override
    public void handleUpdateScore(S3CPacketUpdateScore packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Scoreboard scoreboard = this.clientWorldController.getScoreboard();
        ScoreObjective objective = scoreboard.getObjective(packetIn.getObjectiveName());

        if (packetIn.getScoreAction() == S3CPacketUpdateScore.Action.CHANGE)
        {
            Score value = scoreboard.getValueFromObjective(packetIn.getPlayerName(), objective);
            value.setScorePoints(packetIn.getScoreValue());
        }
        else if (packetIn.getScoreAction() == S3CPacketUpdateScore.Action.REMOVE)
        {
            if (StringUtils.isNullOrEmpty(packetIn.getObjectiveName()))
            {
                scoreboard.removeObjectiveFromEntity(packetIn.getPlayerName(), null);
            }
            else if (objective != null)
            {
                scoreboard.removeObjectiveFromEntity(packetIn.getPlayerName(), objective);
            }
        }
    }

    @Override
    public void handleDisplayScoreboard(S3DPacketDisplayScoreboard packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Scoreboard scoreboard = this.clientWorldController.getScoreboard();

        if (packetIn.getScoreName().length() == 0)
        {
            scoreboard.setObjectiveInDisplaySlot(packetIn.getDisplaySlot(), null);
        }
        else
        {
            ScoreObjective objective = scoreboard.getObjective(packetIn.getScoreName());
            scoreboard.setObjectiveInDisplaySlot(packetIn.getDisplaySlot(), objective);
        }
    }

    @Override
    public void handleTeams(S3EPacketTeams packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Scoreboard scoreboard = this.clientWorldController.getScoreboard();
        ScorePlayerTeam scorePlayerTeam;

        if (packetIn.getAction() == 0)
        {
            scorePlayerTeam = scoreboard.createTeam(packetIn.getName());
        }
        else
        {
            scorePlayerTeam = scoreboard.getTeam(packetIn.getName());
        }

        if (packetIn.getAction() == 0 || packetIn.getAction() == 2)
        {
            scorePlayerTeam.setTeamName(packetIn.getDisplayName());
            scorePlayerTeam.setNamePrefix(packetIn.getPrefix());
            scorePlayerTeam.setNameSuffix(packetIn.getSuffix());
            scorePlayerTeam.setChatFormat(EnumChatFormatting.fromColorIndex(packetIn.getColor()));
            scorePlayerTeam.setFriendlyFlags(packetIn.getFriendlyFlags());
            Team.EnumVisible team$enumvisible = Team.EnumVisible.getByName(packetIn.getNameTagVisibility());

            if (team$enumvisible != null)
            {
                scorePlayerTeam.setNameTagVisibility(team$enumvisible);
            }
        }

        if (packetIn.getAction() == 0 || packetIn.getAction() == 3)
        {
            for (String player : packetIn.getPlayers())
            {
                scoreboard.addPlayerToTeam(player, packetIn.getName());
            }
        }

        if (packetIn.getAction() == 4)
        {
            for (String username : packetIn.getPlayers())
            {
                scoreboard.removePlayerFromTeam(username, scorePlayerTeam);
            }
        }

        if (packetIn.getAction() == 1)
        {
            scoreboard.removeTeam(scorePlayerTeam);
        }
    }

    @Override
    public void handleParticles(S2APacketParticles packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);

        if (packetIn.getParticleCount() == 0)
        {
            double xOffset = packetIn.getParticleSpeed() * packetIn.getXOffset();
            double yOffset = packetIn.getParticleSpeed() * packetIn.getYOffset();
            double zOffset = packetIn.getParticleSpeed() * packetIn.getZOffset();

            try
            {
                this.clientWorldController
                .spawnParticle(
                    packetIn.getParticleType(),
                    packetIn.isLongDistance(),
                    packetIn.getXCoordinate(),
                    packetIn.getYCoordinate(),
                    packetIn.getZCoordinate(),
                    xOffset,
                    yOffset,
                    zOffset,
                    packetIn.getParticleArgs()
                );
            }
            catch (Throwable singleSpawnError)
            {
                logger.warn("Could not spawn particle effect " + packetIn.getParticleType());
            }
        }
        else
        {
            for (int index = 0; index < packetIn.getParticleCount(); index++)
            {
                double spreadX = this.avRandomizer.nextGaussian() * packetIn.getXOffset();
                double spreadY = this.avRandomizer.nextGaussian() * packetIn.getYOffset();
                double spreadZ = this.avRandomizer.nextGaussian() * packetIn.getZOffset();
                double speedX = this.avRandomizer.nextGaussian() * packetIn.getParticleSpeed();
                double speedY = this.avRandomizer.nextGaussian() * packetIn.getParticleSpeed();
                double speedZ = this.avRandomizer.nextGaussian() * packetIn.getParticleSpeed();

                try
                {
                    this.clientWorldController
                    .spawnParticle(
                        packetIn.getParticleType(),
                        packetIn.isLongDistance(),
                        packetIn.getXCoordinate() + spreadX,
                        packetIn.getYCoordinate() + spreadY,
                        packetIn.getZCoordinate() + spreadZ,
                        speedX,
                        speedY,
                        speedZ,
                        packetIn.getParticleArgs()
                    );
                }
                catch (Throwable throwable)
                {
                    logger.warn("Could not spawn particle effect " + packetIn.getParticleType());
                    return;
                }
            }
        }
    }

    @Override
    public void handleEntityProperties(S20PacketEntityProperties packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.gameController);
        Entity entity = this.clientWorldController.getEntityByID(packetIn.getEntityId());

        if (entity != null)
        {
            if (!(entity instanceof EntityLivingBase))
            {
                throw new IllegalStateException("Server tried to update attributes of a non-living entity (actually: " + entity + ")");
            }

            BaseAttributeMap attributeMap = ((EntityLivingBase)entity).getAttributeMap();

            for (S20PacketEntityProperties.Snapshot s20packetentityproperties$snapshot : packetIn.getSnapshots())
            {
                IAttributeInstance attributeInstance = attributeMap.getAttributeInstanceByName(s20packetentityproperties$snapshot.getName());

                if (attributeInstance == null)
                {
                    attributeInstance = attributeMap.registerAttribute(
                                             new RangedAttribute(null, s20packetentityproperties$snapshot.getName(), 0.0, Double.MIN_NORMAL, Double.MAX_VALUE)
                                         );
                }

                attributeInstance.setBaseValue(s20packetentityproperties$snapshot.getBaseValue());
                attributeInstance.removeAllModifiers();

                for (AttributeModifier attributeModifier : s20packetentityproperties$snapshot.getModifiers())
                {
                    attributeInstance.applyModifier(attributeModifier);
                }
            }
        }
    }

    public NetworkManager getNetworkManager()
    {
        return this.netManager;
    }

    public Collection<NetworkPlayerInfo> getPlayerInfoMap()
    {
        return this.playerInfoMap.values();
    }

    public NetworkPlayerInfo getPlayerInfo(UUID uniqueId)
    {
        return this.playerInfoMap.get(uniqueId);
    }

    public NetworkPlayerInfo getPlayerInfo(String name)
    {
        for (NetworkPlayerInfo networkPlayerInfo : this.playerInfoMap.values())
        {
            if (networkPlayerInfo.getGameProfile().name().equals(name))
            {
                return networkPlayerInfo;
            }
        }

        return null;
    }

    public GameProfile getGameProfile()
    {
        return this.profile;
    }
}
