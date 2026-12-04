package net.minecraft.client.gui;

import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.ClientBrandRetriever;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.FrameTimer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.client.platform.Display;
import org.lwjgl.opengl.GL11;

public class GuiOverlayDebug extends Gui
{
    private final Minecraft mc;
    private final FontRenderer fontRenderer;

    public GuiOverlayDebug(Minecraft mc)
    {
        this.mc = mc;
        this.fontRenderer = mc.fontRendererObj;
    }

    public void renderDebugInfo(ScaledResolution scaledResolutionIn)
    {
        this.mc.mcProfiler.startSection("debug");
        GlStateManager.pushMatrix();
        this.renderDebugInfoLeft();
        this.renderDebugInfoRight(scaledResolutionIn);
        GlStateManager.popMatrix();

        if (this.mc.gameSettings.showLagometer)
        {
            this.renderLagometer();
        }

        this.mc.mcProfiler.endSection();
    }

    private boolean isReducedDebug()
    {
        return this.mc.thePlayer.hasReducedDebug() || this.mc.gameSettings.reducedDebugInfo;
    }

    protected void renderDebugInfoLeft()
    {
        List<String> list = this.call();

        for (int index = 0; index < list.size(); index++)
        {
            String text = list.get(index);

            if (!Strings.isNullOrEmpty(text))
            {
                int fontHeight = this.fontRenderer.FONT_HEIGHT;
                int stringWidth = this.fontRenderer.getStringWidth(text);
                int leftMargin = 2;
                int y = 2 + fontHeight * index;
                drawRect(1, y - 1, 2 + stringWidth + 1, y + fontHeight - 1, -1873784752);
                this.fontRenderer.drawString(text, 2, y, 14737632);
            }
        }
    }

    protected void renderDebugInfoRight(ScaledResolution scaledRes)
    {
        List<String> debugInfoRight = this.getDebugInfoRight();

        for (int index = 0; index < debugInfoRight.size(); index++)
        {
            String text = debugInfoRight.get(index);

            if (!Strings.isNullOrEmpty(text))
            {
                int fontHeight = this.fontRenderer.FONT_HEIGHT;
                int stringWidth = this.fontRenderer.getStringWidth(text);
                int x = scaledRes.getScaledWidth() - 2 - stringWidth;
                int y = 2 + fontHeight * index;
                drawRect(x - 1, y - 1, x + stringWidth + 1, y + fontHeight - 1, -1873784752);
                this.fontRenderer.drawString(text, x, y, 14737632);
            }
        }
    }

    protected List<String> call()
    {
        BlockPos blockPos = new BlockPos(
            this.mc.getRenderViewEntity().posX,
            this.mc.getRenderViewEntity().getEntityBoundingBox().minY,
            this.mc.getRenderViewEntity().posZ
        );

        if (this.isReducedDebug())
        {
            return Lists.newArrayList(
                       "Minecraft 1.8.9 (" + this.mc.getVersion() + "/" + ClientBrandRetriever.getClientModName() + ")",
                       this.mc.debug,
                       this.mc.renderGlobal.getDebugInfoRenders(),
                       this.mc.renderGlobal.getDebugInfoEntities(),
                       "P: " + this.mc.effectRenderer.getStatistics() + ". T: " + this.mc.theWorld.getDebugLoadedEntities(),
                       this.mc.theWorld.getProviderName(),
                       "",
                       String.format("Chunk-relative: %d %d %d", blockPos.getX() & 15, blockPos.getY() & 15, blockPos.getZ() & 15)
                   );
        }

        Entity renderViewEntity = this.mc.getRenderViewEntity();
        EnumFacing horizontalFacing = renderViewEntity.getHorizontalFacing();
        String string = "Invalid";

        switch (horizontalFacing)
        {
            case NORTH:
                string = "Towards negative Z";
                break;

            case SOUTH:
                string = "Towards positive Z";
                break;

            case WEST:
                string = "Towards negative X";
                break;

            case EAST:
                string = "Towards positive X";
        }

        List<String> list = Lists.newArrayList(
                                "Minecraft 1.8.9 (" + this.mc.getVersion() + "/" + ClientBrandRetriever.getClientModName() + ")",
                                this.mc.debug,
                                this.mc.renderGlobal.getDebugInfoRenders(),
                                this.mc.renderGlobal.getDebugInfoEntities(),
                                "P: " + this.mc.effectRenderer.getStatistics() + ". T: " + this.mc.theWorld.getDebugLoadedEntities(),
                                this.mc.theWorld.getProviderName(),
                                "",
                                String.format(
                                    "XYZ: %.3f / %.5f / %.3f",
                                    this.mc.getRenderViewEntity().posX,
                                    this.mc.getRenderViewEntity().getEntityBoundingBox().minY,
                                    this.mc.getRenderViewEntity().posZ
                                ),
                                String.format("Block: %d %d %d", blockPos.getX(), blockPos.getY(), blockPos.getZ()),
                                String.format(
                                    "Chunk: %d %d %d in %d %d %d",
                                    blockPos.getX() & 15,
                                    blockPos.getY() & 15,
                                    blockPos.getZ() & 15,
                                    blockPos.getX() >> 4,
                                    blockPos.getY() >> 4,
                                    blockPos.getZ() >> 4
                                ),
                                String.format(
                                    "Facing: %s (%s) (%.1f / %.1f)", horizontalFacing, string, MathHelper.wrapAngleTo180_float(renderViewEntity.rotationYaw), MathHelper.wrapAngleTo180_float(renderViewEntity.rotationPitch)
                                )
                            );

        if (this.mc.theWorld != null && this.mc.theWorld.isBlockLoaded(blockPos))
        {
            Chunk chunk = this.mc.theWorld.getChunkFromBlockCoords(blockPos);
            list.add("Biome: " + chunk.getBiome(blockPos, this.mc.theWorld.getWorldChunkManager()).biomeName);
            list.add(
                "Light: "
                + chunk.getLightSubtracted(blockPos, 0)
                + " ("
                + chunk.getLightFor(EnumSkyBlock.SKY, blockPos)
                + " sky, "
                + chunk.getLightFor(EnumSkyBlock.BLOCK, blockPos)
                + " block)"
            );
            DifficultyInstance difficulty = this.mc.theWorld.getDifficultyForLocation(blockPos);

            if (this.mc.isIntegratedServerRunning() && this.mc.getIntegratedServer() != null)
            {
                EntityPlayerMP player = this.mc
                                                .getIntegratedServer()
                                                .getConfigurationManager()
                                                .getPlayerByUUID(this.mc.thePlayer.getUniqueID());

                if (player != null)
                {
                    difficulty = player.worldObj.getDifficultyForLocation(new BlockPos(player));
                }
            }

            list.add(
                String.format("Local Difficulty: %.2f (Day %d)", difficulty.getAdditionalDifficulty(), this.mc.theWorld.getWorldTime() / 24000L)
            );
        }

        if (this.mc.entityRenderer != null && this.mc.entityRenderer.isShaderActive())
        {
            list.add("Shader: " + this.mc.entityRenderer.getShaderGroup().getShaderGroupName());
        }

        if (this.mc.objectMouseOver != null
                && this.mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && this.mc.objectMouseOver.getBlockPos() != null)
        {
            BlockPos targetBlockPos = this.mc.objectMouseOver.getBlockPos();
            list.add(String.format("Looking at: %d %d %d", targetBlockPos.getX(), targetBlockPos.getY(), targetBlockPos.getZ()));
        }

        return list;
    }

    protected List<String> getDebugInfoRight()
    {
        long bytes = Runtime.getRuntime().maxMemory();
        long totalMemory = Runtime.getRuntime().totalMemory();
        long freeMemory = Runtime.getRuntime().freeMemory();
        long usedMemory = totalMemory - freeMemory;
        List<String> list = Lists.newArrayList(
                                String.format("Java: %s %dbit", System.getProperty("java.version"), this.mc.isJava64bit() ? 64 : 32),
                                String.format("Mem: % 2d%% %03d/%03dMB", usedMemory * 100L / bytes, bytesToMb(usedMemory), bytesToMb(bytes)),
                                String.format("Allocated: % 2d%% %03dMB", totalMemory * 100L / bytes, bytesToMb(totalMemory)),
                                "",
                                String.format("CPU: %s", OpenGlHelper.getCpu()),
                                "",
                                String.format("Display: %dx%d (%s)", Display.getWidth(), Display.getHeight(), GL11.glGetString(GL11.GL_VENDOR)),
                                GL11.glGetString(GL11.GL_RENDERER),
                                GL11.glGetString(GL11.GL_VERSION)
                            );

        if (this.isReducedDebug())
        {
            return list;
        }

        if (this.mc.objectMouseOver != null
                && this.mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && this.mc.objectMouseOver.getBlockPos() != null)
        {
            BlockPos blockPos = this.mc.objectMouseOver.getBlockPos();
            IBlockState blockState = this.mc.theWorld.getBlockState(blockPos);

            if (this.mc.theWorld.getWorldType() != WorldType.DEBUG_WORLD)
            {
                blockState = blockState.getBlock().getActualState(blockState, this.mc.theWorld, blockPos);
            }

            list.add("");
            list.add(String.valueOf(Block.blockRegistry.getNameForObject(blockState.getBlock())));

            for (Entry<IProperty, Comparable> entry : blockState.getProperties().entrySet())
            {
                String string = entry.getValue().toString();

                if (entry.getValue() == Boolean.TRUE)
                {
                    string = EnumChatFormatting.GREEN + string;
                }
                else if (entry.getValue() == Boolean.FALSE)
                {
                    string = EnumChatFormatting.RED + string;
                }

                list.add(entry.getKey().getName() + ": " + string);
            }
        }

        return list;
    }

    private void renderLagometer()
    {
        GlStateManager.disableDepth();
        FrameTimer frameTimer = this.mc.getFrameTimer();
        int lastIndex = frameTimer.getLastIndex();
        int index = frameTimer.getIndex();
        long[] frames = frameTimer.getFrames();
        ScaledResolution scaledResolution = new ScaledResolution(this.mc);
        int frameIndex = lastIndex;
        int x = 0;
        drawRect(0, scaledResolution.getScaledHeight() - 60, 240, scaledResolution.getScaledHeight(), -1873784752);

        while (frameIndex != index)
        {
            int lagometerValue = frameTimer.getLagometerValue(frames[frameIndex], 30);
            int frameColor = this.getFrameColor(MathHelper.clamp_int(lagometerValue, 0, 60), 0, 30, 60);
            this.drawVerticalLine(x, scaledResolution.getScaledHeight(), scaledResolution.getScaledHeight() - lagometerValue, frameColor);
            x++;
            frameIndex = frameTimer.parseIndex(frameIndex + 1);
        }

        drawRect(1, scaledResolution.getScaledHeight() - 30 + 1, 14, scaledResolution.getScaledHeight() - 30 + 10, -1873784752);
        this.fontRenderer.drawString("60", 2, scaledResolution.getScaledHeight() - 30 + 2, 14737632);
        this.drawHorizontalLine(0, 239, scaledResolution.getScaledHeight() - 30, -1);
        drawRect(1, scaledResolution.getScaledHeight() - 60 + 1, 14, scaledResolution.getScaledHeight() - 60 + 10, -1873784752);
        this.fontRenderer.drawString("30", 2, scaledResolution.getScaledHeight() - 60 + 2, 14737632);
        this.drawHorizontalLine(0, 239, scaledResolution.getScaledHeight() - 60, -1);
        this.drawHorizontalLine(0, 239, scaledResolution.getScaledHeight() - 1, -1);
        this.drawVerticalLine(0, scaledResolution.getScaledHeight() - 60, scaledResolution.getScaledHeight(), -1);
        this.drawVerticalLine(239, scaledResolution.getScaledHeight() - 60, scaledResolution.getScaledHeight(), -1);

        if (this.mc.gameSettings.limitFramerate <= 120)
        {
            this.drawHorizontalLine(0, 239, scaledResolution.getScaledHeight() - 60 + this.mc.gameSettings.limitFramerate / 2, -16711681);
        }

        GlStateManager.enableDepth();
    }

    private int getFrameColor(int height, int heightMin, int heightMid, int heightMax)
    {
        return height < heightMid
               ? this.blendColors(-16711936, -256, (float)height / heightMid)
               : this.blendColors(-256, -65536, (float)(height - heightMid) / (heightMax - heightMid));
    }

    private int blendColors(int col1, int col2, float factor)
    {
        int startAlpha = col1 >> 24 & 0xFF;
        int startRed = col1 >> 16 & 0xFF;
        int startGreen = col1 >> 8 & 0xFF;
        int startBlue = col1 & 0xFF;
        int endAlpha = col2 >> 24 & 0xFF;
        int endRed = col2 >> 16 & 0xFF;
        int endGreen = col2 >> 8 & 0xFF;
        int endBlue = col2 & 0xFF;
        int blendedAlpha = MathHelper.clamp_int((int)(startAlpha + (endAlpha - startAlpha) * factor), 0, 255);
        int blendedRed = MathHelper.clamp_int((int)(startRed + (endRed - startRed) * factor), 0, 255);
        int blendedGreen = MathHelper.clamp_int((int)(startGreen + (endGreen - startGreen) * factor), 0, 255);
        int blendedBlue = MathHelper.clamp_int((int)(startBlue + (endBlue - startBlue) * factor), 0, 255);
        return blendedAlpha << 24 | blendedRed << 16 | blendedGreen << 8 | blendedBlue;
    }

    private static long bytesToMb(long bytes)
    {
        return bytes / 1024L / 1024L;
    }
}
