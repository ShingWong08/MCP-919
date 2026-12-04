package net.minecraft.util;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.Buffer;
import java.nio.IntBuffer;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.imageio.ImageIO;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.event.ClickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public class ScreenShotHelper
{
    private static final Logger logger = LogManager.getLogger();
    private static final DateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss");
    private static IntBuffer pixelBuffer;
    private static int[] pixelValues;

    public static IChatComponent saveScreenshot(File gameDirectory, int width, int height, Framebuffer buffer)
    {
        return saveScreenshot(gameDirectory, null, width, height, buffer);
    }

    public static IChatComponent saveScreenshot(File gameDirectory, String screenshotName, int width, int height, Framebuffer buffer)
    {
        try
        {
            File screenshotsDirectory = new File(gameDirectory, "screenshots");
            screenshotsDirectory.mkdir();

            if (OpenGlHelper.isFramebufferEnabled())
            {
                width = buffer.framebufferTextureWidth;
                height = buffer.framebufferTextureHeight;
            }

            int pixelCount = width * height;

            if (pixelBuffer == null || pixelBuffer.capacity() < pixelCount)
            {
                pixelBuffer = BufferUtils.createIntBuffer(pixelCount);
                pixelValues = new int[pixelCount];
            }

            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
            ((Buffer)pixelBuffer).clear();

            if (OpenGlHelper.isFramebufferEnabled())
            {
                GlStateManager.bindTexture(buffer.framebufferTexture);
                GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, pixelBuffer);
            }
            else
            {
                GL11.glReadPixels(0, 0, width, height, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, pixelBuffer);
            }

            pixelBuffer.get(pixelValues);
            TextureUtil.processPixelValues(pixelValues, width, height);
            BufferedImage bufferedImage = null;

            if (OpenGlHelper.isFramebufferEnabled())
            {
                bufferedImage = new BufferedImage(buffer.framebufferWidth, buffer.framebufferHeight, 1);
                int rowOffset = buffer.framebufferTextureHeight - buffer.framebufferHeight;

                for (int index = rowOffset; index < buffer.framebufferTextureHeight; index++)
                {
                    for (int column = 0; column < buffer.framebufferWidth; column++)
                    {
                        bufferedImage.setRGB(column, index - rowOffset, pixelValues[index * buffer.framebufferTextureWidth + column]);
                    }
                }
            }
            else
            {
                bufferedImage = new BufferedImage(width, height, 1);
                bufferedImage.setRGB(0, 0, width, height, pixelValues, 0, width);
            }

            File screenshotFile;

            if (screenshotName == null)
            {
                screenshotFile = getTimestampedPNGFileForDirectory(screenshotsDirectory);
            }
            else
            {
                screenshotFile = new File(screenshotsDirectory, screenshotName);
            }

            ImageIO.write(bufferedImage, "png", screenshotFile);
            IChatComponent chatComponent = new ChatComponentText(screenshotFile.getName());
            chatComponent.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, screenshotFile.getAbsolutePath()));
            chatComponent.getChatStyle().setUnderlined(true);
            return new ChatComponentTranslation("screenshot.success", chatComponent);
        }
        catch (Exception exception)
        {
            logger.warn("Couldn't save screenshot", exception);
            return new ChatComponentTranslation("screenshot.failure", exception.getMessage());
        }
    }

    private static File getTimestampedPNGFileForDirectory(File gameDirectory)
    {
        String string = dateFormat.format(new Date()).toString();
        int suffixNumber = 1;

        while (true)
        {
            File screenshotFile = new File(gameDirectory, string + (suffixNumber == 1 ? "" : "_" + suffixNumber) + ".png");

            if (!screenshotFile.exists())
            {
                return screenshotFile;
            }

            suffixNumber++;
        }
    }
}
