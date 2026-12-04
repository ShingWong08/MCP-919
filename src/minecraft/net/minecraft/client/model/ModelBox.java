package net.minecraft.client.model;

import net.minecraft.client.renderer.WorldRenderer;

public class ModelBox
{
    private PositionTextureVertex[] vertexPositions;
    private TexturedQuad[] quadList;
    public final float posX1;
    public final float posY1;
    public final float posZ1;
    public final float posX2;
    public final float posY2;
    public final float posZ2;
    public String boxName;

    public ModelBox(
        ModelRenderer renderer,
        int texU,
        int texV,
        float x,
        float y,
        float z,
        int dx,
        int dy,
        int dz,
        float delta
    )
    {
        this(
            renderer,
            texU,
            texV,
            x,
            y,
            z,
            dx,
            dy,
            dz,
            delta,
            renderer.mirror
        );
    }

    public ModelBox(
        ModelRenderer renderer,
        int textureX,
        int textureY,
        float x,
        float y,
        float z,
        int dx,
        int dy,
        int dz,
        float delta,
        boolean mirror
    )
    {
        this.posX1 = x;
        this.posY1 = y;
        this.posZ1 = z;
        this.posX2 = x + dx;
        this.posY2 = y + dy;
        this.posZ2 = z + dz;
        this.vertexPositions = new PositionTextureVertex[8];
        this.quadList = new TexturedQuad[6];
        float maxX = x + dx;
        float maxY = y + dy;
        float maxZ = z + dz;
        x -= delta;
        y -= delta;
        z -= delta;
        maxX += delta;
        maxY += delta;
        maxZ += delta;

        if (mirror)
        {
            float originalMaxX = maxX;
            maxX = x;
            x = originalMaxX;
        }

        PositionTextureVertex positionTextureVertex = new PositionTextureVertex(x, y, z, 0.0F, 0.0F);
        PositionTextureVertex vertexMaxX = new PositionTextureVertex(maxX, y, z, 0.0F, 8.0F);
        PositionTextureVertex vertexMaxXY = new PositionTextureVertex(maxX, maxY, z, 8.0F, 8.0F);
        PositionTextureVertex vertexMaxY = new PositionTextureVertex(x, maxY, z, 8.0F, 0.0F);
        PositionTextureVertex vertexMaxZ = new PositionTextureVertex(x, y, maxZ, 0.0F, 0.0F);
        PositionTextureVertex vertexMaxXZ = new PositionTextureVertex(maxX, y, maxZ, 0.0F, 8.0F);
        PositionTextureVertex vertexMaxXYZ = new PositionTextureVertex(maxX, maxY, maxZ, 8.0F, 8.0F);
        PositionTextureVertex vertexMaxYZ = new PositionTextureVertex(x, maxY, maxZ, 8.0F, 0.0F);
        this.vertexPositions[0] = positionTextureVertex;
        this.vertexPositions[1] = vertexMaxX;
        this.vertexPositions[2] = vertexMaxXY;
        this.vertexPositions[3] = vertexMaxY;
        this.vertexPositions[4] = vertexMaxZ;
        this.vertexPositions[5] = vertexMaxXZ;
        this.vertexPositions[6] = vertexMaxXYZ;
        this.vertexPositions[7] = vertexMaxYZ;
        this.quadList[0] = new TexturedQuad(
            new PositionTextureVertex[] {vertexMaxXZ, vertexMaxX, vertexMaxXY, vertexMaxXYZ},
            textureX + dz + dx,
            textureY + dz,
            textureX + dz + dx + dz,
            textureY + dz + dy,
            renderer.textureWidth,
            renderer.textureHeight
        );
        this.quadList[1] = new TexturedQuad(
            new PositionTextureVertex[] {positionTextureVertex, vertexMaxZ, vertexMaxYZ, vertexMaxY},
            textureX,
            textureY + dz,
            textureX + dz,
            textureY + dz + dy,
            renderer.textureWidth,
            renderer.textureHeight
        );
        this.quadList[2] = new TexturedQuad(
            new PositionTextureVertex[] {vertexMaxXZ, vertexMaxZ, positionTextureVertex, vertexMaxX},
            textureX + dz,
            textureY,
            textureX + dz + dx,
            textureY + dz,
            renderer.textureWidth,
            renderer.textureHeight
        );
        this.quadList[3] = new TexturedQuad(
            new PositionTextureVertex[] {vertexMaxXY, vertexMaxY, vertexMaxYZ, vertexMaxXYZ},
            textureX + dz + dx,
            textureY + dz,
            textureX + dz + dx + dx,
            textureY,
            renderer.textureWidth,
            renderer.textureHeight
        );
        this.quadList[4] = new TexturedQuad(
            new PositionTextureVertex[] {vertexMaxX, positionTextureVertex, vertexMaxY, vertexMaxXY},
            textureX + dz,
            textureY + dz,
            textureX + dz + dx,
            textureY + dz + dy,
            renderer.textureWidth,
            renderer.textureHeight
        );
        this.quadList[5] = new TexturedQuad(
            new PositionTextureVertex[] {vertexMaxZ, vertexMaxXZ, vertexMaxXYZ, vertexMaxYZ},
            textureX + dz + dx + dz,
            textureY + dz,
            textureX + dz + dx + dz + dx,
            textureY + dz + dy,
            renderer.textureWidth,
            renderer.textureHeight
        );

        if (mirror)
        {
            for (int index = 0; index < this.quadList.length; index++)
            {
                this.quadList[index].flipFace();
            }
        }
    }

    public void render(WorldRenderer renderer, float scale)
    {
        for (int index = 0; index < this.quadList.length; index++)
        {
            this.quadList[index].draw(renderer, scale);
        }
    }

    public ModelBox setBoxName(String name)
    {
        this.boxName = name;
        return this;
    }
}
