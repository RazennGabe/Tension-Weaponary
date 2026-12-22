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

/// Plays the song of the music disc a thrown disc carries, one note at a time: each bounce or hit plays the next
/// note, in order, starting from a random point of the song for each throw.
///
/// Minecraft can't start a sound partway or cut it short, so each disc reads the song itself: it decodes the song's
/// file from the random point on, finds where notes start (sudden rises in loudness, mostly of the high, attack part
/// of the sound), and plays the stretch from one note's start to the next as a sound of its own whose stream is that
/// stretch (the loaders let a sound give its own stream). The next note is read while the current one plays.
public final class DiscSongPlayer {
    /// Shortest and longest note played; a note held longer is cut, with a fade.
    private static final float MIN_NOTE = 0.09F;
    private static final float MAX_NOTE = 0.7F;
    /// How much before the found start a note begins, so its attack isn't cut.
    private static final float LEAD = 0.012F;
    private static final float FADE_IN = 0.004F;
    private static final float FADE_OUT = 0.04F;
    /// Step of the loudness analysis, and how much song around a note it compares against.
    private static final float HOP = 0.01F;
    private static final float CONTEXT = 0.5F;
    /// How far a frame's loudness (log of energy) must rise over the recent frames, and over the local average rise,
    /// to count as a note start.
    private static final float MIN_RISE = 0.9F;
    private static final float RISE_OVER_AVERAGE = 0.6F;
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
        private JOrbisAudioStream stream;
        private boolean streamEnded;
        private float rate;
        private int hop;
        /// Decoded song, mono: `buffer[i]` is frame `base + i` of the song. `base` stays a multiple of `hop`, so the
        /// analysis frames always fall on the same places and a note start is found at the same spot every time.
        private float[] buffer = new float[0];
        private int buffered;
        private long base;
        /// Where the next note is looked for.
        private long cursor;
        /// The next note, being read or ready.
        private CompletableFuture<Piece> next;

        private Tape(ItemStack record, SoundEvent event, ResourceLocation file, float length) {
            this.record = record;
            this.event = event;
            this.file = file;
            if (event != null) {
                float start = length > 2.0F ? RandomSource.create().nextFloat() * (length - 2.0F) : 0.0F;
                this.next = CompletableFuture.supplyAsync(() -> this.start(start), background());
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
            // Read the note after this one while this one plays
            this.next = piece.thenApplyAsync(played -> this.read(), background());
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

        /// Opens the song at `seconds` (with a little song before it, to compare the first note against) and reads
        /// the first note from there.
        private synchronized Piece start(float seconds) {
            try {
                this.rewind();
                long at = Math.round(seconds * this.rate);
                long from = Math.max(0L, at - Math.round(CONTEXT * this.rate));
                from -= from % this.hop;
                this.skip(from);
                this.cursor = at;
                return this.note();
            } catch (IOException | RuntimeException e) {
                return this.failed(e);
            }
        }

        private synchronized Piece read() {
            try {
                if (this.stream == null) return null;
                return this.note();
            } catch (IOException | RuntimeException e) {
                return this.failed(e);
            }
        }

        private Piece failed(Exception e) {
            Arbalests.LOGGER.warn("Could not read the song of a thrown disc ({})", this.file, e);
            this.closeStream();
            return null;
        }

        /// Reopens the song at its beginning.
        private void rewind() throws IOException {
            this.closeStream();
            InputStream in = Minecraft.getInstance().getResourceManager().open(this.file);
            this.stream = new JOrbisAudioStream(in);
            this.streamEnded = false;
            this.rate = this.stream.getFormat().getSampleRate();
            this.hop = Math.max(1, Math.round(HOP * this.rate));
            this.buffered = 0;
            this.base = 0L;
            this.cursor = 0L;
        }

        /// The next note from the cursor on; at the song's end, the song starts over.
        private Piece note() throws IOException {
            Piece piece = this.findNote();
            if (piece == null && this.streamEnded) {
                this.rewind();
                piece = this.findNote();
            }
            return piece;
        }

        private Piece findNote() throws IOException {
            int minNote = Math.round(MIN_NOTE * this.rate);
            int maxNote = Math.round(MAX_NOTE * this.rate);
            int lead = Math.round(LEAD * this.rate);
            int context = Math.round(CONTEXT * this.rate);
            // Decoded far enough to see this note, the next one's start and the song around it
            this.fill(this.cursor + lead + maxNote + context);
            this.drop(this.cursor - context);
            long end = this.base + this.buffered;
            if (end - this.cursor < minNote) return null;

            long[] starts = this.noteStarts();
            long first = -1L;
            for (long s : starts) {
                if (s - lead >= this.cursor) {
                    first = s;
                    break;
                }
            }
            if (first < 0L || first - lead > this.cursor + maxNote) {
                // No note start ahead (a held sound or quiet part): play the stretch as it is
                first = this.cursor + lead;
            }
            long noteStart = first - lead;
            long noteEnd = Math.min(end, noteStart + maxNote);
            for (long s : starts) {
                if (s > first + minNote - lead) {
                    noteEnd = Math.min(noteEnd, s - lead);
                    break;
                }
            }
            if (noteEnd - noteStart < minNote) noteEnd = Math.min(end, noteStart + minNote);
            this.cursor = noteEnd;
            int from = (int) (noteStart - this.base);
            int count = (int) (noteEnd - noteStart);
            if (count <= 0) return null;
            return new Piece(this.rate, toPcm(this.buffer, from, count, this.rate));
        }

        /// Song frames (counted from the song's start) where a note starts, in order, within what is decoded.
        private long[] noteStarts() {
            int frames = this.buffered / this.hop;
            if (frames < 4) return new long[0];
            // Loudness of the attack part: energy of the sample to sample change, which weighs high sounds most
            float[] loud = new float[frames];
            for (int f = 0; f < frames; f++) {
                double energy = 0.0;
                int at = f * this.hop;
                for (int i = Math.max(1, at); i < at + this.hop; i++) {
                    float change = this.buffer[i] - this.buffer[i - 1];
                    energy += change * change;
                }
                loud[f] = (float) Math.log(1.0E-9 + energy / this.hop);
            }
            // Rise of each frame over the last few
            float[] rise = new float[frames];
            for (int f = 3; f < frames; f++) {
                float before = (loud[f - 1] + loud[f - 2] + loud[f - 3]) / 3.0F;
                rise[f] = Math.max(0.0F, loud[f] - before);
            }
            int window = Math.max(1, Math.round(CONTEXT / HOP));
            long[] found = new long[frames];
            int count = 0;
            int last = -1000;
            int minGap = Math.round(MIN_NOTE / HOP);
            for (int f = 3; f < frames; f++) {
                if (rise[f] < MIN_RISE) continue;
                // The highest rise close by
                boolean peak = true;
                for (int g = Math.max(3, f - 2); g <= Math.min(frames - 1, f + 2) && peak; g++) {
                    if (rise[g] > rise[f] || (rise[g] == rise[f] && g < f)) peak = false;
                }
                if (!peak) continue;
                float sum = 0.0F;
                int n = 0;
                for (int g = Math.max(3, f - window); g < Math.min(frames, f + window); g++) {
                    sum += rise[g];
                    n++;
                }
                if (rise[f] < sum / n + RISE_OVER_AVERAGE) continue;
                if (f - last < minGap) continue;
                found[count++] = this.base + (long) f * this.hop;
                last = f;
            }
            return java.util.Arrays.copyOf(found, count);
        }

        /// Decodes until frame `until` of the song is in the buffer, or the song ends.
        private void fill(long until) throws IOException {
            int need = (int) Math.max(0L, until - this.base);
            if (need > this.buffer.length) {
                this.buffer = java.util.Arrays.copyOf(this.buffer, Math.max(need, this.buffer.length * 2));
            }
            while (!this.streamEnded && this.buffered < need) {
                int got = this.collect(need - this.buffered, this.buffer, this.buffered);
                if (got <= 0) this.streamEnded = true;
                this.buffered += got;
            }
        }

        /// Forgets the decoded song before frame `before` (rounded down to a whole analysis step).
        private void drop(long before) {
            long cut = before - this.base;
            cut -= cut % this.hop;
            if (cut <= 0L) return;
            int n = (int) Math.min(cut, this.buffered);
            System.arraycopy(this.buffer, n, this.buffer, 0, this.buffered - n);
            this.buffered -= n;
            this.base += n;
        }

        /// Skips to frame `to` of the song, keeping nothing before it.
        private void skip(long to) throws IOException {
            long left = to - this.base;
            float[] scratch = new float[Math.max(1, Math.round(this.rate))];
            while (left > 0L) {
                int got = this.collect((int) Math.min(left, scratch.length), scratch, 0);
                if (got <= 0) {
                    this.streamEnded = true;
                    break;
                }
                left -= got;
                this.base += got;
            }
        }

        /// Reads up to `frames` frames into `into` from `offset`, mixed down to one channel so the note is heard from
        /// where the disc is. Returns how many it got before the song ended.
        private int collect(int frames, float[] into, int offset) throws IOException {
            int channels = Math.max(1, this.stream.getFormat().getChannels());
            int[] count = {0};
            float[] sum = {0.0F};
            int[] channel = {0};
            // Decoding gives whole chunks; whatever is past `frames` is kept for the next call
            while (count[0] < frames) {
                if (this.carried != null) {
                    while (this.carriedAt < this.carried.length && count[0] < frames) {
                        into[offset + count[0]++] = this.carried[this.carriedAt++];
                    }
                    if (this.carriedAt >= this.carried.length) this.carried = null;
                    continue;
                }
                float[][] chunk = {new float[4096]};
                int[] made = {0};
                boolean more = this.stream.readChunk(value -> {
                    sum[0] += value;
                    if (++channel[0] == channels) {
                        if (made[0] == chunk[0].length) chunk[0] = java.util.Arrays.copyOf(chunk[0], made[0] * 2);
                        chunk[0][made[0]++] = sum[0] / channels;
                        sum[0] = 0.0F;
                        channel[0] = 0;
                    }
                });
                this.carried = java.util.Arrays.copyOf(chunk[0], made[0]);
                this.carriedAt = 0;
                if (!more && made[0] == 0) {
                    this.carried = null;
                    break;
                }
            }
            return count[0];
        }

        private float[] carried;
        private int carriedAt;

        private static ByteBuffer toPcm(float[] samples, int from, int count, float rate) {
            int fadeIn = Math.max(1, Math.round(FADE_IN * rate));
            int fadeOut = Math.max(1, Math.min(count / 3, Math.round(FADE_OUT * rate)));
            ByteBuffer pcm = ByteBuffer.allocateDirect(count * 2).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < count; i++) {
                float gain = Math.min(1.0F, Math.min((float) i / fadeIn, (float) (count - 1 - i) / fadeOut));
                float value = Math.max(-1.0F, Math.min(1.0F, samples[from + i] * gain));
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
