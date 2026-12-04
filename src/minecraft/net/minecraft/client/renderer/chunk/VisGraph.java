package net.minecraft.client.renderer.chunk;

import com.google.common.collect.Lists;
import java.util.BitSet;
import java.util.EnumSet;
import java.util.Queue;
import java.util.Set;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IntegerCache;

public class VisGraph
{
    private static final int DX = (int)Math.pow(16.0, 0.0);
    private static final int DZ = (int)Math.pow(16.0, 1.0);
    private static final int DY = (int)Math.pow(16.0, 2.0);
    private final BitSet bitSet = new BitSet(4096);
    private static final int[] INDEX_OF_EDGES = new int[1352];
    private int empty = 4096;

    public void setOpaqueCube(BlockPos pos)
    {
        this.bitSet.set(getIndex(pos), true);
        this.empty--;
    }

    private static int getIndex(BlockPos pos)
    {
        return getIndex(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    private static int getIndex(int x, int y, int z)
    {
        return x << 0 | y << 8 | z << 4;
    }

    public SetVisibility computeVisibility()
    {
        SetVisibility setVisibility = new SetVisibility();

        if (4096 - this.empty < 256)
        {
            setVisibility.setAllVisible(true);
        }
        else if (this.empty == 0)
        {
            setVisibility.setAllVisible(false);
        }
        else
        {
            for (int pos : INDEX_OF_EDGES)
            {
                if (!this.bitSet.get(pos))
                {
                    setVisibility.setManyVisible(this.floodFill(pos));
                }
            }
        }

        return setVisibility;
    }

    public Set<EnumFacing> getVisibleFacings(BlockPos pos)
    {
        return this.floodFill(getIndex(pos));
    }

    private Set<EnumFacing> floodFill(int pos)
    {
        Set<EnumFacing> set = EnumSet.noneOf(EnumFacing.class);
        Queue<Integer> queue = Lists.newLinkedList();
        queue.add(IntegerCache.getInteger(pos));
        this.bitSet.set(pos, true);

        while (!queue.isEmpty())
        {
            int currentIndex = queue.poll();
            this.addEdges(currentIndex, set);

            for (EnumFacing facing : EnumFacing.values())
            {
                int neighborIndexAtFace = this.getNeighborIndexAtFace(currentIndex, facing);

                if (neighborIndexAtFace >= 0 && !this.bitSet.get(neighborIndexAtFace))
                {
                    this.bitSet.set(neighborIndexAtFace, true);
                    queue.add(IntegerCache.getInteger(neighborIndexAtFace));
                }
            }
        }

        return set;
    }

    private void addEdges(int pos, Set<EnumFacing> setFacings)
    {
        int localX = pos >> 0 & 15;

        if (localX == 0)
        {
            setFacings.add(EnumFacing.WEST);
        }
        else if (localX == 15)
        {
            setFacings.add(EnumFacing.EAST);
        }

        int localY = pos >> 8 & 15;

        if (localY == 0)
        {
            setFacings.add(EnumFacing.DOWN);
        }
        else if (localY == 15)
        {
            setFacings.add(EnumFacing.UP);
        }

        int localZ = pos >> 4 & 15;

        if (localZ == 0)
        {
            setFacings.add(EnumFacing.NORTH);
        }
        else if (localZ == 15)
        {
            setFacings.add(EnumFacing.SOUTH);
        }
    }

    private int getNeighborIndexAtFace(int pos, EnumFacing facing)
    {
        switch (facing)
        {
            case DOWN:
                if ((pos >> 8 & 15) == 0)
                {
                    return -1;
                }

                return pos - DY;

            case UP:
                if ((pos >> 8 & 15) == 15)
                {
                    return -1;
                }

                return pos + DY;

            case NORTH:
                if ((pos >> 4 & 15) == 0)
                {
                    return -1;
                }

                return pos - DZ;

            case SOUTH:
                if ((pos >> 4 & 15) == 15)
                {
                    return -1;
                }

                return pos + DZ;

            case WEST:
                if ((pos >> 0 & 15) == 0)
                {
                    return -1;
                }

                return pos - DX;

            case EAST:
                if ((pos >> 0 & 15) == 15)
                {
                    return -1;
                }

                return pos + DX;

            default:
                return -1;
        }
    }

    static
    {
        int minCoord = 0;
        int maxCoord = 15;
        int edgeCount = 0;

        for (int index = 0; index < 16; index++)
        {
            for (int localY = 0; localY < 16; localY++)
            {
                for (int localZ = 0; localZ < 16; localZ++)
                {
                    if (index == 0 || index == 15 || localY == 0 || localY == 15 || localZ == 0 || localZ == 15)
                    {
                        INDEX_OF_EDGES[edgeCount++] = getIndex(index, localY, localZ);
                    }
                }
            }
        }
    }
}
