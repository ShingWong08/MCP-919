package net.minecraft.client.audio;

import com.google.common.collect.Lists;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class SoundHandler implements IResourceManagerReloadListener, ITickable
{
    private static final Logger logger = LogManager.getLogger();
    private static final Gson GSON = new GsonBuilder().registerTypeAdapter(SoundList.class, new SoundListSerializer()).create();
    private static final ParameterizedType TYPE = new ParameterizedType()
    {
        @Override
        public Type[] getActualTypeArguments()
        {
            return new Type[] {String.class, SoundList.class};
        }
        @Override
        public Type getRawType()
        {
            return Map.class;
        }
        @Override
        public Type getOwnerType()
        {
            return null;
        }
    };
    public static final SoundPoolEntry missing_sound = new SoundPoolEntry(new ResourceLocation("meta:missing_sound"), 0.0, 0.0, false);
    private final SoundRegistry sndRegistry = new SoundRegistry();
    private final SoundManager sndManager;
    private final IResourceManager mcResourceManager;

    public SoundHandler(IResourceManager manager, GameSettings gameSettingsIn)
    {
        this.mcResourceManager = manager;
        this.sndManager = new SoundManager(this, gameSettingsIn);
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager)
    {
        this.sndManager.reloadSoundSystem();
        this.sndRegistry.clearMap();

        for (String resourceDomainIn : resourceManager.getResourceDomains())
        {
            try
            {
                for (IResource resource : resourceManager.getAllResources(new ResourceLocation(resourceDomainIn, "sounds.json")))
                {
                    try
                    {
                        Map<String, SoundList> soundMap = this.getSoundMap(resource.getInputStream());

                        for (Entry<String, SoundList> entry : soundMap.entrySet())
                        {
                            this.loadSoundResource(new ResourceLocation(resourceDomainIn, entry.getKey()), entry.getValue());
                        }
                    }
                    catch (RuntimeException runtimeException)
                    {
                        logger.warn("Invalid sounds.json", runtimeException);
                    }
                }
            }
            catch (IOException ioException)
            {
            }
        }
    }

    protected Map<String, SoundList> getSoundMap(InputStream stream)
    {
        try
        {
            return GSON.fromJson(new InputStreamReader(stream), TYPE);
        }
        finally
        {
            IOUtils.closeQuietly(stream);
        }
    }

    private void loadSoundResource(ResourceLocation location, SoundList sounds)
    {
        boolean isNewSoundEvent = !this.sndRegistry.containsKey(location);
        SoundEventAccessorComposite soundEventAccessorComposite;

        if (!isNewSoundEvent && !sounds.canReplaceExisting())
        {
            soundEventAccessorComposite = this.sndRegistry.getObject(location);
        }
        else
        {
            if (!isNewSoundEvent)
            {
                logger.debug("Replaced sound event location {}", new Object[] {location});
            }

            soundEventAccessorComposite = new SoundEventAccessorComposite(location, 1.0, 1.0, sounds.getSoundCategory());
            this.sndRegistry.registerSound(soundEventAccessorComposite);
        }

        for (final SoundList.SoundEntry soundlist$soundentry : sounds.getSoundList())
        {
            String soundEntryName = soundlist$soundentry.getSoundEntryName();
            ResourceLocation resourceLocation = new ResourceLocation(soundEntryName);
            final String resourceDomainIn = soundEntryName.contains(":") ? resourceLocation.getResourceDomain() : location.getResourceDomain();
            ISoundEventAccessor<SoundPoolEntry> soundEventAccessor;

            switch (soundlist$soundentry.getSoundEntryType())
            {
                case FILE:
                    ResourceLocation soundFileLocation = new ResourceLocation(resourceDomainIn, "sounds/" + resourceLocation.getResourcePath() + ".ogg");
                    InputStream inputStream = null;

                    try
                    {
                        inputStream = this.mcResourceManager.getResource(soundFileLocation).getInputStream();
                    }
                    catch (FileNotFoundException fileNotFoundException)
                    {
                        logger.warn("File {} does not exist, cannot add it to event {}", soundFileLocation, location);
                        continue;
                    }
                    catch (IOException ioException)
                    {
                        logger.warn("Could not load sound file " + soundFileLocation + ", cannot add it to event " + location, ioException);
                        continue;
                    }
                    finally
                    {
                        IOUtils.closeQuietly(inputStream);
                    }

                    soundEventAccessor = new SoundEventAccessor(
                        new SoundPoolEntry(
                            soundFileLocation, soundlist$soundentry.getSoundEntryPitch(), soundlist$soundentry.getSoundEntryVolume(), soundlist$soundentry.isStreaming()
                        ),
                        soundlist$soundentry.getSoundEntryWeight()
                    );
                    break;

                case SOUND_EVENT:
                    soundEventAccessor = new ISoundEventAccessor<SoundPoolEntry>()
                    {
                        final ResourceLocation soundEventLocation = new ResourceLocation(resourceDomainIn, soundlist$soundentry.getSoundEntryName());
                        @Override
                        public int getWeight()
                        {
                            SoundEventAccessorComposite object = SoundHandler.this.sndRegistry.getObject(this.soundEventLocation);
                            return object == null ? 0 : object.getWeight();
                        }
                        public SoundPoolEntry cloneEntry()
                        {
                            SoundEventAccessorComposite referencedEvent = SoundHandler.this.sndRegistry.getObject(this.soundEventLocation);
                            return referencedEvent == null ? SoundHandler.missing_sound : referencedEvent.cloneEntry();
                        }
                    };

                    break;
                default:
                    throw new IllegalStateException("IN YOU FACE");
            }

            soundEventAccessorComposite.addSoundToEventPool(soundEventAccessor);
        }
    }

    public SoundEventAccessorComposite getSound(ResourceLocation location)
    {
        return this.sndRegistry.getObject(location);
    }

    public void playSound(ISound sound)
    {
        this.sndManager.playSound(sound);
    }

    public void playDelayedSound(ISound sound, int delay)
    {
        this.sndManager.playDelayedSound(sound, delay);
    }

    public void setListener(EntityPlayer player, float partialTicks)
    {
        this.sndManager.setListener(player, partialTicks);
    }

    public void pauseSounds()
    {
        this.sndManager.pauseAllSounds();
    }

    public void stopSounds()
    {
        this.sndManager.stopAllSounds();
    }

    public void unloadSounds()
    {
        this.sndManager.unloadSoundSystem();
    }

    @Override
    public void update()
    {
        this.sndManager.updateAllSounds();
    }

    public void resumeSounds()
    {
        this.sndManager.resumeAllSounds();
    }

    public void setSoundLevel(SoundCategory category, float volume)
    {
        if (category == SoundCategory.MASTER && volume <= 0.0F)
        {
            this.stopSounds();
        }

        this.sndManager.setSoundCategoryVolume(category, volume);
    }

    public void stopSound(ISound soundIn)
    {
        this.sndManager.stopSound(soundIn);
    }

    public SoundEventAccessorComposite getRandomSoundFromCategories(SoundCategory... categories)
    {
        List<SoundEventAccessorComposite> list = Lists.newArrayList();

        for (ResourceLocation resourceLocation : this.sndRegistry.getKeys())
        {
            SoundEventAccessorComposite object = this.sndRegistry.getObject(resourceLocation);

            if (ArrayUtils.contains(categories, object.getSoundCategory()))
            {
                list.add(object);
            }
        }

        return list.isEmpty() ? null : list.get(new Random().nextInt(list.size()));
    }

    public boolean isSoundPlaying(ISound sound)
    {
        return this.sndManager.isSoundPlaying(sound);
    }
}
