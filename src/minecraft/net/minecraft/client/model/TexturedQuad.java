package net.minecraft.client.model;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.Vec3;

public class TexturedQuad
{
    public PositionTextureVertex[] vertexPositions;
    public int nVertices;
    private boolean invertNormal;

    public TexturedQuad(PositionTextureVertex[] vertices)
    {
        this.vertexPositions = vertices;
        this.nVertices = vertices.length;
    }

    public TexturedQuad(PositionTextureVertex[] vertices, int texcoordU1, int texcoordV1, int texcoordU2, int texcoordV2, float textureWidth, float textureHeight)
    {
        this(vertices);
        float insetU = 0.0F / textureWidth;
        float insetV = 0.0F / textureHeight;
        vertices[0] = vertices[0].setTexturePosition(texcoordU2 / textureWidth - insetU, texcoordV1 / textureHeight + insetV);
        vertices[1] = vertices[1].setTexturePosition(texcoordU1 / textureWidth + insetU, texcoordV1 / textureHeight + insetV);
        vertices[2] = vertices[2].setTexturePosition(texcoordU1 / textureWidth + insetU, texcoordV2 / textureHeight - insetV);
        vertices[3] = vertices[3].setTexturePosition(texcoordU2 / textureWidth - insetU, texcoordV2 / textureHeight - insetV);
    }

    public void flipFace()
    {
        PositionTextureVertex[] positionTextureVertexes = new PositionTextureVertex[this.vertexPositions.length];

        for (int index = 0; index < this.vertexPositions.length; index++)
        {
            positionTextureVertexes[index] = this.vertexPositions[this.vertexPositions.length - index - 1];
        }

        this.vertexPositions = positionTextureVertexes;
    }

    public void draw(WorldRenderer renderer, float scale)
    {
        Vec3 vec3 = this.vertexPositions[1].vector3D.subtractReverse(this.vertexPositions[0].vector3D);
        Vec3 vec31 = this.vertexPositions[1].vector3D.subtractReverse(this.vertexPositions[2].vector3D);
        Vec3 vec32 = vec31.crossProduct(vec3).normalize();
        float xCoord = (float)vec32.xCoord;
        float yCoord = (float)vec32.yCoord;
        float zCoord = (float)vec32.zCoord;

        if (this.invertNormal)
        {
            xCoord = -xCoord;
            yCoord = -yCoord;
            zCoord = -zCoord;
        }

        renderer.begin(7, DefaultVertexFormats.OLDMODEL_POSITION_TEX_NORMAL);

        for (int index = 0; index < 4; index++)
        {
            PositionTextureVertex positionTextureVertex = this.vertexPositions[index];
            renderer.pos(
                positionTextureVertex.vector3D.xCoord * scale,
                positionTextureVertex.vector3D.yCoord * scale,
                positionTextureVertex.vector3D.zCoord * scale
            )
            .tex(positionTextureVertex.texturePositionX, positionTextureVertex.texturePositionY)
            .normal(xCoord, yCoord, zCoord)
            .endVertex();
        }

        Tessellator.getInstance().draw();
    }
}
