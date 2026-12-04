package net.minecraft.world.storage;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S34PacketMaps;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec4b;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

public class MapData extends WorldSavedData
{
    public int xCenter;
    public int zCenter;
    public byte dimension;
    public byte scale;
    public byte[] colors = new byte[16384];
    public List<MapData.MapInfo> playersArrayList = Lists.newArrayList();
    private Map<EntityPlayer, MapData.MapInfo> playersHashMap = Maps.newHashMap();
    public Map<String, Vec4b> mapDecorations = Maps.newLinkedHashMap();

    public MapData(String mapname)
    {
        super(mapname);
    }

    public void calculateMapCenter(double x, double z, int mapScale)
    {
        int mapSizeInBlocks = 128 * (1 << mapScale);
        int mapGridX = MathHelper.floor_double((x + 64.0) / mapSizeInBlocks);
        int mapGridZ = MathHelper.floor_double((z + 64.0) / mapSizeInBlocks);
        this.xCenter = mapGridX * mapSizeInBlocks + mapSizeInBlocks / 2 - 64;
        this.zCenter = mapGridZ * mapSizeInBlocks + mapSizeInBlocks / 2 - 64;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        this.dimension = nbt.getByte("dimension");
        this.xCenter = nbt.getInteger("xCenter");
        this.zCenter = nbt.getInteger("zCenter");
        this.scale = nbt.getByte("scale");
        this.scale = (byte)MathHelper.clamp_int(this.scale, 0, 4);
        int width = nbt.getShort("width");
        int height = nbt.getShort("height");

        if (width == 128 && height == 128)
        {
            this.colors = nbt.getByteArray("colors");
        }
        else
        {
            byte[] byteArray = nbt.getByteArray("colors");
            this.colors = new byte[16384];
            int offsetX = (128 - width) / 2;
            int offsetY = (128 - height) / 2;

            for (int index = 0; index < height; index++)
            {
                int targetY = index + offsetY;

                if (targetY >= 0 || targetY < 128)
                {
                    for (int sourceX = 0; sourceX < width; sourceX++)
                    {
                        int targetX = sourceX + offsetX;

                        if (targetX >= 0 || targetX < 128)
                        {
                            this.colors[targetX + targetY * 128] = byteArray[sourceX + index * width];
                        }
                    }
                }
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt)
    {
        nbt.setByte("dimension", this.dimension);
        nbt.setInteger("xCenter", this.xCenter);
        nbt.setInteger("zCenter", this.zCenter);
        nbt.setByte("scale", this.scale);
        nbt.setShort("width", (short)128);
        nbt.setShort("height", (short)128);
        nbt.setByteArray("colors", this.colors);
    }

    public void updateVisiblePlayers(EntityPlayer player, ItemStack mapStack)
    {
        if (!this.playersHashMap.containsKey(player))
        {
            MapData.MapInfo mapdata$mapinfo = new MapData.MapInfo(player);
            this.playersHashMap.put(player, mapdata$mapinfo);
            this.playersArrayList.add(mapdata$mapinfo);
        }

        if (!player.inventory.hasItemStack(mapStack))
        {
            this.mapDecorations.remove(player.getName());
        }

        for (int index = 0; index < this.playersArrayList.size(); index++)
        {
            MapData.MapInfo mapdata$mapinfo1 = this.playersArrayList.get(index);

            if (!mapdata$mapinfo1.entityplayerObj.isDead
                    && (mapdata$mapinfo1.entityplayerObj.inventory.hasItemStack(mapStack) || mapStack.isOnItemFrame()))
            {
                if (!mapStack.isOnItemFrame() && mapdata$mapinfo1.entityplayerObj.dimension == this.dimension)
                {
                    this.updateDecorations(
                        0,
                        mapdata$mapinfo1.entityplayerObj.worldObj,
                        mapdata$mapinfo1.entityplayerObj.getName(),
                        mapdata$mapinfo1.entityplayerObj.posX,
                        mapdata$mapinfo1.entityplayerObj.posZ,
                        mapdata$mapinfo1.entityplayerObj.rotationYaw
                    );
                }
            }
            else
            {
                this.playersHashMap.remove(mapdata$mapinfo1.entityplayerObj);
                this.playersArrayList.remove(mapdata$mapinfo1);
            }
        }

        if (mapStack.isOnItemFrame())
        {
            EntityItemFrame itemFrame = mapStack.getItemFrame();
            BlockPos hangingPosition = itemFrame.getHangingPosition();
            this.updateDecorations(
                1,
                player.worldObj,
                "frame-" + itemFrame.getEntityId(),
                hangingPosition.getX(),
                hangingPosition.getZ(),
                itemFrame.facingDirection.getHorizontalIndex() * 90
            );
        }

        if (mapStack.hasTagCompound() && mapStack.getTagCompound().hasKey("Decorations", 9))
        {
            NBTTagList tagList = mapStack.getTagCompound().getTagList("Decorations", 10);

            for (int decorationIndex = 0; decorationIndex < tagList.tagCount(); decorationIndex++)
            {
                NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(decorationIndex);

                if (!this.mapDecorations.containsKey(compoundTagAt.getString("id")))
                {
                    this.updateDecorations(
                        compoundTagAt.getByte("type"),
                        player.worldObj,
                        compoundTagAt.getString("id"),
                        compoundTagAt.getDouble("x"),
                        compoundTagAt.getDouble("z"),
                        compoundTagAt.getDouble("rot")
                    );
                }
            }
        }
    }

    private void updateDecorations(int type, World worldIn, String entityIdentifier, double worldX, double worldZ, double rotation)
    {
        int blocksPerPixel = 1 << this.scale;
        float pixelOffsetX = (float)(worldX - this.xCenter) / blocksPerPixel;
        float pixelOffsetZ = (float)(worldZ - this.zCenter) / blocksPerPixel;
        byte decorationX = (byte)(pixelOffsetX * 2.0F + 0.5);
        byte decorationZ = (byte)(pixelOffsetZ * 2.0F + 0.5);
        int maxPixelOffset = 63;
        byte decorationRotation;

        if (pixelOffsetX >= -maxPixelOffset && pixelOffsetZ >= -maxPixelOffset && pixelOffsetX <= maxPixelOffset && pixelOffsetZ <= maxPixelOffset)
        {
            rotation += rotation < 0.0 ? -8.0 : 8.0;
            decorationRotation = (byte)(rotation * 16.0 / 360.0);

            if (this.dimension < 0)
            {
                int timeSeed = (int)(worldIn.getWorldInfo().getWorldTime() / 10L);
                decorationRotation = (byte)(timeSeed * timeSeed * 34187121 + timeSeed * 121 >> 15 & 15);
            }
        }
        else
        {
            if (!(Math.abs(pixelOffsetX) < 320.0F) || !(Math.abs(pixelOffsetZ) < 320.0F))
            {
                this.mapDecorations.remove(entityIdentifier);
                return;
            }

            type = 6;
            decorationRotation = 0;

            if (pixelOffsetX <= -maxPixelOffset)
            {
                decorationX = (byte)(maxPixelOffset * 2 + 2.5);
            }

            if (pixelOffsetZ <= -maxPixelOffset)
            {
                decorationZ = (byte)(maxPixelOffset * 2 + 2.5);
            }

            if (pixelOffsetX >= maxPixelOffset)
            {
                decorationX = (byte)(maxPixelOffset * 2 + 1);
            }

            if (pixelOffsetZ >= maxPixelOffset)
            {
                decorationZ = (byte)(maxPixelOffset * 2 + 1);
            }
        }

        this.mapDecorations.put(entityIdentifier, new Vec4b((byte)type, decorationX, decorationZ, decorationRotation));
    }

    public Packet getMapPacket(ItemStack mapStack, World worldIn, EntityPlayer player)
    {
        MapData.MapInfo mapdata$mapinfo = this.playersHashMap.get(player);
        return mapdata$mapinfo == null ? null : mapdata$mapinfo.getPacket(mapStack);
    }

    public void updateMapData(int x, int y)
    {
        super.markDirty();

        for (MapData.MapInfo mapdata$mapinfo : this.playersArrayList)
        {
            mapdata$mapinfo.update(x, y);
        }
    }

    public MapData.MapInfo getMapInfo(EntityPlayer player)
    {
        MapData.MapInfo mapdata$mapinfo = this.playersHashMap.get(player);

        if (mapdata$mapinfo == null)
        {
            mapdata$mapinfo = new MapData.MapInfo(player);
            this.playersHashMap.put(player, mapdata$mapinfo);
            this.playersArrayList.add(mapdata$mapinfo);
        }

        return mapdata$mapinfo;
    }

    public class MapInfo
    {
        public final EntityPlayer entityplayerObj;
        private boolean isDirty = true;
        private int minX = 0;
        private int minY = 0;
        private int maxX = 127;
        private int maxY = 127;
        private int tick;
        public int step;

        public MapInfo(EntityPlayer player)
        {
            this.entityplayerObj = player;
        }

        public Packet getPacket(ItemStack stack)
        {
            if (this.isDirty)
            {
                this.isDirty = false;
                return new S34PacketMaps(
                           stack.getMetadata(),
                           MapData.this.scale,
                           MapData.this.mapDecorations.values(),
                           MapData.this.colors,
                           this.minX,
                           this.minY,
                           this.maxX + 1 - this.minX,
                           this.maxY + 1 - this.minY
                       );
            }
            else
            {
                return this.tick++ % 5 == 0
                       ? new S34PacketMaps(
                           stack.getMetadata(), MapData.this.scale, MapData.this.mapDecorations.values(), MapData.this.colors, 0, 0, 0, 0
                       )
                       : null;
            }
        }

        public void update(int x, int y)
        {
            if (this.isDirty)
            {
                this.minX = Math.min(this.minX, x);
                this.minY = Math.min(this.minY, y);
                this.maxX = Math.max(this.maxX, x);
                this.maxY = Math.max(this.maxY, y);
            }
            else
            {
                this.isDirty = true;
                this.minX = x;
                this.minY = y;
                this.maxX = x;
                this.maxY = y;
            }
        }
    }
}
