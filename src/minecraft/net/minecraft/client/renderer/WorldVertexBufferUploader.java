package net.minecraft.client.renderer;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import org.lwjgl.opengl.GL11;

public class WorldVertexBufferUploader
{
    public void draw(WorldRenderer worldRenderer)
    {
        if (worldRenderer.getVertexCount() > 0)
        {
            VertexFormat vertexFormat = worldRenderer.getVertexFormat();
            int nextOffset = vertexFormat.getNextOffset();
            ByteBuffer byteBuffer = worldRenderer.getByteBuffer();
            List<VertexFormatElement> elements = vertexFormat.getElements();

            for (int index = 0; index < elements.size(); index++)
            {
                VertexFormatElement vertexFormatElement = elements.get(index);
                VertexFormatElement.EnumUsage vertexformatelement$enumusage = vertexFormatElement.getUsage();
                int glConstant = vertexFormatElement.getType().getGlConstant();
                int usageIndex = vertexFormatElement.getIndex();
                ((Buffer)byteBuffer).position(vertexFormat.getOffset(index));

                switch (vertexformatelement$enumusage)
                {
                    case POSITION:
                        GL11.glVertexPointer(vertexFormatElement.getElementCount(), glConstant, nextOffset, byteBuffer);
                        GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
                        break;

                    case UV:
                        OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit + usageIndex);
                        GL11.glTexCoordPointer(vertexFormatElement.getElementCount(), glConstant, nextOffset, byteBuffer);
                        GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
                        OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
                        break;

                    case COLOR:
                        GL11.glColorPointer(vertexFormatElement.getElementCount(), glConstant, nextOffset, byteBuffer);
                        GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
                        break;

                    case NORMAL:
                        GL11.glNormalPointer(glConstant, nextOffset, byteBuffer);
                        GL11.glEnableClientState(GL11.GL_NORMAL_ARRAY);
                }
            }

            GL11.glDrawArrays(worldRenderer.getDrawMode(), 0, worldRenderer.getVertexCount());
            int elementIndex = 0;

            for (int elementCount = elements.size(); elementIndex < elementCount; elementIndex++)
            {
                VertexFormatElement elementToDisable = elements.get(elementIndex);
                VertexFormatElement.EnumUsage vertexformatelement$enumusage1 = elementToDisable.getUsage();
                int cleanupUsageIndex = elementToDisable.getIndex();

                switch (vertexformatelement$enumusage1)
                {
                    case POSITION:
                        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
                        break;

                    case UV:
                        OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit + cleanupUsageIndex);
                        GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
                        OpenGlHelper.setClientActiveTexture(OpenGlHelper.defaultTexUnit);
                        break;

                    case COLOR:
                        GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
                        GlStateManager.resetColor();
                        break;

                    case NORMAL:
                        GL11.glDisableClientState(GL11.GL_NORMAL_ARRAY);
                }
            }
        }

        worldRenderer.reset();
    }
}
