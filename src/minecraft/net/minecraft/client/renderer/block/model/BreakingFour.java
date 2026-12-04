package net.minecraft.client.renderer.block.model;

import java.util.Arrays;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public class BreakingFour extends BakedQuad
{
    private final TextureAtlasSprite texture;

    public BreakingFour(BakedQuad quad, TextureAtlasSprite textureIn)
    {
        super(
            Arrays.copyOf(quad.getVertexData(), quad.getVertexData().length),
            quad.tintIndex,
            FaceBakery.getFacingFromVertexData(quad.getVertexData())
        );
        this.texture = textureIn;
        this.remapQuad();
    }

    private void remapQuad()
    {
        for (int index = 0; index < 4; index++)
        {
            this.remapVert(index);
        }
    }

    private void remapVert(int vertex)
    {
        int vertexOffset = 7 * vertex;
        float posX = Float.intBitsToFloat(this.vertexData[vertexOffset]);
        float posY = Float.intBitsToFloat(this.vertexData[vertexOffset + 1]);
        float posZ = Float.intBitsToFloat(this.vertexData[vertexOffset + 2]);
        float textureU = 0.0F;
        float textureV = 0.0F;

        switch (this.face)
        {
            case DOWN:
                textureU = posX * 16.0F;
                textureV = (1.0F - posZ) * 16.0F;
                break;

            case UP:
                textureU = posX * 16.0F;
                textureV = posZ * 16.0F;
                break;

            case NORTH:
                textureU = (1.0F - posX) * 16.0F;
                textureV = (1.0F - posY) * 16.0F;
                break;

            case SOUTH:
                textureU = posX * 16.0F;
                textureV = (1.0F - posY) * 16.0F;
                break;

            case WEST:
                textureU = posZ * 16.0F;
                textureV = (1.0F - posY) * 16.0F;
                break;

            case EAST:
                textureU = (1.0F - posZ) * 16.0F;
                textureV = (1.0F - posY) * 16.0F;
        }

        this.vertexData[vertexOffset + 4] = Float.floatToRawIntBits(this.texture.getInterpolatedU(textureU));
        this.vertexData[vertexOffset + 4 + 1] = Float.floatToRawIntBits(this.texture.getInterpolatedV(textureV));
    }
}
