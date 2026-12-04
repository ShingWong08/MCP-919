package net.minecraft.tileentity;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.StringUtils;
import net.minecraft.util.WeightedRandom;
import net.minecraft.world.World;

public abstract class MobSpawnerBaseLogic
{
    private int spawnDelay = 20;
    private String mobID = "Pig";
    private final List<MobSpawnerBaseLogic.WeightedRandomMinecart> minecartToSpawn = Lists.newArrayList();
    private MobSpawnerBaseLogic.WeightedRandomMinecart randomEntity;
    private double mobRotation;
    private double prevMobRotation;
    private int minSpawnDelay = 200;
    private int maxSpawnDelay = 800;
    private int spawnCount = 4;
    private Entity cachedEntity;
    private int maxNearbyEntities = 6;
    private int activatingRangeFromPlayer = 16;
    private int spawnRange = 4;

    private String getEntityNameToSpawn()
    {
        if (this.getRandomEntity() == null)
        {
            if (this.mobID != null && this.mobID.equals("Minecart"))
            {
                this.mobID = "MinecartRideable";
            }

            return this.mobID;
        }
        else
        {
            return this.getRandomEntity().entityType;
        }
    }

    public void setEntityName(String name)
    {
        this.mobID = name;
    }

    private boolean isActivated()
    {
        BlockPos spawnerPosition = this.getSpawnerPosition();
        return this.getSpawnerWorld()
               .isAnyPlayerWithinRangeAt(spawnerPosition.getX() + 0.5, spawnerPosition.getY() + 0.5, spawnerPosition.getZ() + 0.5, this.activatingRangeFromPlayer);
    }

    public void updateSpawner()
    {
        if (this.isActivated())
        {
            BlockPos spawnerPosition = this.getSpawnerPosition();

            if (this.getSpawnerWorld().isRemote)
            {
                double xCoord = spawnerPosition.getX() + this.getSpawnerWorld().rand.nextFloat();
                double yCoord = spawnerPosition.getY() + this.getSpawnerWorld().rand.nextFloat();
                double zCoord = spawnerPosition.getZ() + this.getSpawnerWorld().rand.nextFloat();
                this.getSpawnerWorld().spawnParticle(EnumParticleTypes.SMOKE_NORMAL, xCoord, yCoord, zCoord, 0.0, 0.0, 0.0);
                this.getSpawnerWorld().spawnParticle(EnumParticleTypes.FLAME, xCoord, yCoord, zCoord, 0.0, 0.0, 0.0);

                if (this.spawnDelay > 0)
                {
                    this.spawnDelay--;
                }

                this.prevMobRotation = this.mobRotation;
                this.mobRotation = (this.mobRotation + 1000.0F / (this.spawnDelay + 200.0F)) % 360.0;
            }
            else
            {
                if (this.spawnDelay == -1)
                {
                    this.resetTimer();
                }

                if (this.spawnDelay > 0)
                {
                    this.spawnDelay--;
                    return;
                }

                boolean hasSpawnedAny = false;

                for (int index = 0; index < this.spawnCount; index++)
                {
                    Entity entity = EntityList.createEntityByName(this.getEntityNameToSpawn(), this.getSpawnerWorld());

                    if (entity == null)
                    {
                        return;
                    }

                    int size = this.getSpawnerWorld()
                            .getEntitiesWithinAABB(
                                entity.getClass(),
                                new AxisAlignedBB(
                                    spawnerPosition.getX(),
                                    spawnerPosition.getY(),
                                    spawnerPosition.getZ(),
                                    spawnerPosition.getX() + 1,
                                    spawnerPosition.getY() + 1,
                                    spawnerPosition.getZ() + 1
                                )
                                .expand(this.spawnRange, this.spawnRange, this.spawnRange)
                            )
                            .size();

                    if (size >= this.maxNearbyEntities)
                    {
                        this.resetTimer();
                        return;
                    }

                    double x = spawnerPosition.getX()
                                + (this.getSpawnerWorld().rand.nextDouble() - this.getSpawnerWorld().rand.nextDouble()) * this.spawnRange
                                + 0.5;
                    double y = spawnerPosition.getY() + this.getSpawnerWorld().rand.nextInt(3) - 1;
                    double z = spawnerPosition.getZ()
                                + (this.getSpawnerWorld().rand.nextDouble() - this.getSpawnerWorld().rand.nextDouble()) * this.spawnRange
                                + 0.5;
                    EntityLiving entityLiving = entity instanceof EntityLiving ? (EntityLiving)entity : null;
                    entity.setLocationAndAngles(x, y, z, this.getSpawnerWorld().rand.nextFloat() * 360.0F, 0.0F);

                    if (entityLiving == null || entityLiving.getCanSpawnHere() && entityLiving.isNotColliding())
                    {
                        this.spawnNewEntity(entity, true);
                        this.getSpawnerWorld().playAuxSFX(2004, spawnerPosition, 0);

                        if (entityLiving != null)
                        {
                            entityLiving.spawnExplosionParticle();
                        }

                        hasSpawnedAny = true;
                    }
                }

                if (hasSpawnedAny)
                {
                    this.resetTimer();
                }
            }
        }
    }

    private Entity spawnNewEntity(Entity entityIn, boolean spawn)
    {
        if (this.getRandomEntity() != null)
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            entityIn.writeToNBTOptional(nbtTagCompound);

            for (String key : this.getRandomEntity().nbtData.getKeySet())
            {
                NBTBase tag = this.getRandomEntity().nbtData.getTag(key);
                nbtTagCompound.setTag(key, tag.copy());
            }

            entityIn.readFromNBT(nbtTagCompound);

            if (entityIn.worldObj != null && spawn)
            {
                entityIn.worldObj.spawnEntityInWorld(entityIn);
            }

            Entity entity = entityIn;

            while (nbtTagCompound.hasKey("Riding", 10))
            {
                NBTTagCompound compoundTag = nbtTagCompound.getCompoundTag("Riding");
                Entity mount = EntityList.createEntityByName(compoundTag.getString("id"), entityIn.worldObj);

                if (mount != null)
                {
                    NBTTagCompound mountTagCompound = new NBTTagCompound();
                    mount.writeToNBTOptional(mountTagCompound);

                    for (String mountKey : compoundTag.getKeySet())
                    {
                        NBTBase mountTag = compoundTag.getTag(mountKey);
                        mountTagCompound.setTag(mountKey, mountTag.copy());
                    }

                    mount.readFromNBT(mountTagCompound);
                    mount.setLocationAndAngles(entity.posX, entity.posY, entity.posZ, entity.rotationYaw, entity.rotationPitch);

                    if (entityIn.worldObj != null && spawn)
                    {
                        entityIn.worldObj.spawnEntityInWorld(mount);
                    }

                    entity.mountEntity(mount);
                }

                entity = mount;
                nbtTagCompound = compoundTag;
            }
        }
        else if (entityIn instanceof EntityLivingBase && entityIn.worldObj != null && spawn)
        {
            if (entityIn instanceof EntityLiving)
            {
                ((EntityLiving)entityIn).onInitialSpawn(entityIn.worldObj.getDifficultyForLocation(new BlockPos(entityIn)), null);
            }

            entityIn.worldObj.spawnEntityInWorld(entityIn);
        }

        return entityIn;
    }

    private void resetTimer()
    {
        if (this.maxSpawnDelay <= this.minSpawnDelay)
        {
            this.spawnDelay = this.minSpawnDelay;
        }
        else
        {
            this.spawnDelay = this.minSpawnDelay + this.getSpawnerWorld().rand.nextInt(this.maxSpawnDelay - this.minSpawnDelay);
        }

        if (this.minecartToSpawn.size() > 0)
        {
            this.setRandomEntity(WeightedRandom.getRandomItem(this.getSpawnerWorld().rand, this.minecartToSpawn));
        }

        this.broadcastEvent(1);
    }

    public void readFromNBT(NBTTagCompound nbt)
    {
        this.mobID = nbt.getString("EntityId");
        this.spawnDelay = nbt.getShort("Delay");
        this.minecartToSpawn.clear();

        if (nbt.hasKey("SpawnPotentials", 9))
        {
            NBTTagList tagList = nbt.getTagList("SpawnPotentials", 10);

            for (int index = 0; index < tagList.tagCount(); index++)
            {
                this.minecartToSpawn.add(new MobSpawnerBaseLogic.WeightedRandomMinecart(tagList.getCompoundTagAt(index)));
            }
        }

        if (nbt.hasKey("SpawnData", 10))
        {
            this.setRandomEntity(new MobSpawnerBaseLogic.WeightedRandomMinecart(nbt.getCompoundTag("SpawnData"), this.mobID));
        }
        else
        {
            this.setRandomEntity(null);
        }

        if (nbt.hasKey("MinSpawnDelay", 99))
        {
            this.minSpawnDelay = nbt.getShort("MinSpawnDelay");
            this.maxSpawnDelay = nbt.getShort("MaxSpawnDelay");
            this.spawnCount = nbt.getShort("SpawnCount");
        }

        if (nbt.hasKey("MaxNearbyEntities", 99))
        {
            this.maxNearbyEntities = nbt.getShort("MaxNearbyEntities");
            this.activatingRangeFromPlayer = nbt.getShort("RequiredPlayerRange");
        }

        if (nbt.hasKey("SpawnRange", 99))
        {
            this.spawnRange = nbt.getShort("SpawnRange");
        }

        if (this.getSpawnerWorld() != null)
        {
            this.cachedEntity = null;
        }
    }

    public void writeToNBT(NBTTagCompound nbt)
    {
        String entityNameToSpawn = this.getEntityNameToSpawn();

        if (!StringUtils.isNullOrEmpty(entityNameToSpawn))
        {
            nbt.setString("EntityId", entityNameToSpawn);
            nbt.setShort("Delay", (short)this.spawnDelay);
            nbt.setShort("MinSpawnDelay", (short)this.minSpawnDelay);
            nbt.setShort("MaxSpawnDelay", (short)this.maxSpawnDelay);
            nbt.setShort("SpawnCount", (short)this.spawnCount);
            nbt.setShort("MaxNearbyEntities", (short)this.maxNearbyEntities);
            nbt.setShort("RequiredPlayerRange", (short)this.activatingRangeFromPlayer);
            nbt.setShort("SpawnRange", (short)this.spawnRange);

            if (this.getRandomEntity() != null)
            {
                nbt.setTag("SpawnData", this.getRandomEntity().nbtData.copy());
            }

            if (this.getRandomEntity() != null || this.minecartToSpawn.size() > 0)
            {
                NBTTagList nbtTagList = new NBTTagList();

                if (this.minecartToSpawn.size() > 0)
                {
                    for (MobSpawnerBaseLogic.WeightedRandomMinecart mobspawnerbaselogic$weightedrandomminecart : this.minecartToSpawn)
                    {
                        nbtTagList.appendTag(mobspawnerbaselogic$weightedrandomminecart.toNBT());
                    }
                }
                else
                {
                    nbtTagList.appendTag(this.getRandomEntity().toNBT());
                }

                nbt.setTag("SpawnPotentials", nbtTagList);
            }
        }
    }

    /**
     * Returns the entity displayed inside the spawner, creating it from the spawn data and caching it on first use.
     */
    public Entity getCachedEntity(World worldIn)
    {
        if (this.cachedEntity == null)
        {
            Entity entity = EntityList.createEntityByName(this.getEntityNameToSpawn(), worldIn);

            if (entity != null)
            {
                entity = this.spawnNewEntity(entity, false);
                this.cachedEntity = entity;
            }
        }

        return this.cachedEntity;
    }

    public boolean setDelayToMin(int delay)
    {
        if (delay == 1 && this.getSpawnerWorld().isRemote)
        {
            this.spawnDelay = this.minSpawnDelay;
            return true;
        }
        else
        {
            return false;
        }
    }

    private MobSpawnerBaseLogic.WeightedRandomMinecart getRandomEntity()
    {
        return this.randomEntity;
    }

    public void setRandomEntity(MobSpawnerBaseLogic.WeightedRandomMinecart weightedRandomMinecart)
    {
        this.randomEntity = weightedRandomMinecart;
    }

    /**
     * Sends a spawner event with the given id to clients, as a block event for a spawner block or an entity status for
     * a spawner minecart.
     */
    public abstract void broadcastEvent(int id);

    public abstract World getSpawnerWorld();

    public abstract BlockPos getSpawnerPosition();

    public double getMobRotation()
    {
        return this.mobRotation;
    }

    public double getPrevMobRotation()
    {
        return this.prevMobRotation;
    }

    public class WeightedRandomMinecart extends WeightedRandom.Item
    {
        private final NBTTagCompound nbtData;
        private final String entityType;

        public WeightedRandomMinecart(NBTTagCompound tagCompound)
        {
            this(tagCompound.getCompoundTag("Properties"), tagCompound.getString("Type"), tagCompound.getInteger("Weight"));
        }

        public WeightedRandomMinecart(NBTTagCompound tagCompound, String type)
        {
            this(tagCompound, type, 1);
        }

        private WeightedRandomMinecart(NBTTagCompound tagCompound, String type, int weight)
        {
            super(weight);

            if (type.equals("Minecart"))
            {
                if (tagCompound != null)
                {
                    type = EntityMinecart.EnumMinecartType.byNetworkID(tagCompound.getInteger("Type")).getName();
                }
                else
                {
                    type = "MinecartRideable";
                }
            }

            this.nbtData = tagCompound;
            this.entityType = type;
        }

        public NBTTagCompound toNBT()
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            nbtTagCompound.setTag("Properties", this.nbtData);
            nbtTagCompound.setString("Type", this.entityType);
            nbtTagCompound.setInteger("Weight", this.itemWeight);
            return nbtTagCompound;
        }
    }
}
