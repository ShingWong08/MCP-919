package net.minecraft.network;

import com.google.common.collect.Lists;
import com.google.common.primitives.Doubles;
import com.google.common.primitives.Floats;
import com.google.common.util.concurrent.Futures;
import io.netty.buffer.Unpooled;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import net.minecraft.block.material.Material;
import net.minecraft.command.server.CommandBlockLogic;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityMinecartCommandBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerBeacon;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemEditableBook;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemWritableBook;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.play.INetHandlerPlayServer;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.network.play.client.C01PacketChatMessage;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C0CPacketInput;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.client.C0FPacketConfirmTransaction;
import net.minecraft.network.play.client.C10PacketCreativeInventoryAction;
import net.minecraft.network.play.client.C11PacketEnchantItem;
import net.minecraft.network.play.client.C12PacketUpdateSign;
import net.minecraft.network.play.client.C13PacketPlayerAbilities;
import net.minecraft.network.play.client.C14PacketTabComplete;
import net.minecraft.network.play.client.C15PacketClientSettings;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.client.C18PacketSpectate;
import net.minecraft.network.play.client.C19PacketResourcePackStatus;
import net.minecraft.network.play.server.S00PacketKeepAlive;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.network.play.server.S32PacketConfirmTransaction;
import net.minecraft.network.play.server.S3APacketTabComplete;
import net.minecraft.network.play.server.S40PacketDisconnect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.UserListBansEntry;
import net.minecraft.stats.AchievementList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ITickable;
import net.minecraft.util.IntHashMap;
import net.minecraft.util.ReportedException;
import net.minecraft.world.WorldServer;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class NetHandlerPlayServer implements INetHandlerPlayServer, ITickable
{
    private static final Logger logger = LogManager.getLogger();
    public final NetworkManager netManager;
    private final MinecraftServer serverController;
    public EntityPlayerMP playerEntity;
    private int networkTickCount;

    /**
     * The network tick at which the player's movement was last accepted, used to resend the position after 20 ticks
     * without it.
     */
    private int lastPositionUpdateTick;
    private int floatingTickCount;

    /**
     * Whether a player movement packet has been processed during the current tick.
     */
    private boolean hasReceivedMovePacket;
    private int keepAliveId;
    private long lastPingTime;
    private long lastSentPingPacket;
    private int chatSpamThresholdCount;
    private int itemDropThreshold;
    private IntHashMap<Short> pendingTransactions = new IntHashMap<>();
    private double lastPosX;
    private double lastPosY;
    private double lastPosZ;
    private boolean hasMoved = true;

    public NetHandlerPlayServer(MinecraftServer server, NetworkManager networkManagerIn, EntityPlayerMP playerIn)
    {
        this.serverController = server;
        this.netManager = networkManagerIn;
        networkManagerIn.setNetHandler(this);
        this.playerEntity = playerIn;
        playerIn.playerNetServerHandler = this;
    }

    @Override
    public void update()
    {
        this.hasReceivedMovePacket = false;
        this.networkTickCount++;
        this.serverController.theProfiler.startSection("keepAlive");

        if (this.networkTickCount - this.lastSentPingPacket > 40L)
        {
            this.lastSentPingPacket = this.networkTickCount;
            this.lastPingTime = this.currentTimeMillis();
            this.keepAliveId = (int)this.lastPingTime;
            this.sendPacket(new S00PacketKeepAlive(this.keepAliveId));
        }

        this.serverController.theProfiler.endSection();

        if (this.chatSpamThresholdCount > 0)
        {
            this.chatSpamThresholdCount--;
        }

        if (this.itemDropThreshold > 0)
        {
            this.itemDropThreshold--;
        }

        if (this.playerEntity.getLastActiveTime() > 0L
                && this.serverController.getMaxPlayerIdleMinutes() > 0
                && MinecraftServer.getCurrentTimeMillis() - this.playerEntity.getLastActiveTime() > this.serverController.getMaxPlayerIdleMinutes() * 1000 * 60)
        {
            this.kickPlayerFromServer("You have been idle for too long!");
        }
    }

    public NetworkManager getNetworkManager()
    {
        return this.netManager;
    }

    public void kickPlayerFromServer(String reason)
    {
        final ChatComponentText chatComponentText = new ChatComponentText(reason);
        this.netManager.sendPacket(new S40PacketDisconnect(chatComponentText), new GenericFutureListener<Future<? super Void>>()
        {
            @Override
            public void operationComplete(Future<? super Void> p_operationComplete_1_) throws Exception
            {
                NetHandlerPlayServer.this.netManager.closeChannel(chatComponentText);
            }
        });
        this.netManager.disableAutoRead();
        Futures.getUnchecked(this.serverController.addScheduledTask(new Runnable()
        {
            @Override
            public void run()
            {
                NetHandlerPlayServer.this.netManager.checkDisconnected();
            }
        }));
    }

    @Override
    public void processInput(C0CPacketInput packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.setEntityActionState(packetIn.getStrafeSpeed(), packetIn.getForwardSpeed(), packetIn.isJumping(), packetIn.isSneaking());
    }

    private boolean isMovePlayerPacketInvalid(C03PacketPlayer c03PacketPlayer)
    {
        return !Doubles.isFinite(c03PacketPlayer.getPositionX())
               || !Doubles.isFinite(c03PacketPlayer.getPositionY())
               || !Doubles.isFinite(c03PacketPlayer.getPositionZ())
               || !Floats.isFinite(c03PacketPlayer.getPitch())
               || !Floats.isFinite(c03PacketPlayer.getYaw());
    }

    @Override
    public void processPlayer(C03PacketPlayer packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());

        if (this.isMovePlayerPacketInvalid(packetIn))
        {
            this.kickPlayerFromServer("Invalid move packet received");
        }
        else
        {
            WorldServer worldServer = this.serverController.worldServerForDimension(this.playerEntity.dimension);
            this.hasReceivedMovePacket = true;

            if (!this.playerEntity.playerConqueredTheEnd)
            {
                double posX = this.playerEntity.posX;
                double posY = this.playerEntity.posY;
                double posZ = this.playerEntity.posZ;
                double packetMoveDistanceSq = 0.0;
                double packetDeltaX = packetIn.getPositionX() - this.lastPosX;
                double packetDeltaY = packetIn.getPositionY() - this.lastPosY;
                double packetDeltaZ = packetIn.getPositionZ() - this.lastPosZ;

                if (packetIn.isMoving())
                {
                    packetMoveDistanceSq = packetDeltaX * packetDeltaX + packetDeltaY * packetDeltaY + packetDeltaZ * packetDeltaZ;

                    if (!this.hasMoved && packetMoveDistanceSq < 0.25)
                    {
                        this.hasMoved = true;
                    }
                }

                if (this.hasMoved)
                {
                    this.lastPositionUpdateTick = this.networkTickCount;

                    if (this.playerEntity.ridingEntity != null)
                    {
                        float rotationYaw = this.playerEntity.rotationYaw;
                        float rotationPitch = this.playerEntity.rotationPitch;
                        this.playerEntity.ridingEntity.updateRiderPosition();
                        double mountedPosX = this.playerEntity.posX;
                        double mountedPosY = this.playerEntity.posY;
                        double mountedPosZ = this.playerEntity.posZ;

                        if (packetIn.getRotating())
                        {
                            rotationYaw = packetIn.getYaw();
                            rotationPitch = packetIn.getPitch();
                        }

                        this.playerEntity.onGround = packetIn.isOnGround();
                        this.playerEntity.onUpdateEntity();
                        this.playerEntity.setPositionAndRotation(mountedPosX, mountedPosY, mountedPosZ, rotationYaw, rotationPitch);

                        if (this.playerEntity.ridingEntity != null)
                        {
                            this.playerEntity.ridingEntity.updateRiderPosition();
                        }

                        this.serverController.getConfigurationManager().serverUpdateMountedMovingPlayer(this.playerEntity);

                        if (this.playerEntity.ridingEntity != null)
                        {
                            if (packetMoveDistanceSq > 4.0)
                            {
                                Entity ridingEntity = this.playerEntity.ridingEntity;
                                this.playerEntity.playerNetServerHandler.sendPacket(new S18PacketEntityTeleport(ridingEntity));
                                this.setPlayerLocation(
                                    this.playerEntity.posX,
                                    this.playerEntity.posY,
                                    this.playerEntity.posZ,
                                    this.playerEntity.rotationYaw,
                                    this.playerEntity.rotationPitch
                                );
                            }

                            this.playerEntity.ridingEntity.isAirBorne = true;
                        }

                        if (this.hasMoved)
                        {
                            this.lastPosX = this.playerEntity.posX;
                            this.lastPosY = this.playerEntity.posY;
                            this.lastPosZ = this.playerEntity.posZ;
                        }

                        worldServer.updateEntity(this.playerEntity);
                        return;
                    }

                    if (this.playerEntity.isPlayerSleeping())
                    {
                        this.playerEntity.onUpdateEntity();
                        this.playerEntity
                        .setPositionAndRotation(
                            this.lastPosX, this.lastPosY, this.lastPosZ, this.playerEntity.rotationYaw, this.playerEntity.rotationPitch
                        );
                        worldServer.updateEntity(this.playerEntity);
                        return;
                    }

                    double fallStartY = this.playerEntity.posY;
                    this.lastPosX = this.playerEntity.posX;
                    this.lastPosY = this.playerEntity.posY;
                    this.lastPosZ = this.playerEntity.posZ;
                    double targetX = this.playerEntity.posX;
                    double targetY = this.playerEntity.posY;
                    double targetZ = this.playerEntity.posZ;
                    float targetYaw = this.playerEntity.rotationYaw;
                    float targetPitch = this.playerEntity.rotationPitch;

                    if (packetIn.isMoving() && packetIn.getPositionY() == -999.0)
                    {
                        packetIn.setMoving(false);
                    }

                    if (packetIn.isMoving())
                    {
                        targetX = packetIn.getPositionX();
                        targetY = packetIn.getPositionY();
                        targetZ = packetIn.getPositionZ();

                        if (Math.abs(packetIn.getPositionX()) > 3.0E7 || Math.abs(packetIn.getPositionZ()) > 3.0E7)
                        {
                            this.kickPlayerFromServer("Illegal position");
                            return;
                        }
                    }

                    if (packetIn.getRotating())
                    {
                        targetYaw = packetIn.getYaw();
                        targetPitch = packetIn.getPitch();
                    }

                    this.playerEntity.onUpdateEntity();
                    this.playerEntity.setPositionAndRotation(this.lastPosX, this.lastPosY, this.lastPosZ, targetYaw, targetPitch);

                    if (!this.hasMoved)
                    {
                        return;
                    }

                    double x = targetX - this.playerEntity.posX;
                    double y = targetY - this.playerEntity.posY;
                    double z = targetZ - this.playerEntity.posZ;
                    double motionLengthSq = this.playerEntity.motionX * this.playerEntity.motionX
                                 + this.playerEntity.motionY * this.playerEntity.motionY
                                 + this.playerEntity.motionZ * this.playerEntity.motionZ;
                    double distanceToTargetSq = x * x + y * y + z * z;

                    if (distanceToTargetSq - motionLengthSq > 100.0
                            && (!this.serverController.isSinglePlayer() || !this.serverController.getServerOwner().equals(this.playerEntity.getName())))
                    {
                        logger.warn(
                            this.playerEntity.getName() + " moved too quickly! " + x + "," + y + "," + z + " (" + x + ", " + y + ", " + z + ")"
                        );
                        this.setPlayerLocation(
                            this.lastPosX, this.lastPosY, this.lastPosZ, this.playerEntity.rotationYaw, this.playerEntity.rotationPitch
                        );
                        return;
                    }

                    float boundingBoxMargin = 0.0625F;
                    boolean isEmpty = worldServer.getCollidingBoundingBoxes(this.playerEntity, this.playerEntity.getEntityBoundingBox().contract(boundingBoxMargin, boundingBoxMargin, boundingBoxMargin)).isEmpty();

                    if (this.playerEntity.onGround && !packetIn.isOnGround() && y > 0.0)
                    {
                        this.playerEntity.jump();
                    }

                    this.playerEntity.moveEntity(x, y, z);
                    this.playerEntity.onGround = packetIn.isOnGround();
                    double requestedDeltaY = y;
                    x = targetX - this.playerEntity.posX;
                    y = targetY - this.playerEntity.posY;

                    if (y > -0.5 || y < 0.5)
                    {
                        y = 0.0;
                    }

                    z = targetZ - this.playerEntity.posZ;
                    distanceToTargetSq = x * x + y * y + z * z;
                    boolean movedWrongly = false;

                    if (distanceToTargetSq > 0.0625 && !this.playerEntity.isPlayerSleeping() && !this.playerEntity.theItemInWorldManager.isCreative())
                    {
                        movedWrongly = true;
                        logger.warn(this.playerEntity.getName() + " moved wrongly!");
                    }

                    this.playerEntity.setPositionAndRotation(targetX, targetY, targetZ, targetYaw, targetPitch);
                    this.playerEntity
                    .addMovementStat(this.playerEntity.posX - posX, this.playerEntity.posY - posY, this.playerEntity.posZ - posZ);

                    if (!this.playerEntity.noClip)
                    {
                        boolean noCollisionAfterMove = worldServer.getCollidingBoundingBoxes(this.playerEntity, this.playerEntity.getEntityBoundingBox().contract(boundingBoxMargin, boundingBoxMargin, boundingBoxMargin)).isEmpty();

                        if (isEmpty && (movedWrongly || !noCollisionAfterMove) && !this.playerEntity.isPlayerSleeping())
                        {
                            this.setPlayerLocation(this.lastPosX, this.lastPosY, this.lastPosZ, targetYaw, targetPitch);
                            return;
                        }
                    }

                    AxisAlignedBB axisAlignedBB = this.playerEntity.getEntityBoundingBox().expand(boundingBoxMargin, boundingBoxMargin, boundingBoxMargin).addCoord(0.0, -0.55, 0.0);

                    if (this.serverController.isFlightAllowed() || this.playerEntity.capabilities.allowFlying || worldServer.checkBlockCollision(axisAlignedBB))
                    {
                        this.floatingTickCount = 0;
                    }
                    else if (requestedDeltaY >= -0.03125)
                    {
                        this.floatingTickCount++;

                        if (this.floatingTickCount > 80)
                        {
                            logger.warn(this.playerEntity.getName() + " was kicked for floating too long!");
                            this.kickPlayerFromServer("Flying is not enabled on this server");
                            return;
                        }
                    }

                    this.playerEntity.onGround = packetIn.isOnGround();
                    this.serverController.getConfigurationManager().serverUpdateMountedMovingPlayer(this.playerEntity);
                    this.playerEntity.handleFalling(this.playerEntity.posY - fallStartY, packetIn.isOnGround());
                }
                else if (this.networkTickCount - this.lastPositionUpdateTick > 20)
                {
                    this.setPlayerLocation(
                        this.lastPosX, this.lastPosY, this.lastPosZ, this.playerEntity.rotationYaw, this.playerEntity.rotationPitch
                    );
                }
            }
        }
    }

    public void setPlayerLocation(double x, double y, double z, float yaw, float pitch)
    {
        this.setPlayerLocation(x, y, z, yaw, pitch, Collections.emptySet());
    }

    public void setPlayerLocation(
        double x, double y, double z, float yaw, float pitch, Set<S08PacketPlayerPosLook.EnumFlags> relativeSet
    )
    {
        this.hasMoved = false;
        this.lastPosX = x;
        this.lastPosY = y;
        this.lastPosZ = z;

        if (relativeSet.contains(S08PacketPlayerPosLook.EnumFlags.X))
        {
            this.lastPosX = this.lastPosX + this.playerEntity.posX;
        }

        if (relativeSet.contains(S08PacketPlayerPosLook.EnumFlags.Y))
        {
            this.lastPosY = this.lastPosY + this.playerEntity.posY;
        }

        if (relativeSet.contains(S08PacketPlayerPosLook.EnumFlags.Z))
        {
            this.lastPosZ = this.lastPosZ + this.playerEntity.posZ;
        }

        float absoluteYaw = yaw;
        float absolutePitch = pitch;

        if (relativeSet.contains(S08PacketPlayerPosLook.EnumFlags.Y_ROT))
        {
            absoluteYaw += this.playerEntity.rotationYaw;
        }

        if (relativeSet.contains(S08PacketPlayerPosLook.EnumFlags.X_ROT))
        {
            absolutePitch += this.playerEntity.rotationPitch;
        }

        this.playerEntity.setPositionAndRotation(this.lastPosX, this.lastPosY, this.lastPosZ, absoluteYaw, absolutePitch);
        this.playerEntity.playerNetServerHandler.sendPacket(new S08PacketPlayerPosLook(x, y, z, yaw, pitch, relativeSet));
    }

    @Override
    public void processPlayerDigging(C07PacketPlayerDigging packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        WorldServer worldServer = this.serverController.worldServerForDimension(this.playerEntity.dimension);
        BlockPos position = packetIn.getPosition();
        this.playerEntity.markPlayerActive();

        switch (packetIn.getStatus())
        {
            case DROP_ITEM:
                if (!this.playerEntity.isSpectator())
                {
                    this.playerEntity.dropOneItem(false);
                }

                return;

            case DROP_ALL_ITEMS:
                if (!this.playerEntity.isSpectator())
                {
                    this.playerEntity.dropOneItem(true);
                }

                return;

            case RELEASE_USE_ITEM:
                this.playerEntity.stopUsingItem();
                return;

            case START_DESTROY_BLOCK:
            case ABORT_DESTROY_BLOCK:
            case STOP_DESTROY_BLOCK:
                double deltaX = this.playerEntity.posX - (position.getX() + 0.5);
                double deltaY = this.playerEntity.posY - (position.getY() + 0.5) + 1.5;
                double deltaZ = this.playerEntity.posZ - (position.getZ() + 0.5);
                double distanceSq = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;

                if (distanceSq > 36.0)
                {
                    return;
                }
                else if (position.getY() >= this.serverController.getBuildLimit())
                {
                    return;
                }
                else
                {
                    if (packetIn.getStatus() == C07PacketPlayerDigging.Action.START_DESTROY_BLOCK)
                    {
                        if (!this.serverController.isBlockProtected(worldServer, position, this.playerEntity) && worldServer.getWorldBorder().contains(position))
                        {
                            this.playerEntity.theItemInWorldManager.onBlockClicked(position, packetIn.getFacing());
                        }
                        else
                        {
                            this.playerEntity.playerNetServerHandler.sendPacket(new S23PacketBlockChange(worldServer, position));
                        }
                    }
                    else
                    {
                        if (packetIn.getStatus() == C07PacketPlayerDigging.Action.STOP_DESTROY_BLOCK)
                        {
                            this.playerEntity.theItemInWorldManager.blockRemoving(position);
                        }
                        else if (packetIn.getStatus() == C07PacketPlayerDigging.Action.ABORT_DESTROY_BLOCK)
                        {
                            this.playerEntity.theItemInWorldManager.cancelDestroyingBlock();
                        }

                        if (worldServer.getBlockState(position).getBlock().getMaterial() != Material.air)
                        {
                            this.playerEntity.playerNetServerHandler.sendPacket(new S23PacketBlockChange(worldServer, position));
                        }
                    }

                    return;
                }

            default:
                throw new IllegalArgumentException("Invalid player action");
        }
    }

    @Override
    public void processPlayerBlockPlacement(C08PacketPlayerBlockPlacement packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        WorldServer worldServer = this.serverController.worldServerForDimension(this.playerEntity.dimension);
        ItemStack currentItem = this.playerEntity.inventory.getCurrentItem();
        boolean shouldResyncBlocks = false;
        BlockPos position = packetIn.getPosition();
        EnumFacing front = EnumFacing.getFront(packetIn.getPlacedBlockDirection());
        this.playerEntity.markPlayerActive();

        if (packetIn.getPlacedBlockDirection() == 255)
        {
            if (currentItem == null)
            {
                return;
            }

            this.playerEntity.theItemInWorldManager.tryUseItem(this.playerEntity, worldServer, currentItem);
        }
        else if (position.getY() < this.serverController.getBuildLimit() - 1
                 || front != EnumFacing.UP && position.getY() < this.serverController.getBuildLimit())
        {
            if (this.hasMoved
                    && this.playerEntity.getDistanceSq(position.getX() + 0.5, position.getY() + 0.5, position.getZ() + 0.5) < 64.0
                    && !this.serverController.isBlockProtected(worldServer, position, this.playerEntity)
                    && worldServer.getWorldBorder().contains(position))
            {
                this.playerEntity
                .theItemInWorldManager
                .activateBlockOrUseItem(
                    this.playerEntity,
                    worldServer,
                    currentItem,
                    position,
                    front,
                    packetIn.getPlacedBlockOffsetX(),
                    packetIn.getPlacedBlockOffsetY(),
                    packetIn.getPlacedBlockOffsetZ()
                );
            }

            shouldResyncBlocks = true;
        }
        else
        {
            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("build.tooHigh", this.serverController.getBuildLimit());
            chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.RED);
            this.playerEntity.playerNetServerHandler.sendPacket(new S02PacketChat(chatComponentTranslation));
            shouldResyncBlocks = true;
        }

        if (shouldResyncBlocks)
        {
            this.playerEntity.playerNetServerHandler.sendPacket(new S23PacketBlockChange(worldServer, position));
            this.playerEntity.playerNetServerHandler.sendPacket(new S23PacketBlockChange(worldServer, position.offset(front)));
        }

        currentItem = this.playerEntity.inventory.getCurrentItem();

        if (currentItem != null && currentItem.stackSize == 0)
        {
            this.playerEntity.inventory.mainInventory[this.playerEntity.inventory.currentItem] = null;
            currentItem = null;
        }

        if (currentItem == null || currentItem.getMaxItemUseDuration() == 0)
        {
            this.playerEntity.isChangingQuantityOnly = true;
            this.playerEntity.inventory.mainInventory[this.playerEntity.inventory.currentItem] = ItemStack.copyItemStack(
                    this.playerEntity.inventory.mainInventory[this.playerEntity.inventory.currentItem]
                );
            Slot slot = this.playerEntity.openContainer.getSlotFromInventory(this.playerEntity.inventory, this.playerEntity.inventory.currentItem);
            this.playerEntity.openContainer.detectAndSendChanges();
            this.playerEntity.isChangingQuantityOnly = false;

            if (!ItemStack.areItemStacksEqual(this.playerEntity.inventory.getCurrentItem(), packetIn.getStack()))
            {
                this.sendPacket(
                    new S2FPacketSetSlot(this.playerEntity.openContainer.windowId, slot.slotNumber, this.playerEntity.inventory.getCurrentItem())
                );
            }
        }
    }

    @Override
    public void handleSpectate(C18PacketSpectate packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());

        if (this.playerEntity.isSpectator())
        {
            Entity entity = null;

            for (WorldServer worldServer : this.serverController.worldServers)
            {
                if (worldServer != null)
                {
                    entity = packetIn.getEntity(worldServer);

                    if (entity != null)
                    {
                        break;
                    }
                }
            }

            if (entity != null)
            {
                this.playerEntity.setSpectatingEntity(this.playerEntity);
                this.playerEntity.mountEntity(null);

                if (entity.worldObj != this.playerEntity.worldObj)
                {
                    WorldServer server = this.playerEntity.getServerForPlayer();
                    WorldServer targetWorld = (WorldServer)entity.worldObj;
                    this.playerEntity.dimension = entity.dimension;
                    this.sendPacket(
                        new S07PacketRespawn(
                            this.playerEntity.dimension,
                            server.getDifficulty(),
                            server.getWorldInfo().getTerrainType(),
                            this.playerEntity.theItemInWorldManager.getGameType()
                        )
                    );
                    server.removePlayerEntityDangerously(this.playerEntity);
                    this.playerEntity.isDead = false;
                    this.playerEntity.setLocationAndAngles(entity.posX, entity.posY, entity.posZ, entity.rotationYaw, entity.rotationPitch);

                    if (this.playerEntity.isEntityAlive())
                    {
                        server.updateEntityWithOptionalForce(this.playerEntity, false);
                        targetWorld.spawnEntityInWorld(this.playerEntity);
                        targetWorld.updateEntityWithOptionalForce(this.playerEntity, false);
                    }

                    this.playerEntity.setWorld(targetWorld);
                    this.serverController.getConfigurationManager().preparePlayer(this.playerEntity, server);
                    this.playerEntity.setPositionAndUpdate(entity.posX, entity.posY, entity.posZ);
                    this.playerEntity.theItemInWorldManager.setWorld(targetWorld);
                    this.serverController.getConfigurationManager().updateTimeAndWeatherForPlayer(this.playerEntity, targetWorld);
                    this.serverController.getConfigurationManager().syncPlayerInventory(this.playerEntity);
                }
                else
                {
                    this.playerEntity.setPositionAndUpdate(entity.posX, entity.posY, entity.posZ);
                }
            }
        }
    }

    @Override
    public void handleResourcePackStatus(C19PacketResourcePackStatus packetIn)
    {
    }

    @Override
    public void onDisconnect(IChatComponent reason)
    {
        logger.info(this.playerEntity.getName() + " lost connection: " + reason);
        this.serverController.refreshStatusNextTick();
        ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("multiplayer.player.left", this.playerEntity.getDisplayName());
        chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.YELLOW);
        this.serverController.getConfigurationManager().sendChatMsg(chatComponentTranslation);
        this.playerEntity.mountEntityAndWakeUp();
        this.serverController.getConfigurationManager().playerLoggedOut(this.playerEntity);

        if (this.serverController.isSinglePlayer() && this.playerEntity.getName().equals(this.serverController.getServerOwner()))
        {
            logger.info("Stopping singleplayer server as player logged out");
            this.serverController.initiateShutdown();
        }
    }

    public void sendPacket(final Packet packetIn)
    {
        if (packetIn instanceof S02PacketChat)
        {
            S02PacketChat s02PacketChat = (S02PacketChat)packetIn;
            EntityPlayer.EnumChatVisibility entityplayer$enumchatvisibility = this.playerEntity.getChatVisibility();

            if (entityplayer$enumchatvisibility == EntityPlayer.EnumChatVisibility.HIDDEN)
            {
                return;
            }

            if (entityplayer$enumchatvisibility == EntityPlayer.EnumChatVisibility.SYSTEM && !s02PacketChat.isChat())
            {
                return;
            }
        }

        try
        {
            this.netManager.sendPacket(packetIn);
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Sending packet");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Packet being sent");
            crashReportCategory.addCrashSectionCallable("Packet class", new Callable<String>()
            {
                public String call() throws Exception
                {
                    return packetIn.getClass().getCanonicalName();
                }
            });
            throw new ReportedException(crashReport);
        }
    }

    @Override
    public void processHeldItemChange(C09PacketHeldItemChange packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());

        if (packetIn.getSlotId() >= 0 && packetIn.getSlotId() < InventoryPlayer.getHotbarSize())
        {
            this.playerEntity.inventory.currentItem = packetIn.getSlotId();
            this.playerEntity.markPlayerActive();
        }
        else
        {
            logger.warn(this.playerEntity.getName() + " tried to set an invalid carried item");
        }
    }

    @Override
    public void processChatMessage(C01PacketChatMessage packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());

        if (this.playerEntity.getChatVisibility() == EntityPlayer.EnumChatVisibility.HIDDEN)
        {
            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("chat.cannotSend");
            chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.RED);
            this.sendPacket(new S02PacketChat(chatComponentTranslation));
        }
        else
        {
            this.playerEntity.markPlayerActive();
            String message = packetIn.getMessage();
            message = StringUtils.normalizeSpace(message);

            for (int index = 0; index < message.length(); index++)
            {
                if (!ChatAllowedCharacters.isAllowedCharacter(message.charAt(index)))
                {
                    this.kickPlayerFromServer("Illegal characters in chat");
                    return;
                }
            }

            if (message.startsWith("/"))
            {
                this.handleSlashCommand(message);
            }
            else
            {
                IChatComponent chatComponent = new ChatComponentTranslation("chat.type.text", this.playerEntity.getDisplayName(), message);
                this.serverController.getConfigurationManager().sendChatMsgImpl(chatComponent, false);
            }

            this.chatSpamThresholdCount += 20;

            if (this.chatSpamThresholdCount > 200 && !this.serverController.getConfigurationManager().canSendCommands(this.playerEntity.getGameProfile()))
            {
                this.kickPlayerFromServer("disconnect.spam");
            }
        }
    }

    private void handleSlashCommand(String command)
    {
        this.serverController.getCommandManager().executeCommand(this.playerEntity, command);
    }

    @Override
    public void handleAnimation(C0APacketAnimation packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.markPlayerActive();
        this.playerEntity.swingItem();
    }

    @Override
    public void processEntityAction(C0BPacketEntityAction packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.markPlayerActive();

        switch (packetIn.getAction())
        {
            case START_SNEAKING:
                this.playerEntity.setSneaking(true);
                break;

            case STOP_SNEAKING:
                this.playerEntity.setSneaking(false);
                break;

            case START_SPRINTING:
                this.playerEntity.setSprinting(true);
                break;

            case STOP_SPRINTING:
                this.playerEntity.setSprinting(false);
                break;

            case STOP_SLEEPING:
                this.playerEntity.wakeUpPlayer(false, true, true);
                this.hasMoved = false;
                break;

            case RIDING_JUMP:
                if (this.playerEntity.ridingEntity instanceof EntityHorse)
                {
                    ((EntityHorse)this.playerEntity.ridingEntity).setJumpPower(packetIn.getAuxData());
                }

                break;

            case OPEN_INVENTORY:
                if (this.playerEntity.ridingEntity instanceof EntityHorse)
                {
                    ((EntityHorse)this.playerEntity.ridingEntity).openGUI(this.playerEntity);
                }

                break;

            default:
                throw new IllegalArgumentException("Invalid client command!");
        }
    }

    @Override
    public void processUseEntity(C02PacketUseEntity packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        WorldServer worldServer = this.serverController.worldServerForDimension(this.playerEntity.dimension);
        Entity entity = packetIn.getEntityFromWorld(worldServer);
        this.playerEntity.markPlayerActive();

        if (entity != null)
        {
            boolean canEntityBeSeen = this.playerEntity.canEntityBeSeen(entity);
            double maxDistanceSq = 36.0;

            if (!canEntityBeSeen)
            {
                maxDistanceSq = 9.0;
            }

            if (this.playerEntity.getDistanceSqToEntity(entity) < maxDistanceSq)
            {
                if (packetIn.getAction() == C02PacketUseEntity.Action.INTERACT)
                {
                    this.playerEntity.interactWith(entity);
                }
                else if (packetIn.getAction() == C02PacketUseEntity.Action.INTERACT_AT)
                {
                    entity.interactAt(this.playerEntity, packetIn.getHitVec());
                }
                else if (packetIn.getAction() == C02PacketUseEntity.Action.ATTACK)
                {
                    if (entity instanceof EntityItem || entity instanceof EntityXPOrb || entity instanceof EntityArrow || entity == this.playerEntity)
                    {
                        this.kickPlayerFromServer("Attempting to attack an invalid entity");
                        this.serverController.logWarning("Player " + this.playerEntity.getName() + " tried to attack an invalid entity");
                        return;
                    }

                    this.playerEntity.attackTargetEntityWithCurrentItem(entity);
                }
            }
        }
    }

    @Override
    public void processClientStatus(C16PacketClientStatus packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.markPlayerActive();
        C16PacketClientStatus.EnumState c16packetclientstatus$enumstate = packetIn.getStatus();

        switch (c16packetclientstatus$enumstate)
        {
            case PERFORM_RESPAWN:
                if (this.playerEntity.playerConqueredTheEnd)
                {
                    this.playerEntity = this.serverController.getConfigurationManager().recreatePlayerEntity(this.playerEntity, 0, true);
                }
                else if (this.playerEntity.getServerForPlayer().getWorldInfo().isHardcoreModeEnabled())
                {
                    if (this.serverController.isSinglePlayer() && this.playerEntity.getName().equals(this.serverController.getServerOwner()))
                    {
                        this.playerEntity.playerNetServerHandler.kickPlayerFromServer("You have died. Game over, man, it's game over!");
                        this.serverController.deleteWorldAndStopServer();
                    }
                    else
                    {
                        UserListBansEntry userListBansEntry = new UserListBansEntry(
                            this.playerEntity.getGameProfile(), null, "(You just lost the game)", null, "Death in Hardcore"
                        );
                        this.serverController.getConfigurationManager().getBannedPlayers().addEntry(userListBansEntry);
                        this.playerEntity.playerNetServerHandler.kickPlayerFromServer("You have died. Game over, man, it's game over!");
                    }
                }
                else
                {
                    if (this.playerEntity.getHealth() > 0.0F)
                    {
                        return;
                    }

                    this.playerEntity = this.serverController.getConfigurationManager().recreatePlayerEntity(this.playerEntity, 0, false);
                }

                break;

            case REQUEST_STATS:
                this.playerEntity.getStatFile().sendStats(this.playerEntity);
                break;

            case OPEN_INVENTORY_ACHIEVEMENT:
                this.playerEntity.triggerAchievement(AchievementList.openInventory);
        }
    }

    @Override
    public void processCloseWindow(C0DPacketCloseWindow packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.closeContainer();
    }

    @Override
    public void processClickWindow(C0EPacketClickWindow packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.markPlayerActive();

        if (this.playerEntity.openContainer.windowId == packetIn.getWindowId()
                && this.playerEntity.openContainer.getCanCraft(this.playerEntity))
        {
            if (this.playerEntity.isSpectator())
            {
                List<ItemStack> list = Lists.newArrayList();

                for (int index = 0; index < this.playerEntity.openContainer.inventorySlots.size(); index++)
                {
                    list.add(this.playerEntity.openContainer.inventorySlots.get(index).getStack());
                }

                this.playerEntity.updateCraftingInventory(this.playerEntity.openContainer, list);
            }
            else
            {
                ItemStack itemStack = this.playerEntity
                                      .openContainer
                                      .slotClick(packetIn.getSlotId(), packetIn.getUsedButton(), packetIn.getMode(), this.playerEntity);

                if (ItemStack.areItemStacksEqual(packetIn.getClickedItem(), itemStack))
                {
                    this.playerEntity.playerNetServerHandler.sendPacket(new S32PacketConfirmTransaction(packetIn.getWindowId(), packetIn.getActionNumber(), true));
                    this.playerEntity.isChangingQuantityOnly = true;
                    this.playerEntity.openContainer.detectAndSendChanges();
                    this.playerEntity.updateHeldItem();
                    this.playerEntity.isChangingQuantityOnly = false;
                }
                else
                {
                    this.pendingTransactions.addKey(this.playerEntity.openContainer.windowId, packetIn.getActionNumber());
                    this.playerEntity
                    .playerNetServerHandler
                    .sendPacket(new S32PacketConfirmTransaction(packetIn.getWindowId(), packetIn.getActionNumber(), false));
                    this.playerEntity.openContainer.setCanCraft(this.playerEntity, false);
                    List<ItemStack> slotContents = Lists.newArrayList();

                    for (int slotIndex = 0; slotIndex < this.playerEntity.openContainer.inventorySlots.size(); slotIndex++)
                    {
                        slotContents.add(this.playerEntity.openContainer.inventorySlots.get(slotIndex).getStack());
                    }

                    this.playerEntity.updateCraftingInventory(this.playerEntity.openContainer, slotContents);
                }
            }
        }
    }

    @Override
    public void processEnchantItem(C11PacketEnchantItem packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.markPlayerActive();

        if (this.playerEntity.openContainer.windowId == packetIn.getWindowId()
                && this.playerEntity.openContainer.getCanCraft(this.playerEntity)
                && !this.playerEntity.isSpectator())
        {
            this.playerEntity.openContainer.enchantItem(this.playerEntity, packetIn.getButton());
            this.playerEntity.openContainer.detectAndSendChanges();
        }
    }

    @Override
    public void processCreativeInventoryAction(C10PacketCreativeInventoryAction packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());

        if (this.playerEntity.theItemInWorldManager.isCreative())
        {
            boolean isDropAction = packetIn.getSlotId() < 0;
            ItemStack stack = packetIn.getStack();

            if (stack != null && stack.hasTagCompound() && stack.getTagCompound().hasKey("BlockEntityTag", 10))
            {
                NBTTagCompound compoundTag = stack.getTagCompound().getCompoundTag("BlockEntityTag");

                if (compoundTag.hasKey("x") && compoundTag.hasKey("y") && compoundTag.hasKey("z"))
                {
                    BlockPos blockPos = new BlockPos(compoundTag.getInteger("x"), compoundTag.getInteger("y"), compoundTag.getInteger("z"));
                    TileEntity tileEntity = this.playerEntity.worldObj.getTileEntity(blockPos);

                    if (tileEntity != null)
                    {
                        NBTTagCompound nbtTagCompound = new NBTTagCompound();
                        tileEntity.writeToNBT(nbtTagCompound);
                        nbtTagCompound.removeTag("x");
                        nbtTagCompound.removeTag("y");
                        nbtTagCompound.removeTag("z");
                        stack.setTagInfo("BlockEntityTag", nbtTagCompound);
                    }
                }
            }

            boolean isValidSlot = packetIn.getSlotId() >= 1 && packetIn.getSlotId() < 36 + InventoryPlayer.getHotbarSize();
            boolean isValidItem = stack == null || stack.getItem() != null;
            boolean hasValidMetaAndSize = stack == null || stack.getMetadata() >= 0 && stack.stackSize <= 64 && stack.stackSize > 0;

            if (isValidSlot && isValidItem && hasValidMetaAndSize)
            {
                if (stack == null)
                {
                    this.playerEntity.inventoryContainer.putStackInSlot(packetIn.getSlotId(), null);
                }
                else
                {
                    this.playerEntity.inventoryContainer.putStackInSlot(packetIn.getSlotId(), stack);
                }

                this.playerEntity.inventoryContainer.setCanCraft(this.playerEntity, true);
            }
            else if (isDropAction && isValidItem && hasValidMetaAndSize && this.itemDropThreshold < 200)
            {
                this.itemDropThreshold += 20;
                EntityItem entityItem = this.playerEntity.dropPlayerItemWithRandomChoice(stack, true);

                if (entityItem != null)
                {
                    entityItem.setAgeToCreativeDespawnTime();
                }
            }
        }
    }

    @Override
    public void processConfirmTransaction(C0FPacketConfirmTransaction packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        Short oshort = this.pendingTransactions.lookup(this.playerEntity.openContainer.windowId);

        if (oshort != null
                && packetIn.getUid() == oshort
                && this.playerEntity.openContainer.windowId == packetIn.getWindowId()
                && !this.playerEntity.openContainer.getCanCraft(this.playerEntity)
                && !this.playerEntity.isSpectator())
        {
            this.playerEntity.openContainer.setCanCraft(this.playerEntity, true);
        }
    }

    @Override
    public void processUpdateSign(C12PacketUpdateSign packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.markPlayerActive();
        WorldServer worldServer = this.serverController.worldServerForDimension(this.playerEntity.dimension);
        BlockPos position = packetIn.getPosition();

        if (worldServer.isBlockLoaded(position))
        {
            TileEntity tileEntity = worldServer.getTileEntity(position);

            if (!(tileEntity instanceof TileEntitySign))
            {
                return;
            }

            TileEntitySign tileEntitySign = (TileEntitySign)tileEntity;

            if (!tileEntitySign.getIsEditable() || tileEntitySign.getPlayer() != this.playerEntity)
            {
                this.serverController.logWarning("Player " + this.playerEntity.getName() + " just tried to change non-editable sign");
                return;
            }

            IChatComponent[] lines = packetIn.getLines();

            for (int index = 0; index < lines.length; index++)
            {
                tileEntitySign.signText[index] = new ChatComponentText(EnumChatFormatting.getTextWithoutFormattingCodes(lines[index].getUnformattedText()));
            }

            tileEntitySign.markDirty();
            worldServer.markBlockForUpdate(position);
        }
    }

    @Override
    public void processKeepAlive(C00PacketKeepAlive packetIn)
    {
        if (packetIn.getKey() == this.keepAliveId)
        {
            int latencyMillis = (int)(this.currentTimeMillis() - this.lastPingTime);
            this.playerEntity.ping = (this.playerEntity.ping * 3 + latencyMillis) / 4;
        }
    }

    private long currentTimeMillis()
    {
        return System.nanoTime() / 1000000L;
    }

    @Override
    public void processPlayerAbilities(C13PacketPlayerAbilities packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.capabilities.isFlying = packetIn.isFlying() && this.playerEntity.capabilities.allowFlying;
    }

    @Override
    public void processTabComplete(C14PacketTabComplete packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        List<String> list = Lists.newArrayList();

        for (String string : this.serverController.getTabCompletions(this.playerEntity, packetIn.getMessage(), packetIn.getTargetBlock()))
        {
            list.add(string);
        }

        this.playerEntity.playerNetServerHandler.sendPacket(new S3APacketTabComplete(list.toArray(new String[list.size()])));
    }

    @Override
    public void processClientSettings(C15PacketClientSettings packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());
        this.playerEntity.handleClientSettings(packetIn);
    }

    @Override
    public void processVanilla250Packet(C17PacketCustomPayload packetIn)
    {
        PacketThreadUtil.checkThreadAndEnqueue(packetIn, this, this.playerEntity.getServerForPlayer());

        if ("MC|BEdit".equals(packetIn.getChannelName()))
        {
            PacketBuffer packetBuffer = new PacketBuffer(Unpooled.wrappedBuffer(packetIn.getBufferData()));

            try
            {
                ItemStack itemStack = packetBuffer.readItemStackFromBuffer();

                if (itemStack == null)
                {
                    return;
                }

                if (!ItemWritableBook.isNBTValid(itemStack.getTagCompound()))
                {
                    throw new IOException("Invalid book tag!");
                }

                ItemStack currentItem = this.playerEntity.inventory.getCurrentItem();

                if (currentItem != null)
                {
                    if (itemStack.getItem() == Items.writable_book && itemStack.getItem() == currentItem.getItem())
                    {
                        currentItem.setTagInfo("pages", itemStack.getTagCompound().getTagList("pages", 8));
                    }

                    return;
                }
            }
            catch (Exception bookEditException)
            {
                logger.error("Couldn't handle book info", bookEditException);
                return;
            }
            finally
            {
                packetBuffer.release();
            }

            return;
        }
        else if ("MC|BSign".equals(packetIn.getChannelName()))
        {
            PacketBuffer signBuffer = new PacketBuffer(Unpooled.wrappedBuffer(packetIn.getBufferData()));

            try
            {
                ItemStack signedBook = signBuffer.readItemStackFromBuffer();

                if (signedBook == null)
                {
                    return;
                }

                if (!ItemEditableBook.validBookTagContents(signedBook.getTagCompound()))
                {
                    throw new IOException("Invalid book tag!");
                }

                ItemStack heldBook = this.playerEntity.inventory.getCurrentItem();

                if (heldBook != null)
                {
                    if (signedBook.getItem() == Items.written_book && heldBook.getItem() == Items.writable_book)
                    {
                        heldBook.setTagInfo("author", new NBTTagString(this.playerEntity.getName()));
                        heldBook.setTagInfo("title", new NBTTagString(signedBook.getTagCompound().getString("title")));
                        heldBook.setTagInfo("pages", signedBook.getTagCompound().getTagList("pages", 8));
                        heldBook.setItem(Items.written_book);
                    }

                    return;
                }
            }
            catch (Exception bookSignException)
            {
                logger.error("Couldn't sign book", bookSignException);
                return;
            }
            finally
            {
                signBuffer.release();
            }

            return;
        }
        else if ("MC|TrSel".equals(packetIn.getChannelName()))
        {
            try
            {
                int currentRecipeIndex = packetIn.getBufferData().readInt();
                Container openContainer = this.playerEntity.openContainer;

                if (openContainer instanceof ContainerMerchant)
                {
                    ((ContainerMerchant)openContainer).setCurrentRecipeIndex(currentRecipeIndex);
                }
            }
            catch (Exception tradeSelectException)
            {
                logger.error("Couldn't select trade", tradeSelectException);
            }
        }
        else if ("MC|AdvCdm".equals(packetIn.getChannelName()))
        {
            if (!this.serverController.isCommandBlockEnabled())
            {
                this.playerEntity.addChatMessage(new ChatComponentTranslation("advMode.notEnabled"));
            }
            else if (this.playerEntity.canCommandSenderUseCommand(2, "") && this.playerEntity.capabilities.isCreativeMode)
            {
                PacketBuffer bufferData = packetIn.getBufferData();

                try
                {
                    int commandBlockType = bufferData.readByte();
                    CommandBlockLogic commandBlockLogic = null;

                    if (commandBlockType == 0)
                    {
                        TileEntity tileEntity = this.playerEntity
                                                .worldObj
                                                .getTileEntity(new BlockPos(bufferData.readInt(), bufferData.readInt(), bufferData.readInt()));

                        if (tileEntity instanceof TileEntityCommandBlock)
                        {
                            commandBlockLogic = ((TileEntityCommandBlock)tileEntity).getCommandBlockLogic();
                        }
                    }
                    else if (commandBlockType == 1)
                    {
                        Entity entity = this.playerEntity.worldObj.getEntityByID(bufferData.readInt());

                        if (entity instanceof EntityMinecartCommandBlock)
                        {
                            commandBlockLogic = ((EntityMinecartCommandBlock)entity).getCommandBlockLogic();
                        }
                    }

                    String command = bufferData.readStringFromBuffer(bufferData.readableBytes());
                    boolean shouldTrackOutput = bufferData.readBoolean();

                    if (commandBlockLogic != null)
                    {
                        commandBlockLogic.setCommand(command);
                        commandBlockLogic.setTrackOutput(shouldTrackOutput);

                        if (!shouldTrackOutput)
                        {
                            commandBlockLogic.setLastOutput(null);
                        }

                        commandBlockLogic.updateCommand();
                        this.playerEntity.addChatMessage(new ChatComponentTranslation("advMode.setCommand.success", command));
                    }
                }
                catch (Exception commandBlockException)
                {
                    logger.error("Couldn't set command block", commandBlockException);
                }
                finally
                {
                    bufferData.release();
                }
            }
            else
            {
                this.playerEntity.addChatMessage(new ChatComponentTranslation("advMode.notAllowed"));
            }
        }
        else if ("MC|Beacon".equals(packetIn.getChannelName()))
        {
            if (this.playerEntity.openContainer instanceof ContainerBeacon)
            {
                try
                {
                    PacketBuffer beaconBuffer = packetIn.getBufferData();
                    int value = beaconBuffer.readInt();
                    int secondaryEffect = beaconBuffer.readInt();
                    ContainerBeacon containerBeacon = (ContainerBeacon)this.playerEntity.openContainer;
                    Slot slot = containerBeacon.getSlot(0);

                    if (slot.getHasStack())
                    {
                        slot.decrStackSize(1);
                        IInventory beaconInventory = containerBeacon.getTileEntity();
                        beaconInventory.setField(1, value);
                        beaconInventory.setField(2, secondaryEffect);
                        beaconInventory.markDirty();
                    }
                }
                catch (Exception exception)
                {
                    logger.error("Couldn't set beacon", exception);
                }
            }
        }
        else if ("MC|ItemName".equals(packetIn.getChannelName()) && this.playerEntity.openContainer instanceof ContainerRepair)
        {
            ContainerRepair containerRepair = (ContainerRepair)this.playerEntity.openContainer;

            if (packetIn.getBufferData() != null && packetIn.getBufferData().readableBytes() >= 1)
            {
                String newName = ChatAllowedCharacters.filterAllowedCharacters(packetIn.getBufferData().readStringFromBuffer(32767));

                if (newName.length() <= 30)
                {
                    containerRepair.updateItemName(newName);
                }
            }
            else
            {
                containerRepair.updateItemName("");
            }
        }
    }
}
