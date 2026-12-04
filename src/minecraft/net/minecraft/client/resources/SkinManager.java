package net.minecraft.client.resources;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.SignatureState;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.minecraft.SessionService;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IImageBuffer;
import net.minecraft.client.renderer.ImageBufferDownload;
import net.minecraft.client.renderer.ThreadDownloadImageData;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

public class SkinManager
{
    private static final ExecutorService THREAD_POOL = new ThreadPoolExecutor(0, 2, 1L, TimeUnit.MINUTES, new LinkedBlockingQueue<>());
    private final TextureManager textureManager;
    private final File skinCacheDir;
    private final SessionService sessionService;
    private final LoadingCache<GameProfile, MinecraftProfileTextures> skinCacheLoader;

    public SkinManager(TextureManager textureManagerInstance, File skinCacheDirectory, SessionService sessionService)
    {
        this.textureManager = textureManagerInstance;
        this.skinCacheDir = skinCacheDirectory;
        this.sessionService = sessionService;
        this.skinCacheLoader = CacheBuilder.newBuilder()
                              .expireAfterAccess(15L, TimeUnit.SECONDS)
                              .build(CacheLoader.from(sessionService::getTextures));
    }

    public ResourceLocation loadSkin(MinecraftProfileTexture profileTexture, Type textureType)
    {
        return this.loadSkin(profileTexture, textureType, null);
    }

    public ResourceLocation loadSkin(final MinecraftProfileTexture profileTexture, final Type textureType, final SkinManager.SkinAvailableCallback skinAvailableCallback)
    {
        final ResourceLocation resourceLocation = new ResourceLocation("skins/" + profileTexture.getHash());
        ITextureObject texture = this.textureManager.getTexture(resourceLocation);

        if (texture != null)
        {
            if (skinAvailableCallback != null)
            {
                skinAvailableCallback.skinAvailable(textureType, resourceLocation, profileTexture);
            }
        }
        else
        {
            File hashPrefixDir = new File(this.skinCacheDir, profileTexture.getHash().length() > 2 ? profileTexture.getHash().substring(0, 2) : "xx");
            File skinCacheFile = new File(hashPrefixDir, profileTexture.getHash());
            final IImageBuffer imageBuffer = textureType == Type.SKIN ? new ImageBufferDownload() : null;
            ThreadDownloadImageData threadDownloadImageData = new ThreadDownloadImageData(
                skinCacheFile, profileTexture.getUrl(), DefaultPlayerSkin.getDefaultSkinLegacy(), new IImageBuffer()
                {
                    @Override
                    public BufferedImage parseUserSkin(BufferedImage image)
                    {
                        if (imageBuffer != null)
                        {
                            image = imageBuffer.parseUserSkin(image);
                        }

                        return image;
                    }
                    @Override
                    public void skinAvailable()
                    {
                        if (imageBuffer != null)
                        {
                            imageBuffer.skinAvailable();
                        }

                        if (skinAvailableCallback != null)
                        {
                            skinAvailableCallback.skinAvailable(textureType, resourceLocation, profileTexture);
                        }
                    }
                }
            );
            this.textureManager.loadTexture(resourceLocation, threadDownloadImageData);
        }

        return resourceLocation;
    }

    /**
     * Fetches a player's skin and cape on a background thread, then loads them on the game thread.
     * The player's own skin falls back to the properties fetched at startup, so it still shows when the
     * server sent none or sent them unsigned.
     *
     * Parameters:
     *     Mandatory:
     *         - profile (GameProfile): The player, with the textures property the server sent.
     *         - skinAvailableCallback (SkinAvailableCallback): Told about each texture once it has loaded.
     *         - requireSecure (boolean): Ignore textures without a valid Mojang signature.
     */
    public void loadProfileTextures(GameProfile profile, SkinManager.SkinAvailableCallback skinAvailableCallback, boolean requireSecure)
    {
        THREAD_POOL.submit(() ->
        {
            Minecraft minecraft = Minecraft.getMinecraft();
            MinecraftProfileTextures textures = this.sessionService.getTextures(profile);

            if (requireSecure && textures.signatureState() != SignatureState.SIGNED)
            {
                textures = MinecraftProfileTextures.EMPTY;
            }

            if (textures.skin() == null && textures.cape() == null && profile.id().equals(minecraft.getSession().getProfile().id()))
            {
                textures = this.sessionService.getTextures(new GameProfile(profile.id(), profile.name(), minecraft.getProfileProperties()));
            }

            MinecraftProfileTexture skin = textures.skin();
            MinecraftProfileTexture cape = textures.cape();
            minecraft.addScheduledTask(() ->
            {
                if (skin != null)
                {
                    this.loadSkin(skin, Type.SKIN, skinAvailableCallback);
                }

                if (cape != null)
                {
                    this.loadSkin(cape, Type.CAPE, skinAvailableCallback);
                }
            });
        });
    }

    /**
     * Returns a player's textures, asking the session service at most once every 15 seconds per profile.
     * Signatures are not checked: skulls in the world carry whatever textures the server stored.
     *
     * Parameters:
     *     Mandatory:
     *         - profile (GameProfile): The skull's owner, with its textures property.
     * Returns:
     *     MinecraftProfileTextures: The skin and cape, each null when missing.
     */
    public MinecraftProfileTextures loadSkinFromCache(GameProfile profile)
    {
        return this.skinCacheLoader.getUnchecked(profile);
    }

    public interface SkinAvailableCallback
    {
        void skinAvailable(Type typeIn, ResourceLocation location, MinecraftProfileTexture profileTexture);
    }
}
