package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.phys.Vec3;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/// Plays the song of the music disc a thrown disc carries, a short piece at a time: each bounce or hit plays the
/// next piece, in order, starting from a random point of the song for each throw.
///
/// Minecraft can't start a sound partway or cut it short, so each disc reads the song itself: it decodes the song's
/// file from the random point on, a piece ahead, and each piece is played as a sound of its own whose stream is
/// that piece (the loaders let a sound give its own stream).
public final class DiscSongPlayer {
    /// Length of each piece.
    private static final float PIECE_SECONDS = 0.6F;
    /// Fade at both ends of a piece, so it doesn't click.
    private static final float FADE_SECONDS = 0.04F;
    private static final float VOLUME = 1.0F;

    private static final Map<MusicDiscEntity, Tape> TAPES = new WeakHashMap<>();

    private DiscSongPlayer() {
    }

    /// Called on the client when the disc bounces or hits something.
    public static void cue(MusicDiscEntity disc) {
        Tape tape = TAPES.get(disc);
        if (tape == null || !tape.matches(disc)) {
            if (tape != null) tape.close();
            tape = Tape.open(disc);
            TAPES.put(disc, tape);
        }
        tape.play(disc.position());
    }

    /// Called when a disc is gone, to close its song file.
    public static void forget(MusicDiscEntity disc) {
        Tape tape = TAPES.remove(disc);
        if (tape != null) tape.close();
    }

    private static Executor background() {
        return Util.backgroundExecutor();
    }

    /// One disc's reading of its song.
    private static final class Tape {
        private final ItemStack record;
        private final SoundEvent event;
        private final ResourceLocation file;
        private final float length;
        private JOrbisAudioStream stream;
        /// The next piece, being read or ready.
        private CompletableFuture<Piece> next;

        private Tape(ItemStack record, SoundEvent event, ResourceLocation file, float length) {
            this.record = record;
            this.event = event;
            this.file = file;
            this.length = length;
            if (event != null) {
                float start = length > PIECE_SECONDS ? RandomSource.create().nextFloat() * (length - PIECE_SECONDS) : 0.0F;
                this.next = CompletableFuture.supplyAsync(() -> this.read(start), background());
            }
        }

        static Tape open(MusicDiscEntity disc) {
            ItemStack record = disc.getRecord();
            Optional<Holder<JukeboxSong>> song = record.isEmpty() ? Optional.empty() :
                    //? if >=26.1 {
                    /*JukeboxSong.fromStack(record);
                    *///?} else {
                    JukeboxSong.fromStack(disc.level().registryAccess(), record);
                    //?}
            if (song.isEmpty()) return new Tape(record, null, null, 0.0F);
            SoundEvent event = song.get().value().soundEvent().value();
            //? if <1.21.2 {
            /*ResourceLocation id = event.getLocation();
            *///?} else {
            ResourceLocation id = event.location();
            //?}
            WeighedSoundEvents sounds = Minecraft.getInstance().getSoundManager().getSoundEvent(id);
            if (sounds == null) return new Tape(record, null, null, 0.0F);
            Sound sound = sounds.getSound(RandomSource.create());
            return new Tape(record.copy(), event, sound.getPath(), song.get().value().lengthInSeconds());
        }

        boolean matches(MusicDiscEntity disc) {
            return ItemStack.isSameItem(this.record, disc.getRecord());
        }

        void play(Vec3 at) {
            if (this.next == null) return;
            CompletableFuture<Piece> piece = this.next;
            // Read the piece after this one while this one plays
            this.next = piece.thenApplyAsync(played -> this.read(-1.0F), background());
            piece.thenAcceptAsync(ready -> {
                if (ready != null) {
                    Minecraft.getInstance().getSoundManager().play(new PieceSound(this.event, ready, at));
                }
            }, Minecraft.getInstance());
        }

        void close() {
            CompletableFuture<Piece> pending = this.next;
            this.next = null;
            if (pending != null) {
                pending.whenCompleteAsync((piece, error) -> this.closeStream(), background());
            } else {
                this.closeStream();
            }
        }

        private synchronized void closeStream() {
            if (this.stream != null) {
                try {
                    this.stream.close();
                } catch (IOException ignored) {
                }
                this.stream = null;
            }
        }

        /// Reads the next piece; with a start time, first reopens the song and skips to it. At the song's end it
        /// starts over from the beginning.
        private synchronized Piece read(float start) {
            try {
                if (start >= 0.0F || this.stream == null) {
                    this.closeStream();
                    this.stream = this.openStream();
                    if (start > 0.0F) this.collect(Math.round(start * this.stream.getFormat().getSampleRate()), null);
                }
                AudioFormat format = this.stream.getFormat();
                int frames = Math.round(PIECE_SECONDS * format.getSampleRate());
                float[] samples = new float[frames];
                int got = this.collect(frames, samples);
                if (got < frames / 4) {
                    // The song ended: carry on from its beginning
                    this.closeStream();
                    this.stream = this.openStream();
                    got = this.collect(frames, samples);
                }
                return got <= 0 ? null : new Piece(format.getSampleRate(), toPcm(samples, got, format.getSampleRate()));
            } catch (IOException | RuntimeException e) {
                Arbalests.LOGGER.warn("Could not read the song of a thrown disc ({})", this.file, e);
                this.closeStream();
                return null;
            }
        }

        private JOrbisAudioStream openStream() throws IOException {
            InputStream in = Minecraft.getInstance().getResourceManager().open(this.file);
            return new JOrbisAudioStream(in);
        }

        /// Reads `frames` frames, mixed down to one channel so the piece is heard from where the disc is; with no
        /// array, just skips them. Returns how many it got before the song ended.
        private int collect(int frames, float[] into) throws IOException {
            int channels = Math.max(1, this.stream.getFormat().getChannels());
            int[] count = {0};
            float[] sum = {0.0F};
            int[] channel = {0};
            while (count[0] < frames) {
                boolean more = this.stream.readChunk(value -> {
                    if (count[0] >= frames) return;
                    sum[0] += value;
                    if (++channel[0] == channels) {
                        if (into != null) into[count[0]] = sum[0] / channels;
                        count[0]++;
                        sum[0] = 0.0F;
                        channel[0] = 0;
                    }
                });
                if (!more) break;
            }
            return count[0];
        }

        private static ByteBuffer toPcm(float[] samples, int count, float rate) {
            int fade = Math.max(1, Math.round(FADE_SECONDS * rate));
            ByteBuffer pcm = ByteBuffer.allocateDirect(count * 2).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < count; i++) {
                float gain = Math.min(1.0F, Math.min((float) i / fade, (float) (count - 1 - i) / fade));
                float value = Math.max(-1.0F, Math.min(1.0F, samples[i] * gain));
                pcm.putShort((short) Math.round(value * 32767.0F));
            }
            pcm.flip();
            return pcm;
        }
    }

    /// A decoded piece of a song: mono, 16 bit.
    private record Piece(float rate, ByteBuffer pcm) {
        AudioFormat format() {
            return new AudioFormat(this.rate, 16, 1, true, false);
        }
    }

    /// Plays one piece where the disc was. It names the song's sound event (so the game treats it as a streamed
    /// record), but gives the game its piece as the stream instead of the song file.
    private static final class PieceSound extends AbstractSoundInstance {
        private final Piece piece;

        PieceSound(SoundEvent event, Piece piece, Vec3 at) {
            super(event, SoundSource.RECORDS, RandomSource.create());
            this.piece = piece;
            this.volume = VOLUME;
            this.pitch = 1.0F;
            this.x = at.x;
            this.y = at.y;
            this.z = at.z;
            this.attenuation = SoundInstance.Attenuation.LINEAR;
        }

        private CompletableFuture<AudioStream> pieceStream() {
            return CompletableFuture.completedFuture(new PieceStream(this.piece));
        }

        /// Fabric API's hook for a sound's stream.
        public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary loader, ResourceLocation id, boolean repeatInstantly) {
            return this.pieceStream();
        }

        /// NeoForge's hook for a sound's stream.
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary loader, Sound sound, boolean looping) {
            return this.pieceStream();
        }
    }

    /// Hands the game a piece, then ends.
    private static final class PieceStream implements AudioStream {
        private final AudioFormat format;
        private final ByteBuffer pcm;

        PieceStream(Piece piece) {
            this.format = piece.format();
            this.pcm = piece.pcm().duplicate().order(ByteOrder.LITTLE_ENDIAN);
        }

        @Override
        public AudioFormat getFormat() {
            return this.format;
        }

        @Override
        public ByteBuffer read(int size) {
            if (!this.pcm.hasRemaining()) return null;
            int take = Math.min(size - size % 2, this.pcm.remaining());
            ByteBuffer out = ByteBuffer.allocateDirect(take).order(ByteOrder.LITTLE_ENDIAN);
            ByteBuffer slice = this.pcm.slice();
            slice.limit(take);
            out.put(slice);
            out.flip();
            this.pcm.position(this.pcm.position() + take);
            return out;
        }

        @Override
        public void close() {
        }
    }
}
