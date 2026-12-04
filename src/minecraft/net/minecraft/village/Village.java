package net.minecraft.village;

import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import java.util.Iterator;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerProfileCache;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class Village
{
    private World worldObj;
    private final List<VillageDoorInfo> villageDoorInfoList = Lists.newArrayList();
    private BlockPos centerHelper = BlockPos.ORIGIN;
    private BlockPos center = BlockPos.ORIGIN;
    private int villageRadius;
    private int lastAddDoorTimestamp;
    private int tickCounter;
    private int numVillagers;
    private int noBreedTicks;
    private TreeMap<String, Integer> playerReputation = new TreeMap<>();
    private List<Village.VillageAggressor> villageAgressors = Lists.newArrayList();
    private int numIronGolems;

    public Village()
    {
    }

    public Village(World worldIn)
    {
        this.worldObj = worldIn;
    }

    public void setWorld(World worldIn)
    {
        this.worldObj = worldIn;
    }

    public void tick(int tickCounterIn)
    {
        this.tickCounter = tickCounterIn;
        this.removeDeadAndOutOfRangeDoors();
        this.removeDeadAndOldAgressors();

        if (tickCounterIn % 20 == 0)
        {
            this.updateNumVillagers();
        }

        if (tickCounterIn % 30 == 0)
        {
            this.updateNumIronGolems();
        }

        int maxIronGolems = this.numVillagers / 10;

        if (this.numIronGolems < maxIronGolems && this.villageDoorInfoList.size() > 20 && this.worldObj.rand.nextInt(7000) == 0)
        {
            Vec3 vec3 = this.findRandomSpawnPos(this.center, 2, 4, 2);

            if (vec3 != null)
            {
                EntityIronGolem entityIronGolem = new EntityIronGolem(this.worldObj);
                entityIronGolem.setPosition(vec3.xCoord, vec3.yCoord, vec3.zCoord);
                this.worldObj.spawnEntityInWorld(entityIronGolem);
                this.numIronGolems++;
            }
        }
    }

    private Vec3 findRandomSpawnPos(BlockPos pos, int x, int y, int z)
    {
        for (int index = 0; index < 10; index++)
        {
            BlockPos blockPos = pos.add(
                                    this.worldObj.rand.nextInt(16) - 8, this.worldObj.rand.nextInt(6) - 3, this.worldObj.rand.nextInt(16) - 8
                                );

            if (this.isBlockPosWithinSqVillageRadius(blockPos) && this.isAreaClearAround(new BlockPos(x, y, z), blockPos))
            {
                return new Vec3(blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }
        }

        return null;
    }

    /**
     * Checks to see if the volume around blockLocation is clear and able to fit blockSize
     */
    private boolean isAreaClearAround(BlockPos blockSize, BlockPos blockLocation)
    {
        if (!World.doesBlockHaveSolidTopSurface(this.worldObj, blockLocation.down()))
        {
            return false;
        }

        int startX = blockLocation.getX() - blockSize.getX() / 2;
        int startZ = blockLocation.getZ() - blockSize.getZ() / 2;

        for (int index = startX; index < startX + blockSize.getX(); index++)
        {
            for (int blockY = blockLocation.getY(); blockY < blockLocation.getY() + blockSize.getY(); blockY++)
            {
                for (int blockZ = startZ; blockZ < startZ + blockSize.getZ(); blockZ++)
                {
                    if (this.worldObj.getBlockState(new BlockPos(index, blockY, blockZ)).getBlock().isNormalCube())
                    {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private void updateNumIronGolems()
    {
        List<EntityIronGolem> entities = this.worldObj
                                     .getEntitiesWithinAABB(
                                         EntityIronGolem.class,
                                         new AxisAlignedBB(
                                             this.center.getX() - this.villageRadius,
                                             this.center.getY() - 4,
                                             this.center.getZ() - this.villageRadius,
                                             this.center.getX() + this.villageRadius,
                                             this.center.getY() + 4,
                                             this.center.getZ() + this.villageRadius
                                         )
                                     );
        this.numIronGolems = entities.size();
    }

    private void updateNumVillagers()
    {
        List<EntityVillager> entities = this.worldObj
                                    .getEntitiesWithinAABB(
                                        EntityVillager.class,
                                        new AxisAlignedBB(
                                            this.center.getX() - this.villageRadius,
                                            this.center.getY() - 4,
                                            this.center.getZ() - this.villageRadius,
                                            this.center.getX() + this.villageRadius,
                                            this.center.getY() + 4,
                                            this.center.getZ() + this.villageRadius
                                        )
                                    );
        this.numVillagers = entities.size();

        if (this.numVillagers == 0)
        {
            this.playerReputation.clear();
        }
    }

    public BlockPos getCenter()
    {
        return this.center;
    }

    public int getVillageRadius()
    {
        return this.villageRadius;
    }

    public int getNumVillageDoors()
    {
        return this.villageDoorInfoList.size();
    }

    public int getTicksSinceLastDoorAdding()
    {
        return this.tickCounter - this.lastAddDoorTimestamp;
    }

    public int getNumVillagers()
    {
        return this.numVillagers;
    }

    /**
     * Checks to see if the distance squared between this BlockPos and the center of this Village is less than this
     * Village's villageRadius squared
     */
    public boolean isBlockPosWithinSqVillageRadius(BlockPos pos)
    {
        return this.center.distanceSq(pos) < this.villageRadius * this.villageRadius;
    }

    public List<VillageDoorInfo> getVillageDoorInfoList()
    {
        return this.villageDoorInfoList;
    }

    public VillageDoorInfo getNearestDoor(BlockPos pos)
    {
        VillageDoorInfo villageDoorInfo = null;
        int nearestDistanceSq = Integer.MAX_VALUE;

        for (VillageDoorInfo candidateDoor : this.villageDoorInfoList)
        {
            int distanceToDoorBlockSq = candidateDoor.getDistanceToDoorBlockSq(pos);

            if (distanceToDoorBlockSq < nearestDistanceSq)
            {
                villageDoorInfo = candidateDoor;
                nearestDistanceSq = distanceToDoorBlockSq;
            }
        }

        return villageDoorInfo;
    }

    public VillageDoorInfo getDoorInfo(BlockPos pos)
    {
        VillageDoorInfo villageDoorInfo = null;
        int lowestCost = Integer.MAX_VALUE;

        for (VillageDoorInfo candidateDoor : this.villageDoorInfoList)
        {
            int distanceToDoorBlockSq = candidateDoor.getDistanceToDoorBlockSq(pos);

            if (distanceToDoorBlockSq > 256)
            {
                distanceToDoorBlockSq *= 1000;
            }
            else
            {
                distanceToDoorBlockSq = candidateDoor.getDoorOpeningRestrictionCounter();
            }

            if (distanceToDoorBlockSq < lowestCost)
            {
                villageDoorInfo = candidateDoor;
                lowestCost = distanceToDoorBlockSq;
            }
        }

        return villageDoorInfo;
    }

    public VillageDoorInfo getExistedDoor(BlockPos doorBlock)
    {
        if (this.center.distanceSq(doorBlock) > this.villageRadius * this.villageRadius)
        {
            return null;
        }

        for (VillageDoorInfo villageDoorInfo : this.villageDoorInfoList)
        {
            if (villageDoorInfo.getDoorBlockPos().getX() == doorBlock.getX()
                    && villageDoorInfo.getDoorBlockPos().getZ() == doorBlock.getZ()
                    && Math.abs(villageDoorInfo.getDoorBlockPos().getY() - doorBlock.getY()) <= 1)
            {
                return villageDoorInfo;
            }
        }

        return null;
    }

    public void addVillageDoorInfo(VillageDoorInfo doorInfo)
    {
        this.villageDoorInfoList.add(doorInfo);
        this.centerHelper = this.centerHelper.add(doorInfo.getDoorBlockPos());
        this.updateVillageRadiusAndCenter();
        this.lastAddDoorTimestamp = doorInfo.getInsidePosY();
    }

    public boolean isAnnihilated()
    {
        return this.villageDoorInfoList.isEmpty();
    }

    public void addOrRenewAgressor(EntityLivingBase entitylivingbaseIn)
    {
        for (Village.VillageAggressor village$villageaggressor : this.villageAgressors)
        {
            if (village$villageaggressor.agressor == entitylivingbaseIn)
            {
                village$villageaggressor.agressionTime = this.tickCounter;
                return;
            }
        }

        this.villageAgressors.add(new Village.VillageAggressor(entitylivingbaseIn, this.tickCounter));
    }

    public EntityLivingBase findNearestVillageAggressor(EntityLivingBase entitylivingbaseIn)
    {
        double nearestDistanceSq = Double.MAX_VALUE;
        Village.VillageAggressor village$villageaggressor = null;

        for (int index = 0; index < this.villageAgressors.size(); index++)
        {
            Village.VillageAggressor village$villageaggressor1 = this.villageAgressors.get(index);
            double distanceSqToEntity = village$villageaggressor1.agressor.getDistanceSqToEntity(entitylivingbaseIn);

            if (!(distanceSqToEntity > nearestDistanceSq))
            {
                village$villageaggressor = village$villageaggressor1;
                nearestDistanceSq = distanceSqToEntity;
            }
        }

        return village$villageaggressor != null ? village$villageaggressor.agressor : null;
    }

    public EntityPlayer getNearestTargetPlayer(EntityLivingBase villageDefender)
    {
        double nearestDistanceSq = Double.MAX_VALUE;
        EntityPlayer entityPlayer = null;

        for (String playerName : this.playerReputation.keySet())
        {
            if (this.isPlayerReputationTooLow(playerName))
            {
                EntityPlayer playerEntity = this.worldObj.getPlayerEntityByName(playerName);

                if (playerEntity != null)
                {
                    double distanceSqToEntity = playerEntity.getDistanceSqToEntity(villageDefender);

                    if (!(distanceSqToEntity > nearestDistanceSq))
                    {
                        entityPlayer = playerEntity;
                        nearestDistanceSq = distanceSqToEntity;
                    }
                }
            }
        }

        return entityPlayer;
    }

    private void removeDeadAndOldAgressors()
    {
        Iterator<Village.VillageAggressor> iterator = this.villageAgressors.iterator();

        while (iterator.hasNext())
        {
            Village.VillageAggressor village$villageaggressor = iterator.next();

            if (!village$villageaggressor.agressor.isEntityAlive() || Math.abs(this.tickCounter - village$villageaggressor.agressionTime) > 300)
            {
                iterator.remove();
            }
        }
    }

    private void removeDeadAndOutOfRangeDoors()
    {
        boolean hasRemovedDoor = false;
        boolean shouldResetRestrictions = this.worldObj.rand.nextInt(50) == 0;
        Iterator<VillageDoorInfo> iterator = this.villageDoorInfoList.iterator();

        while (iterator.hasNext())
        {
            VillageDoorInfo villageDoorInfo = iterator.next();

            if (shouldResetRestrictions)
            {
                villageDoorInfo.resetDoorOpeningRestrictionCounter();
            }

            if (!this.isWoodDoor(villageDoorInfo.getDoorBlockPos()) || Math.abs(this.tickCounter - villageDoorInfo.getInsidePosY()) > 1200)
            {
                this.centerHelper = this.centerHelper.subtract(villageDoorInfo.getDoorBlockPos());
                hasRemovedDoor = true;
                villageDoorInfo.setIsDetachedFromVillageFlag(true);
                iterator.remove();
            }
        }

        if (hasRemovedDoor)
        {
            this.updateVillageRadiusAndCenter();
        }
    }

    private boolean isWoodDoor(BlockPos pos)
    {
        Block block = this.worldObj.getBlockState(pos).getBlock();
        return block instanceof BlockDoor ? block.getMaterial() == Material.wood : false;
    }

    private void updateVillageRadiusAndCenter()
    {
        int size = this.villageDoorInfoList.size();

        if (size == 0)
        {
            this.center = new BlockPos(0, 0, 0);
            this.villageRadius = 0;
        }
        else
        {
            this.center = new BlockPos(
                this.centerHelper.getX() / size, this.centerHelper.getY() / size, this.centerHelper.getZ() / size
            );
            int maxDistanceSq = 0;

            for (VillageDoorInfo villageDoorInfo : this.villageDoorInfoList)
            {
                maxDistanceSq = Math.max(villageDoorInfo.getDistanceToDoorBlockSq(this.center), maxDistanceSq);
            }

            this.villageRadius = Math.max(32, (int)Math.sqrt(maxDistanceSq) + 1);
        }
    }

    public int getReputationForPlayer(String playerName)
    {
        Integer integer = this.playerReputation.get(playerName);
        return integer != null ? integer : 0;
    }

    public int setReputationForPlayer(String playerName, int reputation)
    {
        int currentReputation = this.getReputationForPlayer(playerName);
        int newReputation = MathHelper.clamp_int(currentReputation + reputation, -30, 10);
        this.playerReputation.put(playerName, newReputation);
        return newReputation;
    }

    public boolean isPlayerReputationTooLow(String playerName)
    {
        return this.getReputationForPlayer(playerName) <= -15;
    }

    public void readVillageDataFromNBT(NBTTagCompound compound)
    {
        this.numVillagers = compound.getInteger("PopSize");
        this.villageRadius = compound.getInteger("Radius");
        this.numIronGolems = compound.getInteger("Golems");
        this.lastAddDoorTimestamp = compound.getInteger("Stable");
        this.tickCounter = compound.getInteger("Tick");
        this.noBreedTicks = compound.getInteger("MTick");
        this.center = new BlockPos(compound.getInteger("CX"), compound.getInteger("CY"), compound.getInteger("CZ"));
        this.centerHelper = new BlockPos(compound.getInteger("ACX"), compound.getInteger("ACY"), compound.getInteger("ACZ"));
        NBTTagList tagList = compound.getTagList("Doors", 10);

        for (int index = 0; index < tagList.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
            VillageDoorInfo villageDoorInfo = new VillageDoorInfo(
                new BlockPos(compoundTagAt.getInteger("X"), compoundTagAt.getInteger("Y"), compoundTagAt.getInteger("Z")),
                compoundTagAt.getInteger("IDX"),
                compoundTagAt.getInteger("IDZ"),
                compoundTagAt.getInteger("TS")
            );
            this.villageDoorInfoList.add(villageDoorInfo);
        }

        NBTTagList playerTagList = compound.getTagList("Players", 10);

        for (int playerIndex = 0; playerIndex < playerTagList.tagCount(); playerIndex++)
        {
            NBTTagCompound playerTag = playerTagList.getCompoundTagAt(playerIndex);

            if (playerTag.hasKey("UUID"))
            {
                PlayerProfileCache playerProfileCache = MinecraftServer.getServer().getPlayerProfileCache();
                GameProfile profile = playerProfileCache.getProfileByUUID(UUID.fromString(playerTag.getString("UUID")));

                if (profile != null)
                {
                    this.playerReputation.put(profile.name(), playerTag.getInteger("S"));
                }
            }
            else
            {
                this.playerReputation.put(playerTag.getString("Name"), playerTag.getInteger("S"));
            }
        }
    }

    public void writeVillageDataToNBT(NBTTagCompound compound)
    {
        compound.setInteger("PopSize", this.numVillagers);
        compound.setInteger("Radius", this.villageRadius);
        compound.setInteger("Golems", this.numIronGolems);
        compound.setInteger("Stable", this.lastAddDoorTimestamp);
        compound.setInteger("Tick", this.tickCounter);
        compound.setInteger("MTick", this.noBreedTicks);
        compound.setInteger("CX", this.center.getX());
        compound.setInteger("CY", this.center.getY());
        compound.setInteger("CZ", this.center.getZ());
        compound.setInteger("ACX", this.centerHelper.getX());
        compound.setInteger("ACY", this.centerHelper.getY());
        compound.setInteger("ACZ", this.centerHelper.getZ());
        NBTTagList nbtTagList = new NBTTagList();

        for (VillageDoorInfo villageDoorInfo : this.villageDoorInfoList)
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            nbtTagCompound.setInteger("X", villageDoorInfo.getDoorBlockPos().getX());
            nbtTagCompound.setInteger("Y", villageDoorInfo.getDoorBlockPos().getY());
            nbtTagCompound.setInteger("Z", villageDoorInfo.getDoorBlockPos().getZ());
            nbtTagCompound.setInteger("IDX", villageDoorInfo.getInsideOffsetX());
            nbtTagCompound.setInteger("IDZ", villageDoorInfo.getInsideOffsetZ());
            nbtTagCompound.setInteger("TS", villageDoorInfo.getInsidePosY());
            nbtTagList.appendTag(nbtTagCompound);
        }

        compound.setTag("Doors", nbtTagList);
        NBTTagList playerTagList = new NBTTagList();

        for (String username : this.playerReputation.keySet())
        {
            NBTTagCompound playerTag = new NBTTagCompound();
            PlayerProfileCache playerProfileCache = MinecraftServer.getServer().getPlayerProfileCache();
            GameProfile gameProfile = playerProfileCache.getGameProfileForUsername(username);

            if (gameProfile != null)
            {
                playerTag.setString("UUID", gameProfile.id().toString());
                playerTag.setInteger("S", this.playerReputation.get(username));
                playerTagList.appendTag(playerTag);
            }
        }

        compound.setTag("Players", playerTagList);
    }

    public void endMatingSeason()
    {
        this.noBreedTicks = this.tickCounter;
    }

    public boolean isMatingSeason()
    {
        return this.noBreedTicks == 0 || this.tickCounter - this.noBreedTicks >= 3600;
    }

    public void setDefaultPlayerReputation(int defaultReputation)
    {
        for (String playerName : this.playerReputation.keySet())
        {
            this.setReputationForPlayer(playerName, defaultReputation);
        }
    }

    class VillageAggressor
    {
        public EntityLivingBase agressor;
        public int agressionTime;

        VillageAggressor(EntityLivingBase agressorIn, int agressionTimeIn)
        {
            this.agressor = agressorIn;
            this.agressionTime = agressionTimeIn;
        }
    }
}
