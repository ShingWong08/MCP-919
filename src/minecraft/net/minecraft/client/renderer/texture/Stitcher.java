package net.minecraft.client.renderer.texture;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.StitcherException;
import net.minecraft.util.MathHelper;

public class Stitcher
{
    private final int mipmapLevelStitcher;
    private final Set<Stitcher.Holder> setStitchHolders = Sets.newHashSetWithExpectedSize(256);
    private final List<Stitcher.Slot> stitchSlots = Lists.newArrayListWithCapacity(256);
    private int currentWidth;
    private int currentHeight;
    private final int maxWidth;
    private final int maxHeight;
    private final boolean forcePowerOf2;
    private final int maxTileDimension;

    public Stitcher(int maxTextureWidth, int maxTextureHeight, boolean forcePowerOfTwo, int maxTileDimension, int mipmapLevel)
    {
        this.mipmapLevelStitcher = mipmapLevel;
        this.maxWidth = maxTextureWidth;
        this.maxHeight = maxTextureHeight;
        this.forcePowerOf2 = forcePowerOfTwo;
        this.maxTileDimension = maxTileDimension;
    }

    public int getCurrentWidth()
    {
        return this.currentWidth;
    }

    public int getCurrentHeight()
    {
        return this.currentHeight;
    }

    public void addSprite(TextureAtlasSprite textureAtlas)
    {
        Stitcher.Holder stitcher$holder = new Stitcher.Holder(textureAtlas, this.mipmapLevelStitcher);

        if (this.maxTileDimension > 0)
        {
            stitcher$holder.setNewDimension(this.maxTileDimension);
        }

        this.setStitchHolders.add(stitcher$holder);
    }

    public void doStitch()
    {
        Stitcher.Holder[] astitcher$holder = this.setStitchHolders.toArray(new Stitcher.Holder[this.setStitchHolders.size()]);
        Arrays.sort(astitcher$holder);

        for (Stitcher.Holder stitcher$holder : astitcher$holder)
        {
            if (!this.allocateSlot(stitcher$holder))
            {
                String message = String.format(
                               "Unable to fit: %s - size: %dx%d - Maybe try a lowerresolution resourcepack?",
                               stitcher$holder.getAtlasSprite().getIconName(),
                               stitcher$holder.getAtlasSprite().getIconWidth(),
                               stitcher$holder.getAtlasSprite().getIconHeight()
                           );
                throw new StitcherException(stitcher$holder, message);
            }
        }

        if (this.forcePowerOf2)
        {
            this.currentWidth = MathHelper.roundUpToPowerOfTwo(this.currentWidth);
            this.currentHeight = MathHelper.roundUpToPowerOfTwo(this.currentHeight);
        }
    }

    public List<TextureAtlasSprite> getStichSlots()
    {
        List<Stitcher.Slot> list = Lists.newArrayList();

        for (Stitcher.Slot stitcher$slot : this.stitchSlots)
        {
            stitcher$slot.getAllStitchSlots(list);
        }

        List<TextureAtlasSprite> sprites = Lists.newArrayList();

        for (Stitcher.Slot stitcher$slot1 : list)
        {
            Stitcher.Holder stitcher$holder = stitcher$slot1.getStitchHolder();
            TextureAtlasSprite atlasSprite = stitcher$holder.getAtlasSprite();
            atlasSprite.initSprite(
                this.currentWidth, this.currentHeight, stitcher$slot1.getOriginX(), stitcher$slot1.getOriginY(), stitcher$holder.isRotated()
            );
            sprites.add(atlasSprite);
        }

        return sprites;
    }

    private static int getMipmapDimension(int dimensionIn, int mipmapLevelIn)
    {
        return (dimensionIn >> mipmapLevelIn) + ((dimensionIn & (1 << mipmapLevelIn) - 1) == 0 ? 0 : 1) << mipmapLevelIn;
    }

    private boolean allocateSlot(Stitcher.Holder holderIn)
    {
        for (int index = 0; index < this.stitchSlots.size(); index++)
        {
            if (this.stitchSlots.get(index).addSlot(holderIn))
            {
                return true;
            }

            holderIn.rotate();

            if (this.stitchSlots.get(index).addSlot(holderIn))
            {
                return true;
            }

            holderIn.rotate();
        }

        return this.expandAndAllocateSlot(holderIn);
    }

    private boolean expandAndAllocateSlot(Stitcher.Holder holderIn)
    {
        int shortSide = Math.min(holderIn.getWidth(), holderIn.getHeight());
        boolean isAtlasEmpty = this.currentWidth == 0 && this.currentHeight == 0;
        boolean growHorizontally;

        if (this.forcePowerOf2)
        {
            int roundedWidth = MathHelper.roundUpToPowerOfTwo(this.currentWidth);
            int roundedHeight = MathHelper.roundUpToPowerOfTwo(this.currentHeight);
            int expandedWidth = MathHelper.roundUpToPowerOfTwo(this.currentWidth + shortSide);
            int expandedHeight = MathHelper.roundUpToPowerOfTwo(this.currentHeight + shortSide);
            boolean fitsExpandedWidth = expandedWidth <= this.maxWidth;
            boolean fitsExpandedHeight = expandedHeight <= this.maxHeight;

            if (!fitsExpandedWidth && !fitsExpandedHeight)
            {
                return false;
            }

            boolean widthChanges = roundedWidth != expandedWidth;
            boolean heightChanges = roundedHeight != expandedHeight;

            if (widthChanges ^ heightChanges)
            {
                growHorizontally = !widthChanges;
            }
            else
            {
                growHorizontally = fitsExpandedWidth && roundedWidth <= roundedHeight;
            }
        }
        else
        {
            boolean fitsWidth = this.currentWidth + shortSide <= this.maxWidth;
            boolean fitsHeight = this.currentHeight + shortSide <= this.maxHeight;

            if (!fitsWidth && !fitsHeight)
            {
                return false;
            }

            growHorizontally = fitsWidth && (isAtlasEmpty || this.currentWidth <= this.currentHeight);
        }

        int longSide = Math.max(holderIn.getWidth(), holderIn.getHeight());

        if (MathHelper.roundUpToPowerOfTwo((growHorizontally ? this.currentHeight : this.currentWidth) + longSide) > (growHorizontally ? this.maxHeight : this.maxWidth))
        {
            return false;
        }

        Stitcher.Slot stitcher$slot;

        if (growHorizontally)
        {
            if (holderIn.getWidth() > holderIn.getHeight())
            {
                holderIn.rotate();
            }

            if (this.currentHeight == 0)
            {
                this.currentHeight = holderIn.getHeight();
            }

            stitcher$slot = new Stitcher.Slot(this.currentWidth, 0, holderIn.getWidth(), this.currentHeight);
            this.currentWidth = this.currentWidth + holderIn.getWidth();
        }
        else
        {
            stitcher$slot = new Stitcher.Slot(0, this.currentHeight, this.currentWidth, holderIn.getHeight());
            this.currentHeight = this.currentHeight + holderIn.getHeight();
        }

        stitcher$slot.addSlot(holderIn);
        this.stitchSlots.add(stitcher$slot);
        return true;
    }

    public static class Holder implements Comparable<Stitcher.Holder>
    {
        private final TextureAtlasSprite theTexture;
        private final int width;
        private final int height;
        private final int mipmapLevelHolder;
        private boolean rotated;
        private float scaleFactor = 1.0F;

        public Holder(TextureAtlasSprite theTextureIn, int mipmapLevelHolderIn)
        {
            this.theTexture = theTextureIn;
            this.width = theTextureIn.getIconWidth();
            this.height = theTextureIn.getIconHeight();
            this.mipmapLevelHolder = mipmapLevelHolderIn;
            this.rotated = Stitcher.getMipmapDimension(this.height, mipmapLevelHolderIn) > Stitcher.getMipmapDimension(this.width, mipmapLevelHolderIn);
        }

        public TextureAtlasSprite getAtlasSprite()
        {
            return this.theTexture;
        }

        public int getWidth()
        {
            return this.rotated
                   ? Stitcher.getMipmapDimension((int)(this.height * this.scaleFactor), this.mipmapLevelHolder)
                   : Stitcher.getMipmapDimension((int)(this.width * this.scaleFactor), this.mipmapLevelHolder);
        }

        public int getHeight()
        {
            return this.rotated
                   ? Stitcher.getMipmapDimension((int)(this.width * this.scaleFactor), this.mipmapLevelHolder)
                   : Stitcher.getMipmapDimension((int)(this.height * this.scaleFactor), this.mipmapLevelHolder);
        }

        public void rotate()
        {
            this.rotated = !this.rotated;
        }

        public boolean isRotated()
        {
            return this.rotated;
        }

        public void setNewDimension(int maxDimension)
        {
            if (this.width > maxDimension && this.height > maxDimension)
            {
                this.scaleFactor = (float)maxDimension / Math.min(this.width, this.height);
            }
        }

        @Override
        public String toString()
        {
            return "Holder{width=" + this.width + ", height=" + this.height + '}';
        }

        public int compareTo(Stitcher.Holder p_compareTo_1_)
        {
            int comparisonResult;

            if (this.getHeight() == p_compareTo_1_.getHeight())
            {
                if (this.getWidth() == p_compareTo_1_.getWidth())
                {
                    if (this.theTexture.getIconName() == null)
                    {
                        return p_compareTo_1_.theTexture.getIconName() == null ? 0 : -1;
                    }

                    return this.theTexture.getIconName().compareTo(p_compareTo_1_.theTexture.getIconName());
                }

                comparisonResult = this.getWidth() < p_compareTo_1_.getWidth() ? 1 : -1;
            }
            else
            {
                comparisonResult = this.getHeight() < p_compareTo_1_.getHeight() ? 1 : -1;
            }

            return comparisonResult;
        }
    }

    public static class Slot
    {
        private final int originX;
        private final int originY;
        private final int width;
        private final int height;
        private List<Stitcher.Slot> subSlots;
        private Stitcher.Holder holder;

        public Slot(int originXIn, int originYIn, int widthIn, int heightIn)
        {
            this.originX = originXIn;
            this.originY = originYIn;
            this.width = widthIn;
            this.height = heightIn;
        }

        public Stitcher.Holder getStitchHolder()
        {
            return this.holder;
        }

        public int getOriginX()
        {
            return this.originX;
        }

        public int getOriginY()
        {
            return this.originY;
        }

        public boolean addSlot(Stitcher.Holder holderIn)
        {
            if (this.holder != null)
            {
                return false;
            }

            int width = holderIn.getWidth();
            int height = holderIn.getHeight();

            if (width <= this.width && height <= this.height)
            {
                if (width == this.width && height == this.height)
                {
                    this.holder = holderIn;
                    return true;
                }

                if (this.subSlots == null)
                {
                    this.subSlots = Lists.newArrayListWithCapacity(1);
                    this.subSlots.add(new Stitcher.Slot(this.originX, this.originY, width, height));
                    int widthIn = this.width - width;
                    int heightIn = this.height - height;

                    if (heightIn > 0 && widthIn > 0)
                    {
                        int fullHeightStripSize = Math.max(this.height, widthIn);
                        int fullWidthStripSize = Math.max(this.width, heightIn);

                        if (fullHeightStripSize >= fullWidthStripSize)
                        {
                            this.subSlots.add(new Stitcher.Slot(this.originX, this.originY + height, width, heightIn));
                            this.subSlots.add(new Stitcher.Slot(this.originX + width, this.originY, widthIn, this.height));
                        }
                        else
                        {
                            this.subSlots.add(new Stitcher.Slot(this.originX + width, this.originY, widthIn, height));
                            this.subSlots.add(new Stitcher.Slot(this.originX, this.originY + height, this.width, heightIn));
                        }
                    }
                    else if (widthIn == 0)
                    {
                        this.subSlots.add(new Stitcher.Slot(this.originX, this.originY + height, width, heightIn));
                    }
                    else if (heightIn == 0)
                    {
                        this.subSlots.add(new Stitcher.Slot(this.originX + width, this.originY, widthIn, height));
                    }
                }

                for (Stitcher.Slot stitcher$slot : this.subSlots)
                {
                    if (stitcher$slot.addSlot(holderIn))
                    {
                        return true;
                    }
                }

                return false;
            }
            else
            {
                return false;
            }
        }

        public void getAllStitchSlots(List<Stitcher.Slot> list)
        {
            if (this.holder != null)
            {
                list.add(this);
            }
            else if (this.subSlots != null)
            {
                for (Stitcher.Slot stitcher$slot : this.subSlots)
                {
                    stitcher$slot.getAllStitchSlots(list);
                }
            }
        }

        @Override
        public String toString()
        {
            return "Slot{originX="
                   + this.originX
                   + ", originY="
                   + this.originY
                   + ", width="
                   + this.width
                   + ", height="
                   + this.height
                   + ", texture="
                   + this.holder
                   + ", subSlots="
                   + this.subSlots
                   + '}';
        }
    }
}
