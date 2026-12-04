package net.minecraft.client.particle;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

public class EffectRenderer
{
    private static final ResourceLocation particleTextures = new ResourceLocation("textures/particle/particles.png");
    protected World worldObj;
    private List<EntityFX>[][] fxLayers = new List[4][];
    private List<EntityParticleEmitter> particleEmitters = Lists.newArrayList();
    private TextureManager renderer;
    private Random rand = new Random();
    private Map<Integer, IParticleFactory> particleTypes = Maps.newHashMap();

    public EffectRenderer(World worldIn, TextureManager rendererIn)
    {
        this.worldObj = worldIn;
        this.renderer = rendererIn;

        for (int index = 0; index < 4; index++)
        {
            this.fxLayers[index] = new List[2];

            for (int alphaLayer = 0; alphaLayer < 2; alphaLayer++)
            {
                this.fxLayers[index][alphaLayer] = Lists.newArrayList();
            }
        }

        this.registerVanillaParticles();
    }

    private void registerVanillaParticles()
    {
        this.registerParticle(EnumParticleTypes.EXPLOSION_NORMAL.getParticleID(), new EntityExplodeFX.Factory());
        this.registerParticle(EnumParticleTypes.WATER_BUBBLE.getParticleID(), new EntityBubbleFX.Factory());
        this.registerParticle(EnumParticleTypes.WATER_SPLASH.getParticleID(), new EntitySplashFX.Factory());
        this.registerParticle(EnumParticleTypes.WATER_WAKE.getParticleID(), new EntityFishWakeFX.Factory());
        this.registerParticle(EnumParticleTypes.WATER_DROP.getParticleID(), new EntityRainFX.Factory());
        this.registerParticle(EnumParticleTypes.SUSPENDED.getParticleID(), new EntitySuspendFX.Factory());
        this.registerParticle(EnumParticleTypes.SUSPENDED_DEPTH.getParticleID(), new EntityAuraFX.Factory());
        this.registerParticle(EnumParticleTypes.CRIT.getParticleID(), new EntityCrit2FX.Factory());
        this.registerParticle(EnumParticleTypes.CRIT_MAGIC.getParticleID(), new EntityCrit2FX.MagicFactory());
        this.registerParticle(EnumParticleTypes.SMOKE_NORMAL.getParticleID(), new EntitySmokeFX.Factory());
        this.registerParticle(EnumParticleTypes.SMOKE_LARGE.getParticleID(), new EntityCritFX.Factory());
        this.registerParticle(EnumParticleTypes.SPELL.getParticleID(), new EntitySpellParticleFX.Factory());
        this.registerParticle(EnumParticleTypes.SPELL_INSTANT.getParticleID(), new EntitySpellParticleFX.InstantFactory());
        this.registerParticle(EnumParticleTypes.SPELL_MOB.getParticleID(), new EntitySpellParticleFX.MobFactory());
        this.registerParticle(EnumParticleTypes.SPELL_MOB_AMBIENT.getParticleID(), new EntitySpellParticleFX.AmbientMobFactory());
        this.registerParticle(EnumParticleTypes.SPELL_WITCH.getParticleID(), new EntitySpellParticleFX.WitchFactory());
        this.registerParticle(EnumParticleTypes.DRIP_WATER.getParticleID(), new EntityDropParticleFX.WaterFactory());
        this.registerParticle(EnumParticleTypes.DRIP_LAVA.getParticleID(), new EntityDropParticleFX.LavaFactory());
        this.registerParticle(EnumParticleTypes.VILLAGER_ANGRY.getParticleID(), new EntityHeartFX.AngryVillagerFactory());
        this.registerParticle(EnumParticleTypes.VILLAGER_HAPPY.getParticleID(), new EntityAuraFX.HappyVillagerFactory());
        this.registerParticle(EnumParticleTypes.TOWN_AURA.getParticleID(), new EntityAuraFX.Factory());
        this.registerParticle(EnumParticleTypes.NOTE.getParticleID(), new EntityNoteFX.Factory());
        this.registerParticle(EnumParticleTypes.PORTAL.getParticleID(), new EntityPortalFX.Factory());
        this.registerParticle(EnumParticleTypes.ENCHANTMENT_TABLE.getParticleID(), new EntityEnchantmentTableParticleFX.EnchantmentTable());
        this.registerParticle(EnumParticleTypes.FLAME.getParticleID(), new EntityFlameFX.Factory());
        this.registerParticle(EnumParticleTypes.LAVA.getParticleID(), new EntityLavaFX.Factory());
        this.registerParticle(EnumParticleTypes.FOOTSTEP.getParticleID(), new EntityFootStepFX.Factory());
        this.registerParticle(EnumParticleTypes.CLOUD.getParticleID(), new EntityCloudFX.Factory());
        this.registerParticle(EnumParticleTypes.REDSTONE.getParticleID(), new EntityReddustFX.Factory());
        this.registerParticle(EnumParticleTypes.SNOWBALL.getParticleID(), new EntityBreakingFX.SnowballFactory());
        this.registerParticle(EnumParticleTypes.SNOW_SHOVEL.getParticleID(), new EntitySnowShovelFX.Factory());
        this.registerParticle(EnumParticleTypes.SLIME.getParticleID(), new EntityBreakingFX.SlimeFactory());
        this.registerParticle(EnumParticleTypes.HEART.getParticleID(), new EntityHeartFX.Factory());
        this.registerParticle(EnumParticleTypes.BARRIER.getParticleID(), new Barrier.Factory());
        this.registerParticle(EnumParticleTypes.ITEM_CRACK.getParticleID(), new EntityBreakingFX.Factory());
        this.registerParticle(EnumParticleTypes.BLOCK_CRACK.getParticleID(), new EntityDiggingFX.Factory());
        this.registerParticle(EnumParticleTypes.BLOCK_DUST.getParticleID(), new EntityBlockDustFX.Factory());
        this.registerParticle(EnumParticleTypes.EXPLOSION_HUGE.getParticleID(), new EntityHugeExplodeFX.Factory());
        this.registerParticle(EnumParticleTypes.EXPLOSION_LARGE.getParticleID(), new EntityLargeExplodeFX.Factory());
        this.registerParticle(EnumParticleTypes.FIREWORKS_SPARK.getParticleID(), new EntityFirework.Factory());
        this.registerParticle(EnumParticleTypes.MOB_APPEARANCE.getParticleID(), new MobAppearance.Factory());
    }

    public void registerParticle(int id, IParticleFactory particleFactory)
    {
        this.particleTypes.put(id, particleFactory);
    }

    public void emitParticleAtEntity(Entity entityIn, EnumParticleTypes particleTypes)
    {
        this.particleEmitters.add(new EntityParticleEmitter(this.worldObj, entityIn, particleTypes));
    }

    public EntityFX spawnEffectParticle(
        int particleId,
        double xCoord,
        double yCoord,
        double zCoord,
        double xSpeed,
        double ySpeed,
        double zSpeed,
        int... parameters
    )
    {
        IParticleFactory particleFactory = this.particleTypes.get(particleId);

        if (particleFactory != null)
        {
            EntityFX entityFX = particleFactory.getEntityFX(
                                    particleId, this.worldObj, xCoord, yCoord, zCoord, xSpeed, ySpeed, zSpeed, parameters
                                );

            if (entityFX != null)
            {
                this.addEffect(entityFX);
                return entityFX;
            }
        }

        return null;
    }

    public void addEffect(EntityFX effect)
    {
        int fxLayer = effect.getFXLayer();
        int alphaLayer = effect.getAlpha() != 1.0F ? 0 : 1;

        if (this.fxLayers[fxLayer][alphaLayer].size() >= 4000)
        {
            this.fxLayers[fxLayer][alphaLayer].remove(0);
        }

        this.fxLayers[fxLayer][alphaLayer].add(effect);
    }

    public void updateEffects()
    {
        for (int index = 0; index < 4; index++)
        {
            this.updateEffectLayer(index);
        }

        List<EntityParticleEmitter> list = Lists.newArrayList();

        for (EntityParticleEmitter entityParticleEmitter : this.particleEmitters)
        {
            entityParticleEmitter.onUpdate();

            if (entityParticleEmitter.isDead)
            {
                list.add(entityParticleEmitter);
            }
        }

        this.particleEmitters.removeAll(list);
    }

    private void updateEffectLayer(int layer)
    {
        for (int index = 0; index < 2; index++)
        {
            this.updateEffectAlphaLayer(this.fxLayers[layer][index]);
        }
    }

    private void updateEffectAlphaLayer(List<EntityFX> entitiesFX)
    {
        List<EntityFX> list = Lists.newArrayList();

        for (int index = 0; index < entitiesFX.size(); index++)
        {
            EntityFX entityFX = entitiesFX.get(index);
            this.tickParticle(entityFX);

            if (entityFX.isDead)
            {
                list.add(entityFX);
            }
        }

        entitiesFX.removeAll(list);
    }

    private void tickParticle(final EntityFX particle)
    {
        try
        {
            particle.onUpdate();
        }
        catch (Throwable throwable)
        {
            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Ticking Particle");
            CrashReportCategory crashReportCategory = crashReport.makeCategory("Particle being ticked");
            final int fxLayer = particle.getFXLayer();
            crashReportCategory.addCrashSectionCallable("Particle", new Callable<String>()
            {
                public String call() throws Exception
                {
                    return particle.toString();
                }
            });
            crashReportCategory.addCrashSectionCallable("Particle Type", new Callable<String>()
            {
                public String call() throws Exception
                {
                    if (fxLayer == 0)
                    {
                        return "MISC_TEXTURE";
                    }
                    else if (fxLayer == 1)
                    {
                        return "TERRAIN_TEXTURE";
                    }
                    else
                    {
                        return fxLayer == 3 ? "ENTITY_PARTICLE_TEXTURE" : "Unknown - " + fxLayer;
                    }
                }
            });
            throw new ReportedException(crashReport);
        }
    }

    public void renderParticles(Entity entityIn, float partialTicks)
    {
        float rotationX = ActiveRenderInfo.getRotationX();
        float rotationZ = ActiveRenderInfo.getRotationZ();
        float rotationYZ = ActiveRenderInfo.getRotationYZ();
        float rotationXY = ActiveRenderInfo.getRotationXY();
        float rotationXZ = ActiveRenderInfo.getRotationXZ();
        EntityFX.interpPosX = entityIn.lastTickPosX + (entityIn.posX - entityIn.lastTickPosX) * partialTicks;
        EntityFX.interpPosY = entityIn.lastTickPosY + (entityIn.posY - entityIn.lastTickPosY) * partialTicks;
        EntityFX.interpPosZ = entityIn.lastTickPosZ + (entityIn.posZ - entityIn.lastTickPosZ) * partialTicks;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.alphaFunc(516, 0.003921569F);

        for (int index = 0; index < 3; index++)
        {
            for (int alphaLayer = 0; alphaLayer < 2; alphaLayer++)
            {
                if (!this.fxLayers[index][alphaLayer].isEmpty())
                {
                    switch (alphaLayer)
                    {
                        case 0:
                            GlStateManager.depthMask(false);
                            break;

                        case 1:
                            GlStateManager.depthMask(true);
                    }

                    switch (index)
                    {
                        case 0:
                        default:
                            this.renderer.bindTexture(particleTextures);
                            break;

                        case 1:
                            this.renderer.bindTexture(TextureMap.locationBlocksTexture);
                    }

                    GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                    Tessellator instance = Tessellator.getInstance();
                    WorldRenderer worldRenderer = instance.getWorldRenderer();
                    worldRenderer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);

                    for (int particleIndex = 0; particleIndex < this.fxLayers[index][alphaLayer].size(); particleIndex++)
                    {
                        final EntityFX entityFX = this.fxLayers[index][alphaLayer].get(particleIndex);

                        try
                        {
                            entityFX.renderParticle(worldRenderer, entityIn, partialTicks, rotationX, rotationXZ, rotationZ, rotationYZ, rotationXY);
                        }
                        catch (Throwable throwable)
                        {
                            CrashReport crashReport = CrashReport.makeCrashReport(throwable, "Rendering Particle");
                            CrashReportCategory crashReportCategory = crashReport.makeCategory("Particle being rendered");
                            final int fxLayer = index;
                            crashReportCategory.addCrashSectionCallable("Particle", new Callable<String>()
                            {
                                public String call() throws Exception
                                {
                                    return entityFX.toString();
                                }
                            });
                            crashReportCategory.addCrashSectionCallable("Particle Type", new Callable<String>()
                            {
                                public String call() throws Exception
                                {
                                    if (fxLayer == 0)
                                    {
                                        return "MISC_TEXTURE";
                                    }
                                    else if (fxLayer == 1)
                                    {
                                        return "TERRAIN_TEXTURE";
                                    }
                                    else
                                    {
                                        return fxLayer == 3 ? "ENTITY_PARTICLE_TEXTURE" : "Unknown - " + fxLayer;
                                    }
                                }
                            });
                            throw new ReportedException(crashReport);
                        }
                    }

                    instance.draw();
                }
            }
        }

        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.alphaFunc(516, 0.1F);
    }

    public void renderLitParticles(Entity entityIn, float partialTick)
    {
        float degreesToRadians = (float)(Math.PI / 180.0);
        float rotationX = MathHelper.cos(entityIn.rotationYaw * (float)(Math.PI / 180.0));
        float rotationYZ = MathHelper.sin(entityIn.rotationYaw * (float)(Math.PI / 180.0));
        float rotationXY = -rotationYZ * MathHelper.sin(entityIn.rotationPitch * (float)(Math.PI / 180.0));
        float rotationXZ = rotationX * MathHelper.sin(entityIn.rotationPitch * (float)(Math.PI / 180.0));
        float rotationZ = MathHelper.cos(entityIn.rotationPitch * (float)(Math.PI / 180.0));

        for (int index = 0; index < 2; index++)
        {
            List<EntityFX> list = this.fxLayers[3][index];

            if (!list.isEmpty())
            {
                Tessellator instance = Tessellator.getInstance();
                WorldRenderer worldRenderer = instance.getWorldRenderer();

                for (int particleIndex = 0; particleIndex < list.size(); particleIndex++)
                {
                    EntityFX entityFX = list.get(particleIndex);
                    entityFX.renderParticle(worldRenderer, entityIn, partialTick, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
                }
            }
        }
    }

    public void clearEffects(World worldIn)
    {
        this.worldObj = worldIn;

        for (int index = 0; index < 4; index++)
        {
            for (int alphaLayer = 0; alphaLayer < 2; alphaLayer++)
            {
                this.fxLayers[index][alphaLayer].clear();
            }
        }

        this.particleEmitters.clear();
    }

    public void addBlockDestroyEffects(BlockPos pos, IBlockState state)
    {
        if (state.getBlock().getMaterial() != Material.air)
        {
            state = state.getBlock().getActualState(state, this.worldObj, pos);
            int particlesPerAxis = 4;

            for (int index = 0; index < particlesPerAxis; index++)
            {
                for (int gridY = 0; gridY < particlesPerAxis; gridY++)
                {
                    for (int gridZ = 0; gridZ < particlesPerAxis; gridZ++)
                    {
                        double xCoordIn = pos.getX() + (index + 0.5) / particlesPerAxis;
                        double yCoordIn = pos.getY() + (gridY + 0.5) / particlesPerAxis;
                        double zCoordIn = pos.getZ() + (gridZ + 0.5) / particlesPerAxis;
                        this.addEffect(
                            new EntityDiggingFX(
                                this.worldObj,
                                xCoordIn,
                                yCoordIn,
                                zCoordIn,
                                xCoordIn - pos.getX() - 0.5,
                                yCoordIn - pos.getY() - 0.5,
                                zCoordIn - pos.getZ() - 0.5,
                                state
                            )
                            .setBlockPos(pos)
                        );
                    }
                }
            }
        }
    }

    public void addBlockHitEffects(BlockPos pos, EnumFacing side)
    {
        IBlockState blockState = this.worldObj.getBlockState(pos);
        Block block = blockState.getBlock();

        if (block.getRenderType() != -1)
        {
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            float edgeOffset = 0.1F;
            double xCoordIn = x + this.rand.nextDouble() * (block.getBlockBoundsMaxX() - block.getBlockBoundsMinX() - edgeOffset * 2.0F) + edgeOffset + block.getBlockBoundsMinX();
            double yCoordIn = y + this.rand.nextDouble() * (block.getBlockBoundsMaxY() - block.getBlockBoundsMinY() - edgeOffset * 2.0F) + edgeOffset + block.getBlockBoundsMinY();
            double zCoordIn = z + this.rand.nextDouble() * (block.getBlockBoundsMaxZ() - block.getBlockBoundsMinZ() - edgeOffset * 2.0F) + edgeOffset + block.getBlockBoundsMinZ();

            if (side == EnumFacing.DOWN)
            {
                yCoordIn = y + block.getBlockBoundsMinY() - edgeOffset;
            }

            if (side == EnumFacing.UP)
            {
                yCoordIn = y + block.getBlockBoundsMaxY() + edgeOffset;
            }

            if (side == EnumFacing.NORTH)
            {
                zCoordIn = z + block.getBlockBoundsMinZ() - edgeOffset;
            }

            if (side == EnumFacing.SOUTH)
            {
                zCoordIn = z + block.getBlockBoundsMaxZ() + edgeOffset;
            }

            if (side == EnumFacing.WEST)
            {
                xCoordIn = x + block.getBlockBoundsMinX() - edgeOffset;
            }

            if (side == EnumFacing.EAST)
            {
                xCoordIn = x + block.getBlockBoundsMaxX() + edgeOffset;
            }

            this.addEffect(
                new EntityDiggingFX(this.worldObj, xCoordIn, yCoordIn, zCoordIn, 0.0, 0.0, 0.0, blockState).setBlockPos(pos).multiplyVelocity(0.2F).multipleParticleScaleBy(0.6F)
            );
        }
    }

    public void moveToAlphaLayer(EntityFX effect)
    {
        this.moveToLayer(effect, 1, 0);
    }

    public void moveToNoAlphaLayer(EntityFX effect)
    {
        this.moveToLayer(effect, 0, 1);
    }

    private void moveToLayer(EntityFX effect, int layerFrom, int layerTo)
    {
        for (int index = 0; index < 4; index++)
        {
            if (this.fxLayers[index][layerFrom].contains(effect))
            {
                this.fxLayers[index][layerFrom].remove(effect);
                this.fxLayers[index][layerTo].add(effect);
            }
        }
    }

    public String getStatistics()
    {
        int particleCount = 0;

        for (int index = 0; index < 4; index++)
        {
            for (int alphaLayer = 0; alphaLayer < 2; alphaLayer++)
            {
                particleCount += this.fxLayers[index][alphaLayer].size();
            }
        }

        return "" + particleCount;
    }
}
