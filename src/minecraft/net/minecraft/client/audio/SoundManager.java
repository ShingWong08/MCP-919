package net.minecraft.client.audio;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.SOFTHRTF;
import org.lwjgl.openal.SOFTOutputLimiter;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;

/**
 * Plays the game's sounds through OpenAL. Short sounds are decoded once with STB Vorbis and kept as
 * OpenAL buffers; music and records are decoded a little ahead of playback on a streaming thread.
 * Replaces the paulscode SoundSystem, which only ran on LWJGL 2.
 */
public class SoundManager
{
    private static final Marker LOG_MARKER = MarkerManager.getMarker("SOUNDS");
    private static final Logger logger = LogManager.getLogger();
    // Blocks at which a sound of volume 1 fades to silence; louder sounds carry further, as in vanilla.
    private static final float ATTENUATION_DISTANCE = 16.0F;
    // Vanilla pitches sounds by at most an octave either way.
    private static final double MIN_PITCH = 0.5;
    private static final double MAX_PITCH = 2.0;
    // Half a second per stream buffer, four buffers queued: two seconds of music survive a stalled streamer.
    private static final int STREAM_BUFFERS_PER_SECOND = 2;
    private static final int STREAM_BUFFER_COUNT = 4;
    // Well under one buffer's length, so a stream never runs dry while the streamer sleeps.
    private static final long STREAM_REFILL_MILLIS = 100L;
    private final SoundHandler sndHandler;
    private final GameSettings options;
    private final Map<ISound, Channel> channels = new HashMap<>();
    private final List<ITickableSound> tickableSounds = new ArrayList<>();
    private final Map<ISound, Integer> delayedSounds = new HashMap<>();
    private final Map<ResourceLocation, Integer> soundBuffers = new HashMap<>();
    // The streams the streaming thread refills; also the lock for every stream's state.
    private final List<OggStream> streams = new ArrayList<>();
    // Look vector then up vector, reused every frame.
    private final float[] listenerOrientation = new float[6];
    private float listenerX;
    private float listenerY;
    private float listenerZ;
    private boolean loaded;
    private long device;
    private long context;
    private Thread streamThread;
    private int playTime = 0;

    public SoundManager(SoundHandler soundHandler, GameSettings gameSettings)
    {
        this.sndHandler = soundHandler;
        this.options = gameSettings;
    }

    /**
     * Closes and reopens the audio device, dropping every cached sound so changed resource packs are heard.
     */
    public void reloadSoundSystem()
    {
        this.unloadSoundSystem();
        this.loadSoundSystem();
    }

    /**
     * Opens the default audio device and starts the streaming thread. Without a device the game runs silent.
     */
    private void loadSoundSystem()
    {
        if (this.loaded)
        {
            return;
        }

        this.device = ALC10.alcOpenDevice((ByteBuffer)null);

        if (this.device == MemoryUtil.NULL)
        {
            logger.error(LOG_MARKER, "No audio device found, sounds and music are off");
            return;
        }

        ALCCapabilities deviceCapabilities = ALC.createCapabilities(this.device);

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            // OpenAL Soft turns HRTF on automatically for headphones, which muffles close mono sounds
            // like footsteps and block digs. Both vanilla 1.8.9 and 26.3 keep HRTF off by default.
            IntBuffer attributes = stack.mallocInt(5);

            if (deviceCapabilities.ALC_SOFT_HRTF)
            {
                attributes.put(SOFTHRTF.ALC_HRTF_SOFT).put(ALC10.ALC_FALSE);
            }

            if (deviceCapabilities.ALC_SOFT_output_limiter)
            {
                attributes.put(SOFTOutputLimiter.ALC_OUTPUT_LIMITER_SOFT).put(ALC10.ALC_TRUE);
            }

            attributes.put(0).flip();
            this.context = ALC10.alcCreateContext(this.device, attributes);
        }

        if (this.context == MemoryUtil.NULL)
        {
            ALC10.alcCloseDevice(this.device);
            logger.error(LOG_MARKER, "Could not create an OpenAL context, sounds and music are off");
            return;
        }

        ALC10.alcMakeContextCurrent(this.context);
        AL.createCapabilities(deviceCapabilities);
        AL10.alListenerf(AL10.AL_GAIN, this.options.getSoundLevel(SoundCategory.MASTER));
        this.streamThread = Thread.ofPlatform().name("Sound Streamer").daemon().start(this::runStreamer);
        this.loaded = true;
        logger.info(LOG_MARKER, "Sound engine started on {}", ALC10.alcGetString(this.device, ALC10.ALC_DEVICE_SPECIFIER));
    }

    /**
     * Applies a volume slider to the sounds playing in its category.
     * Sounds that end up silent are stopped, as in vanilla.
     *
     * Parameters:
     *     Mandatory:
     *         - category (SoundCategory): The slider that moved; MASTER scales everything.
     *         - volume (float): The slider's new value, 0 to 1.
     */
    public void setSoundCategoryVolume(SoundCategory category, float volume)
    {
        if (!this.loaded)
        {
            return;
        }

        if (category == SoundCategory.MASTER)
        {
            AL10.alListenerf(AL10.AL_GAIN, volume);
            return;
        }

        for (Entry<ISound, Channel> eachEntry : this.channels.entrySet())
        {
            Channel channel = eachEntry.getValue();

            if (channel.category() != category)
            {
                continue;
            }

            if (this.getNormalizedVolume(eachEntry.getKey(), channel.entry(), category) <= 0.0F)
            {
                this.stopChannel(channel);
            }
            else
            {
                this.applyGain(eachEntry.getKey(), channel);
            }
        }
    }

    /**
     * Stops every sound, the streaming thread, and closes the audio device.
     */
    public void unloadSoundSystem()
    {
        if (!this.loaded)
        {
            return;
        }

        this.stopAllSounds();
        this.streamThread.interrupt();

        try
        {
            this.streamThread.join();
        }
        catch (InterruptedException interruptedException)
        {
            Thread.currentThread().interrupt();
        }

        for (int eachBuffer : this.soundBuffers.values())
        {
            AL10.alDeleteBuffers(eachBuffer);
        }

        this.soundBuffers.clear();
        ALC10.alcMakeContextCurrent(MemoryUtil.NULL);
        ALC10.alcDestroyContext(this.context);
        ALC10.alcCloseDevice(this.device);
        this.loaded = false;
    }

    /**
     * Stops and forgets every sound, including the ones waiting to repeat.
     */
    public void stopAllSounds()
    {
        for (Channel eachChannel : this.channels.values())
        {
            this.deleteChannel(eachChannel);
        }

        this.channels.clear();
        this.delayedSounds.clear();
        this.tickableSounds.clear();
    }

    /**
     * Runs once per game tick: moves the sounds that follow something, frees the channels of sounds that
     * ended, and starts the delayed and repeating sounds that are due.
     */
    public void updateAllSounds()
    {
        this.playTime++;

        for (ITickableSound eachTickableSound : this.tickableSounds)
        {
            eachTickableSound.update();

            if (eachTickableSound.isDonePlaying())
            {
                this.stopSound(eachTickableSound);
                continue;
            }

            Channel channel = this.channels.get(eachTickableSound);
            AL10.alSourcef(channel.source(), AL10.AL_PITCH, this.getNormalizedPitch(eachTickableSound, channel.entry()));
            placeSource(eachTickableSound, channel.source());
            this.applyGain(eachTickableSound, channel);
        }

        Iterator<Entry<ISound, Channel>> channelIterator = this.channels.entrySet().iterator();

        while (channelIterator.hasNext())
        {
            Entry<ISound, Channel> entry = channelIterator.next();
            ISound sound = entry.getKey();

            if (this.isPlaying(entry.getValue()))
            {
                continue;
            }

            if (sound.canRepeat() && sound.getRepeatDelay() > 0)
            {
                this.delayedSounds.put(sound, this.playTime + sound.getRepeatDelay());
            }

            channelIterator.remove();
            this.deleteChannel(entry.getValue());

            if (sound instanceof ITickableSound)
            {
                this.tickableSounds.remove(sound);
            }
        }

        Iterator<Entry<ISound, Integer>> delayedIterator = this.delayedSounds.entrySet().iterator();

        while (delayedIterator.hasNext())
        {
            Entry<ISound, Integer> delayedEntry = delayedIterator.next();

            if (this.playTime >= delayedEntry.getValue())
            {
                ISound delayedSound = delayedEntry.getKey();

                if (delayedSound instanceof ITickableSound tickableSound)
                {
                    tickableSound.update();
                }

                this.playSound(delayedSound);
                delayedIterator.remove();
            }
        }
    }

    /**
     * Whether a sound is still playing; a paused sound counts as playing.
     *
     * Parameters:
     *     Mandatory:
     *         - sound (ISound): A sound passed to playSound.
     * Returns:
     *     boolean: false once it has ended or been stopped, or when it never started.
     */
    public boolean isSoundPlaying(ISound sound)
    {
        Channel channel = this.channels.get(sound);
        return channel != null && this.isPlaying(channel);
    }

    /**
     * Stops a sound. Its channel is freed on the next tick, which also schedules it again if it repeats.
     *
     * Parameters:
     *     Mandatory:
     *         - sound (ISound): A sound passed to playSound.
     */
    public void stopSound(ISound sound)
    {
        Channel channel = this.channels.get(sound);

        if (channel != null)
        {
            this.stopChannel(channel);
        }
    }

    /**
     * Starts a sound at its position, volume and pitch. Music and records stream; everything else plays
     * from a buffer that is decoded on first use and kept.
     *
     * Parameters:
     *     Mandatory:
     *         - sound (ISound): What to play and where.
     */
    public void playSound(ISound sound)
    {
        if (!this.loaded)
        {
            return;
        }

        if (this.options.getSoundLevel(SoundCategory.MASTER) <= 0.0F)
        {
            logger.debug(LOG_MARKER, "Skipped playing soundEvent: {}, master volume was zero", sound.getSoundLocation());
            return;
        }

        SoundEventAccessorComposite soundEvent = this.sndHandler.getSound(sound.getSoundLocation());

        if (soundEvent == null)
        {
            logger.warn(LOG_MARKER, "Unable to play unknown soundEvent: {}", sound.getSoundLocation());
            return;
        }

        SoundPoolEntry entry = soundEvent.cloneEntry();

        if (entry == SoundHandler.missing_sound)
        {
            logger.warn(LOG_MARKER, "Unable to play empty soundEvent: {}", soundEvent.getSoundEventLocation());
            return;
        }

        SoundCategory category = soundEvent.getSoundCategory();
        ResourceLocation location = entry.getSoundPoolEntryLocation();

        if (this.getNormalizedVolume(sound, entry, category) <= 0.0F)
        {
            logger.debug(LOG_MARKER, "Skipped playing sound {}, volume was zero.", location);
            return;
        }

        int source = AL10.alGenSources();

        if (AL10.alGetError() != AL10.AL_NO_ERROR)
        {
            logger.debug(LOG_MARKER, "Skipped playing sound {}, every OpenAL source is in use", location);
            return;
        }

        boolean isLooping = sound.canRepeat() && sound.getRepeatDelay() == 0;
        OggStream stream = null;

        try
        {
            if (entry.isStreamingSound())
            {
                stream = new OggStream(location, source, isLooping);
            }
            else
            {
                AL10.alSourcei(source, AL10.AL_BUFFER, this.loadSoundBuffer(location));
                AL10.alSourcei(source, AL10.AL_LOOPING, isLooping ? AL10.AL_TRUE : AL10.AL_FALSE);
            }
        }
        catch (IOException ioException)
        {
            AL10.alDeleteSources(source);
            logger.warn(LOG_MARKER, "Unable to load sound {}", location, ioException);
            return;
        }

        Channel channel = new Channel(source, entry, category, ATTENUATION_DISTANCE * Math.max(1.0F, sound.getVolume()), stream);
        // applyGain fades with distance itself, because OpenAL never fades stereo sounds such as cat meows.
        AL10.alSourcef(source, AL10.AL_ROLLOFF_FACTOR, 0.0F);
        // Sounds without attenuation (music, buttons) play centred instead of from the world origin.
        AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, sound.getAttenuationType() == ISound.AttenuationType.NONE ? AL10.AL_TRUE : AL10.AL_FALSE);
        placeSource(sound, source);
        AL10.alSourcef(source, AL10.AL_PITCH, this.getNormalizedPitch(sound, entry));
        this.applyGain(sound, channel);
        AL10.alSourcePlay(source);
        this.channels.put(sound, channel);
        logger.debug(LOG_MARKER, "Playing sound {} for event {} on source {}", location, soundEvent.getSoundEventLocation(), source);

        if (stream != null)
        {
            synchronized (this.streams)
            {
                this.streams.add(stream);
                this.streams.notify();
            }
        }

        if (sound instanceof ITickableSound tickableSound)
        {
            this.tickableSounds.add(tickableSound);
        }
    }

    private float getNormalizedPitch(ISound sound, SoundPoolEntry entry)
    {
        return (float)Math.clamp(sound.getPitch() * entry.getPitch(), MIN_PITCH, MAX_PITCH);
    }

    private float getNormalizedVolume(ISound sound, SoundPoolEntry entry, SoundCategory category)
    {
        return (float)Math.clamp(sound.getVolume() * entry.getVolume(), 0.0, 1.0) * this.getSoundCategoryVolume(category);
    }

    private float getSoundCategoryVolume(SoundCategory category)
    {
        return category != null && category != SoundCategory.MASTER ? this.options.getSoundLevel(category) : 1.0F;
    }

    /**
     * Pauses every playing sound, for the singleplayer pause menu.
     */
    public void pauseAllSounds()
    {
        synchronized (this.streams)
        {
            for (Channel eachChannel : this.channels.values())
            {
                AL10.alSourcePause(eachChannel.source());
            }
        }
    }

    /**
     * Resumes the sounds pauseAllSounds paused; sounds that had already ended stay ended.
     */
    public void resumeAllSounds()
    {
        synchronized (this.streams)
        {
            for (Channel eachChannel : this.channels.values())
            {
                if (AL10.alGetSourcei(eachChannel.source(), AL10.AL_SOURCE_STATE) == AL10.AL_PAUSED)
                {
                    AL10.alSourcePlay(eachChannel.source());
                }
            }
        }
    }

    public void playDelayedSound(ISound sound, int delay)
    {
        this.delayedSounds.put(sound, this.playTime + delay);
    }

    /**
     * Moves the listener to the player's eyes and turns it to where they look, then fades every sound
     * for its new distance. Runs every frame.
     *
     * Parameters:
     *     Mandatory:
     *         - player (EntityPlayer): The player to listen from; null leaves the listener where it is.
     *         - partialTicks (float): How far the frame is between two ticks, 0 to 1.
     */
    public void setListener(EntityPlayer player, float partialTicks)
    {
        if (!this.loaded || player == null)
        {
            return;
        }

        float listenerPitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        float listenerYaw = player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * partialTicks;
        this.listenerX = (float)(player.prevPosX + (player.posX - player.prevPosX) * partialTicks);
        this.listenerY = (float)(player.prevPosY + (player.posY - player.prevPosY) * partialTicks + player.getEyeHeight());
        this.listenerZ = (float)(player.prevPosZ + (player.posZ - player.prevPosZ) * partialTicks);
        float yawCos = MathHelper.cos((listenerYaw + 90.0F) * (float)(Math.PI / 180.0));
        float yawSin = MathHelper.sin((listenerYaw + 90.0F) * (float)(Math.PI / 180.0));
        float pitchCos = MathHelper.cos(-listenerPitch * (float)(Math.PI / 180.0));
        float pitchSin = MathHelper.sin(-listenerPitch * (float)(Math.PI / 180.0));
        float raisedPitchCos = MathHelper.cos((-listenerPitch + 90.0F) * (float)(Math.PI / 180.0));
        float raisedPitchSin = MathHelper.sin((-listenerPitch + 90.0F) * (float)(Math.PI / 180.0));
        this.listenerOrientation[0] = yawCos * pitchCos;
        this.listenerOrientation[1] = pitchSin;
        this.listenerOrientation[2] = yawSin * pitchCos;
        this.listenerOrientation[3] = yawCos * raisedPitchCos;
        this.listenerOrientation[4] = raisedPitchSin;
        this.listenerOrientation[5] = yawSin * raisedPitchCos;
        AL10.alListener3f(AL10.AL_POSITION, this.listenerX, this.listenerY, this.listenerZ);
        AL10.alListenerfv(AL10.AL_ORIENTATION, this.listenerOrientation);

        for (Entry<ISound, Channel> eachEntry : this.channels.entrySet())
        {
            this.applyGain(eachEntry.getKey(), eachEntry.getValue());
        }
    }

    /**
     * Sets a source's gain from the sound's volume, its category slider and, for attenuated sounds, its
     * distance from the listener: full volume on top of the listener, silent at the attenuation distance.
     *
     * Parameters:
     *     Mandatory:
     *         - sound (ISound): The sound, read for its volume and position.
     *         - channel (Channel): The channel it plays on.
     */
    private void applyGain(ISound sound, Channel channel)
    {
        float gain = this.getNormalizedVolume(sound, channel.entry(), channel.category());

        if (sound.getAttenuationType() == ISound.AttenuationType.LINEAR)
        {
            float deltaX = sound.getXPosF() - this.listenerX;
            float deltaY = sound.getYPosF() - this.listenerY;
            float deltaZ = sound.getZPosF() - this.listenerZ;
            float distance = (float)Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
            gain *= Math.clamp(1.0F - distance / channel.attenuationDistance(), 0.0F, 1.0F);
        }

        AL10.alSourcef(channel.source(), AL10.AL_GAIN, gain);
    }

    /**
     * Puts an attenuated sound's source at the sound's position; sounds without attenuation stay centred.
     *
     * Parameters:
     *     Mandatory:
     *         - sound (ISound): The sound, read for its position.
     *         - source (int): Its OpenAL source.
     */
    private static void placeSource(ISound sound, int source)
    {
        if (sound.getAttenuationType() == ISound.AttenuationType.LINEAR)
        {
            AL10.alSource3f(source, AL10.AL_POSITION, sound.getXPosF(), sound.getYPosF(), sound.getZPosF());
        }
    }

    /**
     * Whether a channel is playing or paused. A stream that ran dry for a moment still counts as playing.
     *
     * Parameters:
     *     Mandatory:
     *         - channel (Channel): The channel to check.
     * Returns:
     *     boolean: false once it played to the end or was stopped.
     */
    private boolean isPlaying(Channel channel)
    {
        if (channel.stream() != null)
        {
            return !channel.stream().finished;
        }

        int state = AL10.alGetSourcei(channel.source(), AL10.AL_SOURCE_STATE);
        return state == AL10.AL_PLAYING || state == AL10.AL_PAUSED;
    }

    /**
     * Stops a channel's source. A stream is marked finished first, so the streamer does not restart it.
     *
     * Parameters:
     *     Mandatory:
     *         - channel (Channel): The channel to stop.
     */
    private void stopChannel(Channel channel)
    {
        synchronized (this.streams)
        {
            if (channel.stream() != null)
            {
                channel.stream().finished = true;
            }

            AL10.alSourceStop(channel.source());
        }
    }

    /**
     * Deletes a channel's source and, for a stream, its buffers and decoder. Cached sound buffers stay.
     *
     * Parameters:
     *     Mandatory:
     *         - channel (Channel): A channel already taken out of the channel map.
     */
    private void deleteChannel(Channel channel)
    {
        if (channel.stream() != null)
        {
            synchronized (this.streams)
            {
                this.streams.remove(channel.stream());
            }
        }

        // Deleting the source first releases a stream's queued buffers, so they can be deleted next.
        AL10.alDeleteSources(channel.source());

        if (channel.stream() != null)
        {
            channel.stream().close();
        }
    }

    /**
     * Returns the OpenAL buffer of a short sound, decoding it on first use.
     *
     * Parameters:
     *     Mandatory:
     *         - location (ResourceLocation): The .ogg file, e.g. minecraft:sounds/random/click.ogg.
     * Returns:
     *     int: The buffer, kept until the sound system unloads.
     * Raises:
     *     IOException: The file is missing or is not mono or stereo Ogg Vorbis.
     */
    private int loadSoundBuffer(ResourceLocation location) throws IOException
    {
        Integer cachedBuffer = this.soundBuffers.get(location);

        if (cachedBuffer != null)
        {
            return cachedBuffer;
        }

        ByteBuffer encodedSound = readEncodedSound(location);

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            IntBuffer channelCount = stack.mallocInt(1);
            IntBuffer sampleRate = stack.mallocInt(1);
            ShortBuffer samples = STBVorbis.stb_vorbis_decode_memory(encodedSound, channelCount, sampleRate);

            if (samples == null)
            {
                throw new IOException("Not an Ogg Vorbis file: " + location);
            }

            try
            {
                int format = getFormat(channelCount.get(0));
                int buffer = AL10.alGenBuffers();
                AL10.alBufferData(buffer, format, samples, sampleRate.get(0));
                this.soundBuffers.put(location, buffer);
                return buffer;
            }
            finally
            {
                LibCStdlib.free(samples);
            }
        }
        finally
        {
            MemoryUtil.memFree(encodedSound);
        }
    }

    /**
     * Reads a whole sound file into native memory, where STB Vorbis can decode it.
     *
     * Parameters:
     *     Mandatory:
     *         - location (ResourceLocation): The .ogg file.
     * Returns:
     *     ByteBuffer: The file's bytes; the caller frees it with MemoryUtil.memFree.
     * Raises:
     *     IOException: No resource pack has the file, or it cannot be read.
     */
    private static ByteBuffer readEncodedSound(ResourceLocation location) throws IOException
    {
        try (InputStream inputStream = Minecraft.getMinecraft().getResourceManager().getResource(location).getInputStream())
        {
            byte[] bytes = inputStream.readAllBytes();
            return MemoryUtil.memAlloc(bytes.length).put(bytes).flip();
        }
    }

    /**
     * The OpenAL format for 16-bit samples with this many channels.
     *
     * Parameters:
     *     Mandatory:
     *         - channelCount (int): 1 or 2.
     * Returns:
     *     int: AL_FORMAT_MONO16 or AL_FORMAT_STEREO16.
     * Raises:
     *     IOException: Any other channel count, which OpenAL cannot play.
     */
    private static int getFormat(int channelCount) throws IOException
    {
        return switch (channelCount)
        {
            case 1 -> AL10.AL_FORMAT_MONO16;
            case 2 -> AL10.AL_FORMAT_STEREO16;
            default -> throw new IOException("Unsupported channel count: " + channelCount);
        };
    }

    /**
     * Refills every stream until the sound system unloads. Sleeps while no stream plays.
     */
    private void runStreamer()
    {
        try
        {
            while (true)
            {
                synchronized (this.streams)
                {
                    while (this.streams.isEmpty())
                    {
                        this.streams.wait();
                    }

                    for (OggStream eachStream : this.streams)
                    {
                        eachStream.refill();
                    }
                }

                Thread.sleep(STREAM_REFILL_MILLIS);
            }
        }
        catch (InterruptedException interruptedException)
        {
            // unloadSoundSystem interrupts this thread to stop it.
        }
    }

    /**
     * One playing sound.
     *
     * Parameters:
     *     Mandatory:
     *         - source (int): Its OpenAL source.
     *         - entry (SoundPoolEntry): The file and the volume and pitch the sound event gives it.
     *         - category (SoundCategory): The volume slider it follows.
     *         - attenuationDistance (float): Blocks at which it fades to silence.
     *         - stream (OggStream): Its decoder when it streams; null when it plays from a cached buffer.
     */
    private record Channel(int source, SoundPoolEntry entry, SoundCategory category, float attenuationDistance, OggStream stream)
    {
    }

    /**
     * Decodes an Ogg Vorbis file a few buffers ahead of playback, so long music needs little memory.
     * Every field after construction is guarded by the streams list.
     */
    private static final class OggStream
    {
        private final ByteBuffer encodedSound;
        private final long decoder;
        private final int format;
        private final int sampleRate;
        private final int channelCount;
        private final ShortBuffer samples;
        private final int[] buffers = new int[STREAM_BUFFER_COUNT];
        private final int source;
        private final boolean isLooping;
        private boolean isEndOfFile;
        // Read by the game thread without the lock to see whether the sound ended.
        private volatile boolean finished;

        /**
         * Opens the file and queues its first buffers on the source.
         *
         * Parameters:
         *     Mandatory:
         *         - location (ResourceLocation): The .ogg file.
         *         - source (int): The OpenAL source to queue buffers on.
         *         - isLooping (boolean): Whether to start over at the end instead of finishing.
         * Raises:
         *     IOException: The file is missing or is not mono or stereo Ogg Vorbis.
         */
        private OggStream(ResourceLocation location, int source, boolean isLooping) throws IOException
        {
            this.encodedSound = readEncodedSound(location);
            this.source = source;
            this.isLooping = isLooping;

            try (MemoryStack stack = MemoryStack.stackPush())
            {
                IntBuffer error = stack.mallocInt(1);
                this.decoder = STBVorbis.stb_vorbis_open_memory(this.encodedSound, error, null);

                if (this.decoder == MemoryUtil.NULL)
                {
                    MemoryUtil.memFree(this.encodedSound);
                    throw new IOException("Not an Ogg Vorbis file: " + location + " (stb_vorbis error " + error.get(0) + ")");
                }

                STBVorbisInfo info = STBVorbisInfo.malloc(stack);
                STBVorbis.stb_vorbis_get_info(this.decoder, info);
                this.channelCount = info.channels();
                this.sampleRate = info.sample_rate();
            }

            try
            {
                this.format = getFormat(this.channelCount);
            }
            catch (IOException ioException)
            {
                STBVorbis.stb_vorbis_close(this.decoder);
                MemoryUtil.memFree(this.encodedSound);
                throw ioException;
            }

            this.samples = MemoryUtil.memAllocShort(this.sampleRate / STREAM_BUFFERS_PER_SECOND * this.channelCount);
            AL10.alGenBuffers(this.buffers);

            for (int eachBuffer : this.buffers)
            {
                this.queueNextChunk(eachBuffer);
            }
        }

        /**
         * Decodes into the buffers the source has finished with and queues them again. Restarts a source
         * that ran dry, and marks the stream finished once the last buffer has played.
         */
        private void refill()
        {
            if (this.finished)
            {
                return;
            }

            int processedCount = AL10.alGetSourcei(this.source, AL10.AL_BUFFERS_PROCESSED);

            for (int index = 0; index < processedCount; index++)
            {
                this.queueNextChunk(AL10.alSourceUnqueueBuffers(this.source));
            }

            if (AL10.alGetSourcei(this.source, AL10.AL_SOURCE_STATE) != AL10.AL_STOPPED)
            {
                return;
            }

            if (AL10.alGetSourcei(this.source, AL10.AL_BUFFERS_QUEUED) == 0)
            {
                this.finished = true;
            }
            else
            {
                AL10.alSourcePlay(this.source);
            }
        }

        /**
         * Decodes the next half second into a buffer and queues it. At the end of the file a looping
         * stream starts over; any other stream leaves the buffer unqueued.
         *
         * Parameters:
         *     Mandatory:
         *         - buffer (int): An OpenAL buffer not queued on any source.
         */
        private void queueNextChunk(int buffer)
        {
            if (this.isEndOfFile)
            {
                return;
            }

            this.samples.clear();
            int frameCount = STBVorbis.stb_vorbis_get_samples_short_interleaved(this.decoder, this.channelCount, this.samples);

            if (frameCount == 0 && this.isLooping)
            {
                STBVorbis.stb_vorbis_seek_start(this.decoder);
                frameCount = STBVorbis.stb_vorbis_get_samples_short_interleaved(this.decoder, this.channelCount, this.samples);
            }

            if (frameCount == 0)
            {
                this.isEndOfFile = true;
                return;
            }

            this.samples.limit(frameCount * this.channelCount);
            AL10.alBufferData(buffer, this.format, this.samples, this.sampleRate);
            AL10.alSourceQueueBuffers(this.source, buffer);
        }

        /**
         * Frees the buffers, the decoder and the file. The source must already be deleted.
         */
        private void close()
        {
            AL10.alDeleteBuffers(this.buffers);
            STBVorbis.stb_vorbis_close(this.decoder);
            MemoryUtil.memFree(this.samples);
            MemoryUtil.memFree(this.encodedSound);
        }
    }
}
