package net.minecraft.client.renderer.block.model;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import org.joml.Vector3f;

public class ItemModelGenerator
{
    public static final List<String> LAYERS = Lists.newArrayList("layer0", "layer1", "layer2", "layer3", "layer4");

    public ModelBlock makeItemModel(TextureMap textureMapIn, ModelBlock blockModel)
    {
        Map<String, String> map = Maps.newHashMap();
        List<BlockPart> list = Lists.newArrayList();

        for (int index = 0; index < LAYERS.size(); index++)
        {
            String textureName = LAYERS.get(index);

            if (!blockModel.isTexturePresent(textureName))
            {
                break;
            }

            String resourceName = blockModel.resolveTextureName(textureName);
            map.put(textureName, resourceName);
            TextureAtlasSprite atlasSprite = textureMapIn.getAtlasSprite(new ResourceLocation(resourceName).toString());
            list.addAll(this.getLayerParts(index, textureName, atlasSprite));
        }

        if (list.isEmpty())
        {
            return null;
        }

        map.put("particle", blockModel.isTexturePresent("particle") ? blockModel.resolveTextureName("particle") : map.get("layer0"));
        return new ModelBlock(list, map, false, false, blockModel.getAllTransforms());
    }

    private List<BlockPart> getLayerParts(int tintIndex, String textureIn, TextureAtlasSprite spriteIn)
    {
        Map<EnumFacing, BlockPartFace> map = Maps.newHashMap();
        map.put(EnumFacing.SOUTH, new BlockPartFace(null, tintIndex, textureIn, new BlockFaceUV(new float[] {0.0F, 0.0F, 16.0F, 16.0F}, 0)));
        map.put(EnumFacing.NORTH, new BlockPartFace(null, tintIndex, textureIn, new BlockFaceUV(new float[] {16.0F, 0.0F, 0.0F, 16.0F}, 0)));
        List<BlockPart> list = Lists.newArrayList();
        list.add(new BlockPart(new Vector3f(0.0F, 0.0F, 7.5F), new Vector3f(16.0F, 16.0F, 8.5F), map, null, true));
        list.addAll(this.getEdgeParts(spriteIn, textureIn, tintIndex));
        return list;
    }

    private List<BlockPart> getEdgeParts(TextureAtlasSprite spriteIn, String textureIn, int tintIndexIn)
    {
        float iconWidth = spriteIn.getIconWidth();
        float iconHeight = spriteIn.getIconHeight();
        List<BlockPart> list = Lists.newArrayList();

        for (ItemModelGenerator.Span itemmodelgenerator$span : this.getSpans(spriteIn))
        {
            float startX = 0.0F;
            float startY = 0.0F;
            float endX = 0.0F;
            float endY = 0.0F;
            float minU = 0.0F;
            float maxU = 0.0F;
            float minV = 0.0F;
            float maxV = 0.0F;
            float uScale = 0.0F;
            float vScale = 0.0F;
            float min = itemmodelgenerator$span.getMin();
            float max = itemmodelgenerator$span.getMax();
            float anchor = itemmodelgenerator$span.getAnchor();
            ItemModelGenerator.SpanFacing itemmodelgenerator$spanfacing = itemmodelgenerator$span.getFacing();

            switch (itemmodelgenerator$spanfacing)
            {
                case UP:
                    minU = min;
                    startX = min;
                    endX = maxU = max + 1.0F;
                    minV = anchor;
                    startY = anchor;
                    maxV = anchor;
                    endY = anchor;
                    uScale = 16.0F / iconWidth;
                    vScale = 16.0F / (iconHeight - 1.0F);
                    break;

                case DOWN:
                    maxV = anchor;
                    minV = anchor;
                    minU = min;
                    startX = min;
                    endX = maxU = max + 1.0F;
                    startY = anchor + 1.0F;
                    endY = anchor + 1.0F;
                    uScale = 16.0F / iconWidth;
                    vScale = 16.0F / (iconHeight - 1.0F);
                    break;

                case LEFT:
                    minU = anchor;
                    startX = anchor;
                    maxU = anchor;
                    endX = anchor;
                    maxV = min;
                    startY = min;
                    endY = minV = max + 1.0F;
                    uScale = 16.0F / (iconWidth - 1.0F);
                    vScale = 16.0F / iconHeight;
                    break;

                case RIGHT:
                    maxU = anchor;
                    minU = anchor;
                    startX = anchor + 1.0F;
                    endX = anchor + 1.0F;
                    maxV = min;
                    startY = min;
                    endY = minV = max + 1.0F;
                    uScale = 16.0F / (iconWidth - 1.0F);
                    vScale = 16.0F / iconHeight;
            }

            float pixelScaleX = 16.0F / iconWidth;
            float pixelScaleY = 16.0F / iconHeight;
            startX *= pixelScaleX;
            endX *= pixelScaleX;
            startY *= pixelScaleY;
            endY *= pixelScaleY;
            startY = 16.0F - startY;
            endY = 16.0F - endY;
            minU *= uScale;
            maxU *= uScale;
            minV *= vScale;
            maxV *= vScale;
            Map<EnumFacing, BlockPartFace> map = Maps.newHashMap();
            map.put(
                itemmodelgenerator$spanfacing.getFacing(), new BlockPartFace(null, tintIndexIn, textureIn, new BlockFaceUV(new float[] {minU, minV, maxU, maxV}, 0))
            );

            switch (itemmodelgenerator$spanfacing)
            {
                case UP:
                    list.add(new BlockPart(new Vector3f(startX, startY, 7.5F), new Vector3f(endX, startY, 8.5F), map, null, true));
                    break;

                case DOWN:
                    list.add(new BlockPart(new Vector3f(startX, endY, 7.5F), new Vector3f(endX, endY, 8.5F), map, null, true));
                    break;

                case LEFT:
                    list.add(new BlockPart(new Vector3f(startX, startY, 7.5F), new Vector3f(startX, endY, 8.5F), map, null, true));
                    break;

                case RIGHT:
                    list.add(new BlockPart(new Vector3f(endX, startY, 7.5F), new Vector3f(endX, endY, 8.5F), map, null, true));
            }
        }

        return list;
    }

    private List<ItemModelGenerator.Span> getSpans(TextureAtlasSprite spriteIn)
    {
        int iconWidth = spriteIn.getIconWidth();
        int iconHeight = spriteIn.getIconHeight();
        List<ItemModelGenerator.Span> list = Lists.newArrayList();

        for (int index = 0; index < spriteIn.getFrameCount(); index++)
        {
            int[] ints = spriteIn.getFrameTextureData(index)[0];

            for (int pixelY = 0; pixelY < iconHeight; pixelY++)
            {
                for (int pixelX = 0; pixelX < iconWidth; pixelX++)
                {
                    boolean isOpaque = !this.isTransparent(ints, pixelX, pixelY, iconWidth, iconHeight);
                    this.checkTransition(ItemModelGenerator.SpanFacing.UP, list, ints, pixelX, pixelY, iconWidth, iconHeight, isOpaque);
                    this.checkTransition(ItemModelGenerator.SpanFacing.DOWN, list, ints, pixelX, pixelY, iconWidth, iconHeight, isOpaque);
                    this.checkTransition(ItemModelGenerator.SpanFacing.LEFT, list, ints, pixelX, pixelY, iconWidth, iconHeight, isOpaque);
                    this.checkTransition(ItemModelGenerator.SpanFacing.RIGHT, list, ints, pixelX, pixelY, iconWidth, iconHeight, isOpaque);
                }
            }
        }

        return list;
    }

    private void checkTransition(
        ItemModelGenerator.SpanFacing spanFacing,
        List<ItemModelGenerator.Span> list,
        int[] ints,
        int pixelX,
        int pixelY,
        int imageWidth,
        int imageHeight,
        boolean isPixelOpaque
    )
    {
        boolean isEdge = this.isTransparent(
                           ints, pixelX + spanFacing.getXOffset(), pixelY + spanFacing.getYOffset(), imageWidth, imageHeight
                       )
                       && isPixelOpaque;

        if (isEdge)
        {
            this.createOrExpandSpan(list, spanFacing, pixelX, pixelY);
        }
    }

    private void createOrExpandSpan(List<ItemModelGenerator.Span> listSpansIn, ItemModelGenerator.SpanFacing spanFacingIn, int pixelX, int pixelY)
    {
        ItemModelGenerator.Span itemmodelgenerator$span = null;

        for (ItemModelGenerator.Span itemmodelgenerator$span1 : listSpansIn)
        {
            if (itemmodelgenerator$span1.getFacing() == spanFacingIn)
            {
                int anchorCoord = spanFacingIn.isHorizontal() ? pixelY : pixelX;

                if (itemmodelgenerator$span1.getAnchor() == anchorCoord)
                {
                    itemmodelgenerator$span = itemmodelgenerator$span1;
                    break;
                }
            }
        }

        int maxIn = spanFacingIn.isHorizontal() ? pixelY : pixelX;
        int minIn = spanFacingIn.isHorizontal() ? pixelX : pixelY;

        if (itemmodelgenerator$span == null)
        {
            listSpansIn.add(new ItemModelGenerator.Span(spanFacingIn, minIn, maxIn));
        }
        else
        {
            itemmodelgenerator$span.expand(minIn);
        }
    }

    private boolean isTransparent(int[] ints, int pixelX, int pixelY, int imageWidth, int imageHeight)
    {
        return pixelX >= 0 && pixelY >= 0 && pixelX < imageWidth && pixelY < imageHeight
               ? (ints[pixelY * imageWidth + pixelX] >> 24 & 0xFF) == 0
               : true;
    }

    static class Span
    {
        private final ItemModelGenerator.SpanFacing spanFacing;
        private int min;
        private int max;
        private final int anchor;

        public Span(ItemModelGenerator.SpanFacing spanFacingIn, int minIn, int maxIn)
        {
            this.spanFacing = spanFacingIn;
            this.min = minIn;
            this.max = minIn;
            this.anchor = maxIn;
        }

        public void expand(int posIn)
        {
            if (posIn < this.min)
            {
                this.min = posIn;
            }
            else if (posIn > this.max)
            {
                this.max = posIn;
            }
        }

        public ItemModelGenerator.SpanFacing getFacing()
        {
            return this.spanFacing;
        }

        public int getMin()
        {
            return this.min;
        }

        public int getMax()
        {
            return this.max;
        }

        public int getAnchor()
        {
            return this.anchor;
        }
    }

    enum SpanFacing
    {
        UP(EnumFacing.UP, 0, -1),
        DOWN(EnumFacing.DOWN, 0, 1),
        LEFT(EnumFacing.EAST, -1, 0),
        RIGHT(EnumFacing.WEST, 1, 0);

        private final EnumFacing facing;
        private final int xOffset;
        private final int yOffset;

        SpanFacing(EnumFacing facing, int xOffsetIn, int yOffsetIn)
        {
            this.facing = facing;
            this.xOffset = xOffsetIn;
            this.yOffset = yOffsetIn;
        }

        public EnumFacing getFacing()
        {
            return this.facing;
        }

        public int getXOffset()
        {
            return this.xOffset;
        }

        public int getYOffset()
        {
            return this.yOffset;
        }

        private boolean isHorizontal()
        {
            return this == DOWN || this == UP;
        }
    }
}
