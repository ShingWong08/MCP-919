package net.minecraft.client.renderer.block.model;

import net.minecraft.client.renderer.EnumFaceDirection;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelRotation;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3i;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class FaceBakery
{
    private static final float SCALE_ROTATION_22_5 = 1.0F / (float)Math.cos((float)(Math.PI / 8)) - 1.0F;
    private static final float SCALE_ROTATION_GENERAL = 1.0F / (float)Math.cos((float)(Math.PI / 4)) - 1.0F;

    public BakedQuad makeBakedQuad(
        Vector3f posFrom,
        Vector3f posTo,
        BlockPartFace face,
        TextureAtlasSprite sprite,
        EnumFacing facing,
        ModelRotation modelRotationIn,
        BlockPartRotation partRotation,
        boolean uvLocked,
        boolean shade
    )
    {
        int[] ints = this.makeQuadVertexData(
                         face, sprite, facing, this.getPositionsDiv16(posFrom, posTo), modelRotationIn, partRotation, uvLocked, shade
                     );
        EnumFacing quadFacing = getFacingFromVertexData(ints);

        if (uvLocked)
        {
            this.lockUv(ints, quadFacing, face.blockFaceUV, sprite);
        }

        if (partRotation == null)
        {
            this.applyFacing(ints, quadFacing);
        }

        return new BakedQuad(ints, face.tintIndex, quadFacing);
    }

    private int[] makeQuadVertexData(
        BlockPartFace partFace,
        TextureAtlasSprite sprite,
        EnumFacing facing,
        float[] floats,
        ModelRotation modelRotationIn,
        BlockPartRotation partRotation,
        boolean uvLocked,
        boolean shade
    )
    {
        int[] ints = new int[28];

        for (int index = 0; index < 4; index++)
        {
            this.fillVertexData(ints, index, facing, partFace, floats, sprite, modelRotationIn, partRotation, uvLocked, shade);
        }

        return ints;
    }

    private int getFaceShadeColor(EnumFacing facing)
    {
        float faceBrightness = this.getFaceBrightness(facing);
        int shadeLevel = MathHelper.clamp_int((int)(faceBrightness * 255.0F), 0, 255);
        return 0xFF000000 | shadeLevel << 16 | shadeLevel << 8 | shadeLevel;
    }

    private float getFaceBrightness(EnumFacing facing)
    {
        switch (facing)
        {
            case DOWN:
                return 0.5F;

            case UP:
                return 1.0F;

            case NORTH:
            case SOUTH:
                return 0.8F;

            case WEST:
            case EAST:
                return 0.6F;

            default:
                return 1.0F;
        }
    }

    private float[] getPositionsDiv16(Vector3f pos1, Vector3f pos2)
    {
        float[] floats = new float[EnumFacing.values().length];
        floats[EnumFaceDirection.Constants.WEST_INDEX] = pos1.x / 16.0F;
        floats[EnumFaceDirection.Constants.DOWN_INDEX] = pos1.y / 16.0F;
        floats[EnumFaceDirection.Constants.NORTH_INDEX] = pos1.z / 16.0F;
        floats[EnumFaceDirection.Constants.EAST_INDEX] = pos2.x / 16.0F;
        floats[EnumFaceDirection.Constants.UP_INDEX] = pos2.y / 16.0F;
        floats[EnumFaceDirection.Constants.SOUTH_INDEX] = pos2.z / 16.0F;
        return floats;
    }

    private void fillVertexData(
        int[] faceData,
        int vertexIndex,
        EnumFacing facing,
        BlockPartFace partFace,
        float[] floats,
        TextureAtlasSprite sprite,
        ModelRotation modelRotationIn,
        BlockPartRotation partRotation,
        boolean uvLocked,
        boolean shade
    )
    {
        EnumFacing rotatedFacing = modelRotationIn.rotateFace(facing);
        int shadeColor = shade ? this.getFaceShadeColor(rotatedFacing) : -1;
        EnumFaceDirection.VertexInformation enumfacedirection$vertexinformation = EnumFaceDirection.getFacing(facing).getVertexInformation(vertexIndex);
        Vector3f vector3f = new Vector3f(
            floats[enumfacedirection$vertexinformation.xIndex],
            floats[enumfacedirection$vertexinformation.yIndex],
            floats[enumfacedirection$vertexinformation.zIndex]
        );
        this.rotatePart(vector3f, partRotation);
        int storeIndex = this.rotateVertex(vector3f, facing, vertexIndex, modelRotationIn, uvLocked);
        this.storeVertexData(faceData, storeIndex, vertexIndex, vector3f, shadeColor, sprite, partFace.blockFaceUV);
    }

    private void storeVertexData(
        int[] faceData, int storeIndex, int vertexIndex, Vector3f position, int shadeColor, TextureAtlasSprite sprite, BlockFaceUV faceUV
    )
    {
        int dataOffset = storeIndex * 7;
        faceData[dataOffset] = Float.floatToRawIntBits(position.x);
        faceData[dataOffset + 1] = Float.floatToRawIntBits(position.y);
        faceData[dataOffset + 2] = Float.floatToRawIntBits(position.z);
        faceData[dataOffset + 3] = shadeColor;
        faceData[dataOffset + 4] = Float.floatToRawIntBits(sprite.getInterpolatedU(faceUV.getVertexU(vertexIndex)));
        faceData[dataOffset + 4 + 1] = Float.floatToRawIntBits(sprite.getInterpolatedV(faceUV.getVertexV(vertexIndex)));
    }

    private void rotatePart(Vector3f vector3f2, BlockPartRotation partRotation)
    {
        if (partRotation != null)
        {
            Matrix4f matrixIdentity = this.getMatrixIdentity();
            Vector3f vector3f = new Vector3f(0.0F, 0.0F, 0.0F);

            switch (partRotation.axis)
            {
                case X:
                    matrixIdentity.rotateX(partRotation.angle * (float)(Math.PI / 180.0));
                    vector3f.set(0.0F, 1.0F, 1.0F);
                    break;

                case Y:
                    matrixIdentity.rotateY(partRotation.angle * (float)(Math.PI / 180.0));
                    vector3f.set(1.0F, 0.0F, 1.0F);
                    break;

                case Z:
                    matrixIdentity.rotateZ(partRotation.angle * (float)(Math.PI / 180.0));
                    vector3f.set(1.0F, 1.0F, 0.0F);
            }

            if (partRotation.rescale)
            {
                if (Math.abs(partRotation.angle) == 22.5F)
                {
                    vector3f.mul(SCALE_ROTATION_22_5);
                }
                else
                {
                    vector3f.mul(SCALE_ROTATION_GENERAL);
                }

                vector3f.add(1.0F, 1.0F, 1.0F);
            }
            else
            {
                vector3f.set(1.0F, 1.0F, 1.0F);
            }

            this.rotateScale(vector3f2, new Vector3f(partRotation.origin), matrixIdentity, vector3f);
        }
    }

    public int rotateVertex(Vector3f position, EnumFacing facing, int vertexIndex, ModelRotation modelRotationIn, boolean uvLocked)
    {
        if (modelRotationIn == ModelRotation.X0_Y0)
        {
            return vertexIndex;
        }

        this.rotateScale(position, new Vector3f(0.5F, 0.5F, 0.5F), modelRotationIn.getMatrix4d(), new Vector3f(1.0F, 1.0F, 1.0F));
        return modelRotationIn.rotateVertex(facing, vertexIndex);
    }

    private void rotateScale(Vector3f position, Vector3f rotationOrigin, Matrix4f rotationMatrix, Vector3f scale)
    {
        Vector4f vector4f = new Vector4f(position.x - rotationOrigin.x, position.y - rotationOrigin.y, position.z - rotationOrigin.z, 1.0F);
        rotationMatrix.transform(vector4f);
        vector4f.x = vector4f.x * scale.x;
        vector4f.y = vector4f.y * scale.y;
        vector4f.z = vector4f.z * scale.z;
        position.set(vector4f.x + rotationOrigin.x, vector4f.y + rotationOrigin.y, vector4f.z + rotationOrigin.z);
    }

    private Matrix4f getMatrixIdentity()
    {
        return new Matrix4f();
    }

    public static EnumFacing getFacingFromVertexData(int[] faceData)
    {
        Vector3f vector3f = new Vector3f(Float.intBitsToFloat(faceData[0]), Float.intBitsToFloat(faceData[1]), Float.intBitsToFloat(faceData[2]));
        Vector3f vector3f1 = new Vector3f(Float.intBitsToFloat(faceData[7]), Float.intBitsToFloat(faceData[8]), Float.intBitsToFloat(faceData[9]));
        Vector3f vector3f2 = new Vector3f(Float.intBitsToFloat(faceData[14]), Float.intBitsToFloat(faceData[15]), Float.intBitsToFloat(faceData[16]));
        Vector3f vector3f3 = new Vector3f();
        Vector3f vector3f4 = new Vector3f();
        Vector3f vector3f5 = new Vector3f();
        vector3f.sub(vector3f1, vector3f3);
        vector3f2.sub(vector3f1, vector3f4);
        vector3f4.cross(vector3f3, vector3f5);
        float normalLength = (float)Math.sqrt(vector3f5.x * vector3f5.x + vector3f5.y * vector3f5.y + vector3f5.z * vector3f5.z);
        vector3f5.x /= normalLength;
        vector3f5.y /= normalLength;
        vector3f5.z /= normalLength;
        EnumFacing facing = null;
        float bestDot = 0.0F;

        for (EnumFacing candidateFacing : EnumFacing.values())
        {
            Vec3i directionVec = candidateFacing.getDirectionVec();
            Vector3f vector3f6 = new Vector3f(directionVec.getX(), directionVec.getY(), directionVec.getZ());
            float dotProduct = vector3f5.dot(vector3f6);

            if (dotProduct >= 0.0F && dotProduct > bestDot)
            {
                bestDot = dotProduct;
                facing = candidateFacing;
            }
        }

        return facing == null ? EnumFacing.UP : facing;
    }

    public void lockUv(int[] ints, EnumFacing facing, BlockFaceUV blockFaceUV, TextureAtlasSprite textureAtlasSprite)
    {
        for (int index = 0; index < 4; index++)
        {
            this.lockVertexUv(index, ints, facing, blockFaceUV, textureAtlasSprite);
        }
    }

    private void applyFacing(int[] vertexData, EnumFacing directionIn)
    {
        int[] ints = new int[vertexData.length];
        System.arraycopy(vertexData, 0, ints, 0, vertexData.length);
        float[] floats = new float[EnumFacing.values().length];
        floats[EnumFaceDirection.Constants.WEST_INDEX] = 999.0F;
        floats[EnumFaceDirection.Constants.DOWN_INDEX] = 999.0F;
        floats[EnumFaceDirection.Constants.NORTH_INDEX] = 999.0F;
        floats[EnumFaceDirection.Constants.EAST_INDEX] = -999.0F;
        floats[EnumFaceDirection.Constants.UP_INDEX] = -999.0F;
        floats[EnumFaceDirection.Constants.SOUTH_INDEX] = -999.0F;

        for (int index = 0; index < 4; index++)
        {
            int vertexOffset = 7 * index;
            float vertexX = Float.intBitsToFloat(ints[vertexOffset]);
            float vertexY = Float.intBitsToFloat(ints[vertexOffset + 1]);
            float vertexZ = Float.intBitsToFloat(ints[vertexOffset + 2]);

            if (vertexX < floats[EnumFaceDirection.Constants.WEST_INDEX])
            {
                floats[EnumFaceDirection.Constants.WEST_INDEX] = vertexX;
            }

            if (vertexY < floats[EnumFaceDirection.Constants.DOWN_INDEX])
            {
                floats[EnumFaceDirection.Constants.DOWN_INDEX] = vertexY;
            }

            if (vertexZ < floats[EnumFaceDirection.Constants.NORTH_INDEX])
            {
                floats[EnumFaceDirection.Constants.NORTH_INDEX] = vertexZ;
            }

            if (vertexX > floats[EnumFaceDirection.Constants.EAST_INDEX])
            {
                floats[EnumFaceDirection.Constants.EAST_INDEX] = vertexX;
            }

            if (vertexY > floats[EnumFaceDirection.Constants.UP_INDEX])
            {
                floats[EnumFaceDirection.Constants.UP_INDEX] = vertexY;
            }

            if (vertexZ > floats[EnumFaceDirection.Constants.SOUTH_INDEX])
            {
                floats[EnumFaceDirection.Constants.SOUTH_INDEX] = vertexZ;
            }
        }

        EnumFaceDirection facing = EnumFaceDirection.getFacing(directionIn);

        for (int vertexIndex = 0; vertexIndex < 4; vertexIndex++)
        {
            int targetOffset = 7 * vertexIndex;
            EnumFaceDirection.VertexInformation enumfacedirection$vertexinformation = facing.getVertexInformation(vertexIndex);
            float targetX = floats[enumfacedirection$vertexinformation.xIndex];
            float targetY = floats[enumfacedirection$vertexinformation.yIndex];
            float targetZ = floats[enumfacedirection$vertexinformation.zIndex];
            vertexData[targetOffset] = Float.floatToRawIntBits(targetX);
            vertexData[targetOffset + 1] = Float.floatToRawIntBits(targetY);
            vertexData[targetOffset + 2] = Float.floatToRawIntBits(targetZ);

            for (int sourceVertex = 0; sourceVertex < 4; sourceVertex++)
            {
                int sourceOffset = 7 * sourceVertex;
                float sourceX = Float.intBitsToFloat(ints[sourceOffset]);
                float sourceY = Float.intBitsToFloat(ints[sourceOffset + 1]);
                float sourceZ = Float.intBitsToFloat(ints[sourceOffset + 2]);

                if (MathHelper.epsilonEquals(targetX, sourceX) && MathHelper.epsilonEquals(targetY, sourceY) && MathHelper.epsilonEquals(targetZ, sourceZ))
                {
                    vertexData[targetOffset + 4] = ints[sourceOffset + 4];
                    vertexData[targetOffset + 4 + 1] = ints[sourceOffset + 4 + 1];
                }
            }
        }
    }

    private void lockVertexUv(int indexIn, int[] ints, EnumFacing facing, BlockFaceUV blockFaceUV, TextureAtlasSprite textureAtlasSprite)
    {
        int vertexOffset = 7 * indexIn;
        float posX = Float.intBitsToFloat(ints[vertexOffset]);
        float posY = Float.intBitsToFloat(ints[vertexOffset + 1]);
        float posZ = Float.intBitsToFloat(ints[vertexOffset + 2]);

        if (posX < -0.1F || posX >= 1.1F)
        {
            posX -= MathHelper.floor_float(posX);
        }

        if (posY < -0.1F || posY >= 1.1F)
        {
            posY -= MathHelper.floor_float(posY);
        }

        if (posZ < -0.1F || posZ >= 1.1F)
        {
            posZ -= MathHelper.floor_float(posZ);
        }

        float textureU = 0.0F;
        float textureV = 0.0F;

        switch (facing)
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

        int rotatedOffset = blockFaceUV.getVertexRotatedRev(indexIn) * 7;
        ints[rotatedOffset + 4] = Float.floatToRawIntBits(textureAtlasSprite.getInterpolatedU(textureU));
        ints[rotatedOffset + 4 + 1] = Float.floatToRawIntBits(textureAtlasSprite.getInterpolatedV(textureV));
    }
}
