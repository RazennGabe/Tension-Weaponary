package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/// Plays a simple version of the song of the music disc a thrown disc carries, in time, for as long as the disc flies:
/// softly, on airy note block instruments (flute, didgeridoo), looping at its end.
///
/// Each song has one place shared by every disc playing it, moving one game tick for each tick a disc plays it: discs
/// carrying the same song play the same notes together, a disc thrown later picks up where the song was, and bounces
/// and hits strike the note the song is on.
///
/// The song is read from a MIDI file named after the disc's jukebox song, from any resource pack:
/// `assets/<song namespace>/arbalests_songs/<song path>.mid` (for `minecraft:cat`, `assets/minecraft/arbalests_songs/cat.mid`).
/// So any disc, from any mod, can get its tune from a resource pack. A disc with no file plays a simple scale.
public final class DiscSongPlayer {
    /// Notes played together at most (the highest first, then the lowest, so melody and bass survive), drums included.
    private static final int MAX_VOICES = 3;
    /// Sound speed for the Doppler shift, in blocks per tick: real sound is about 17; this is far higher, so the shift
    /// is only a hint (under a tenth of a semitone at a disc's usual 1 to 2) and the song stays in tune.
    private static final double SPEED_OF_SOUND = 280.0;
    /// Share of the Doppler shift the disc's owner hears.
    private static final double OWNER_DOPPLER = 0.6;
    /// Between a song's last note and its first one again, in seconds.
    private static final double LOOP_GAP = 0.5;
    /// Soft: it plays the whole time the disc is out.
    private static final float VOLUME = 0.45F;
    /// The note a hit strikes.
    private static final float HIT_VOLUME = 0.9F;
    /// The note played when the disc turns back.
    private static final float RETURN_VOLUME = 1.0F;
    /// The note played when the disc is deflected.
    private static final float DEFLECT_VOLUME = 1.0F;
    /// The chance, each tick in flight, of a note particle coming off the disc.
    private static final double FLIGHT_PARTICLE_CHANCE = 0.25;

    private static final Map<MusicDiscEntity, Player> PLAYERS = new WeakHashMap<>();
    /// The same note (sound and pitch) rings at most this many times at once, from all discs together; different
    /// notes don't count against each other.
    private static final int MAX_SAME_NOTE = 7;
    private static final Map<String, java.util.ArrayDeque<net.minecraft.client.resources.sounds.SoundInstance>> RINGING = new HashMap<>();

    /// Makes room for one more of this note: the oldest copy still ringing stops once there are MAX_SAME_NOTE.
    private static void stack(net.minecraft.client.sounds.SoundManager manager, Voice voice,
                              net.minecraft.client.resources.sounds.SoundInstance sound) {
        String key = System.identityHashCode(voice.sound()) + "@" + Math.round(voice.pitch() * 1000.0F);
        java.util.ArrayDeque<net.minecraft.client.resources.sounds.SoundInstance> ringing = RINGING.computeIfAbsent(key, k -> new java.util.ArrayDeque<>());
        ringing.removeIf(playing -> !manager.isActive(playing));
        while (ringing.size() >= MAX_SAME_NOTE) manager.stop(ringing.removeFirst());
        ringing.addLast(sound);
    }
    private static final net.minecraft.util.RandomSource RANDOM = net.minecraft.util.RandomSource.create();
    /// Songs read so far, by file; an empty list stands for a missing or broken file.
    private static final Map<ResourceLocation, Song> SONGS = new HashMap<>();
    /// Played by a disc with no MIDI file: a pentatonic run up and down.
    private static final Song FALLBACK = fallback();

    private DiscSongPlayer() {
    }

    /// Called on the client every tick a disc carrying a music disc is flying.
    public static void tick(MusicDiscEntity disc) {
        Player player = PLAYERS.get(disc);
        if (player == null || !player.matches(disc)) {
            player = Player.open(disc);
            PLAYERS.put(disc, player);
        }
        player.tick(disc);
    }

    /// Called on the client when the disc bounces or hits something: plays the note its song is on at this tick,
    /// on iron xylophone, with a note particle per note coloured by its pitch, so discs carrying the same song that
    /// hit on the same tick play the same note.
    /// When no note starts on this tick, nothing plays: the song isn't forced (the disc's usual hit sound still
    /// plays, from the server).
    public static void hit(MusicDiscEntity disc) {
        // A cosmic disc, or one with a broken halo, is silent
        if (disc.songMuted()) return;
        player(disc).strike(disc, NoteBlockInstrument.IRON_XYLOPHONE, HIT_VOLUME, disc.position());
    }

    /// Called on the client when the disc turns back: the song's current note, on chime and bell (over the usual
    /// turn-back sound, from the server).
    public static void turnBack(MusicDiscEntity disc) {
        // A cosmic disc, or one with a broken halo, is silent
        if (disc.songMuted()) return;
        Player player = player(disc);
        Vec3 at = disc.position();
        if (player.strike(disc, NoteBlockInstrument.CHIME, RETURN_VOLUME, at)) {
            player.strike(disc, NoteBlockInstrument.BELL, RETURN_VOLUME * 0.6F, at);
        }
    }

    /// Called on the client when the disc is deflected: the song's current note, bright and ringing, on bell over
    /// iron xylophone, over the usual deflect sounds (from the server).
    public static void deflect(MusicDiscEntity disc) {
        // A cosmic disc, or one with a broken halo, is silent
        if (disc.songMuted()) return;
        Player player = player(disc);
        if (player.strike(disc, NoteBlockInstrument.BELL, DEFLECT_VOLUME, disc.position())) {
            player.strike(disc, NoteBlockInstrument.IRON_XYLOPHONE, DEFLECT_VOLUME * 0.7F, disc.position());
        }
    }

    private static Player player(MusicDiscEntity disc) {
        Player player = PLAYERS.get(disc);
        if (player == null || !player.matches(disc)) {
            player = Player.open(disc);
            PLAYERS.put(disc, player);
        }
        return player;
    }

    /// Called when a disc is gone.
    public static void forget(MusicDiscEntity disc) {
        PLAYERS.remove(disc);
        if (PLAYERS.isEmpty()) {
            // Cheap to read again, and this way a changed resource pack is picked up by the next throw; where each
            // song was stays in Progress for a while
            SONGS.clear();
        }
    }

    /// One disc's place in its song: where the song's clock was at its last tick (negative before the first),
    /// and the next chord to play.
    private static final class Player {
        private final ItemStack record;
        private final Song song;
        private double last = -1.0;
        private int next;
        /// The colour of the note particles: the note-block colour (0 to 1) of the last melody note played.
        private double colour = Math.random();

        private Player(ItemStack record, Song song) {
            this.record = record;
            this.song = song;
        }

        static Player open(MusicDiscEntity disc) {
            ItemStack record = disc.getRecord();
            Optional<Holder<JukeboxSong>> song = record.isEmpty() ? Optional.empty() :
                    //? if >=26.1 {
                    /*JukeboxSong.fromStack(record);
                    *///?} else {
                    JukeboxSong.fromStack(disc.level().registryAccess(), record);
                    //?}
            Song chords = song.flatMap(Holder::unwrapKey)
                    .map(key -> load(songFile(key)))
                    .filter(loaded -> !loaded.chords().isEmpty())
                    .orElse(FALLBACK);
            return new Player(record.copy(), chords);
        }

        boolean matches(MusicDiscEntity disc) {
            return ItemStack.isSameItem(this.record, disc.getRecord());
        }

        /// Plays the chords the song's clock passed since the last tick.
        void tick(MusicDiscEntity disc) {
            List<Chord> chords = this.song.chords();
            double now = this.song.position(disc.level().getGameTime());
            if (!flying(disc)) {
                // A disc at rest is silent; the song's clock goes on, and it joins it again once it moves
                this.last = -1.0;
                return;
            }
            if (this.last < 0.0) {
                // Join the song where it is, without replaying what came before
                this.next = firstAtOrAfter(chords, now);
            } else if (now < this.last) {
                // The song looped: finish its end, then start over
                this.playUntil(disc, chords, Double.MAX_VALUE);
                this.next = 0;
            }
            this.playUntil(disc, chords, now);
            this.last = now;
            if (disc.getDeltaMovement().lengthSqr() > 0.01 && Math.random() < FLIGHT_PARTICLE_CHANCE) flightParticle(disc);
        }

        /// Whether the disc is in flight: moving, and not lying on or stuck in a block.
        private static boolean flying(MusicDiscEntity disc) {
            return disc.getDeltaMovement().lengthSqr() > 0.01 && !disc.atRest() && !disc.songMuted();
        }

        /// A note particle at a random point around the rim, in the plane of the disc's face, coloured like the note
        /// the song is on.
        private void flightParticle(MusicDiscEntity disc) {
            Vec3 normal = disc.getDiscNormal(1.0F);
            // Two directions in the disc's plane
            Vec3 helper = Math.abs(normal.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            Vec3 u = normal.cross(helper).normalize();
            Vec3 v = normal.cross(u).normalize();
            double angle = Math.random() * Math.PI * 2.0;
            double radius = 0.3 + Math.random() * 0.3;
            Vec3 at = disc.position().add(0.0, MusicDiscEntity.RENDER_HEIGHT, 0.0)
                    .add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
            disc.level().addParticle(net.minecraft.core.particles.ParticleTypes.NOTE, at.x, at.y, at.z,
                    this.colour, 0.0, 0.0);
        }

        /// The note that starts on this tick of the song, on the given instrument, with note particles. False, and
        /// nothing played, when none starts on it.
        boolean strike(MusicDiscEntity disc, NoteBlockInstrument instrument, float volume, Vec3 soundAt) {
            List<Chord> chords = this.song.chords();
            double now = this.song.position(disc.level().getGameTime());
            int at = firstAtOrAfter(chords, now + 1e-9) - 1;
            if (at < 0 || now - chords.get(at).time() >= 0.05) return false;
            Chord chord = chords.get(at);
            play(disc, chord, instrument, volume, soundAt, true);
            Vec3 pos = disc.position();
            for (Note note : chord.notes()) {
                if (note.drum()) continue;
                // A note block's particle colour goes with its note: 0 to 24 semitones up from its lowest
                float pitch = Voice.of(note, instrument).pitch();
                int semitone = Math.max(0, Math.min(24, Math.round(12.0F * (float) (Math.log(pitch) / Math.log(2.0))) + 12));
                disc.level().addParticle(net.minecraft.core.particles.ParticleTypes.NOTE,
                        pos.x, pos.y + 0.35, pos.z, semitone / 24.0, 0.0, 0.0);
            }
            return true;
        }

        private void playUntil(MusicDiscEntity disc, List<Chord> chords, double time) {
            // A few chords a tick at most, so a hitch doesn't play a pile of notes at once
            for (int played = 0; this.next < chords.size() && chords.get(this.next).time() <= time; this.next++) {
                if (played++ >= 4) continue;
                Chord chord = chords.get(this.next);
                // The bass only plays on hits
                play(disc, chord, null, VOLUME, disc.position(), false);
                Note top = chord.notes().get(0);
                if (!top.drum()) this.colour = (Math.floorMod(top.key() - 54, 24)) / 24.0;
            }
        }

        /// Plays a chord: on its own instruments, or the given one, except the bass, which keeps its own (and plays
        /// only with `withBass`).
        /// Plays a chord. Each disc has a few voices (channels): the melody and drum of the song in flight, and the
        /// notes of a strike, one voice per instrument and place in the chord. A new note on a voice stops the one
        /// still ringing there, so a disc never holds more than a handful of the game's ~247 sound channels.
        private void play(MusicDiscEntity disc, Chord chord, NoteBlockInstrument instrument, float volume, Vec3 pos,
                          boolean withBass) {
            // In flight (no bass) only the melody, its top note, and a drum
            boolean flight = !withBass;
            boolean melodyPlayed = false;
            int index = 0;
            for (Note note : chord.notes()) {
                if (note.bass() && !withBass) continue;
                String slot;
                if (flight) {
                    if (note.drum()) {
                        slot = "drum";
                    } else {
                        if (melodyPlayed) continue;
                        melodyPlayed = true;
                        slot = "melody";
                    }
                } else {
                    slot = (note.bass() ? "bass" : String.valueOf(instrument)) + index++;
                }
                Voice voice = Voice.of(note, note.bass() ? null : instrument);
                net.minecraft.client.resources.sounds.SimpleSoundInstance sound = new net.minecraft.client.resources.sounds.SimpleSoundInstance(
                        voice.sound(), SoundSource.RECORDS, volume * note.volume(), voice.pitch() * doppler(disc, pos),
                        RANDOM, pos.x, pos.y, pos.z);
                net.minecraft.client.sounds.SoundManager manager = Minecraft.getInstance().getSoundManager();
                net.minecraft.client.resources.sounds.SoundInstance ringing = this.voices.put(slot, sound);
                if (ringing != null) manager.stop(ringing);
                stack(manager, voice, sound);
                manager.play(sound);
            }
        }

        /// The Doppler shift of a note from the disc at pos: higher while it closes in on the listener, lower while it
        /// pulls away, by how fast (blocks per tick) against SPEED_OF_SOUND.
        private static float doppler(MusicDiscEntity disc, Vec3 pos) {
            net.minecraft.world.entity.Entity listener = Minecraft.getInstance().getCameraEntity();
            if (listener == null) return 1.0F;
            Vec3 toListener = listener.getEyePosition().subtract(pos);
            if (toListener.lengthSqr() < 1.0E-4) return 1.0F;
            Vec3 line = toListener.normalize();
            double source = disc.getDeltaMovement().dot(line);
            double ear = listener.getDeltaMovement().dot(line);
            double shift = (SPEED_OF_SOUND - ear) / (SPEED_OF_SOUND - Math.max(-SPEED_OF_SOUND * 0.5, Math.min(SPEED_OF_SOUND * 0.5, source)));
            // Its owner hears less of it
            if (disc.getOwner() != null && disc.getOwner() == Minecraft.getInstance().player) shift = 1.0 + (shift - 1.0) * OWNER_DOPPLER;
            return (float) Math.max(0.5, Math.min(2.0, shift));
        }

        /// The sound last played on each of this disc's voices.
        private final Map<String, net.minecraft.client.resources.sounds.SoundInstance> voices = new HashMap<>();

        private static int firstAtOrAfter(List<Chord> chords, double time) {
            int i = 0;
            while (i < chords.size() && chords.get(i).time() < time) i++;
            return i;
        }
    }

    private static ResourceLocation songFile(ResourceKey<JukeboxSong> key) {
        //? if >=1.21.11 {
        /*ResourceLocation song = key.identifier();
        *///?} else {
        ResourceLocation song = key.location();
        //?}
        return ResourceLocation.fromNamespaceAndPath(song.getNamespace(), "arbalests_songs/" + song.getPath() + ".mid");
    }

    private static Song load(ResourceLocation file) {
        return SONGS.computeIfAbsent(file, id -> {
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(id);
            if (resource.isEmpty()) return Song.EMPTY;
            try (InputStream in = resource.get().open()) {
                Midi midi = Midi.read(in.readAllBytes());
                return trimmed(id, simplify(midi.notes, midi.secondsPerTick()));
            } catch (IOException | RuntimeException e) {
                Arbalests.LOGGER.warn("Couldn't read disc song {}: {}", id, e.toString());
                return Song.EMPTY;
            }
        });
    }

    /// The song without the silence at its start and end: it starts on its first note and loops LOOP_GAP after its
    /// last one starts.
    private static Song trimmed(ResourceLocation id, List<Chord> chords) {
        if (chords.isEmpty()) return new Song(id, chords, 0.0);
        double start = chords.get(0).time();
        List<Chord> shifted = new ArrayList<>(chords.size());
        for (Chord chord : chords) shifted.add(new Chord(chord.time() - start, chord.notes()));
        return new Song(id, shifted, shifted.get(shifted.size() - 1).time() + LOOP_GAP);
    }

    /// Groups the notes starting at the same time into chords, keeping a few voices of each.
    static List<Chord> simplify(List<Note> notes, double secondsPerTick) {
        notes.sort((a, b) -> Long.compare(a.tick(), b.tick()));
        List<Chord> chords = new ArrayList<>();
        int i = 0;
        while (i < notes.size()) {
            long tick = notes.get(i).tick();
            List<Note> melodic = new ArrayList<>();
            Note drum = null;
            for (; i < notes.size() && notes.get(i).tick() == tick; i++) {
                Note note = notes.get(i);
                if (note.drum()) {
                    if (drum == null || note.velocity() > drum.velocity()) drum = note;
                } else if (melodic.stream().noneMatch(n -> n.key() == note.key())) {
                    melodic.add(note);
                }
            }
            melodic.sort((a, b) -> Integer.compare(b.key(), a.key()));
            List<Note> kept = new ArrayList<>();
            // Highest (the melody), then lowest (the bass), then the next highest...
            for (int top = 0, bottom = melodic.size() - 1, n = 0; top <= bottom && kept.size() < MAX_VOICES; n++) {
                kept.add(n % 2 == 0 ? melodic.get(top++) : melodic.get(bottom--));
            }
            if (drum != null && kept.size() < MAX_VOICES) kept.add(drum);
            if (!kept.isEmpty()) chords.add(new Chord(tick * secondsPerTick, kept));
        }
        return chords;
    }

    private static Song fallback() {
        int[] scale = {60, 62, 64, 67, 69, 72, 74, 76, 79, 76, 74, 72, 69, 67, 64, 62};
        List<Chord> chords = new ArrayList<>();
        for (int i = 0; i < scale.length; i++) chords.add(new Chord(i * 0.25, List.of(new Note(0, scale[i], 100, 73, false))));
        return new Song(null, chords, scale.length * 0.25);
    }

    /// A song: its chords in order, how long it lasts (in seconds), and where it is. It moves on one game tick
    /// (1/20 s) for each game tick a disc plays it, so it waits while no disc carries it, and every disc playing it on
    /// the same tick is at the same place. It starts at a random place, or where it was if a disc played it in the last 20 seconds.
    static final class Song {
        static final Song EMPTY = new Song(null, List.of(), 0.0);
        private final ResourceLocation id;
        private final List<Chord> chords;
        private final double length;
        private double position;
        private long lastTick = Long.MIN_VALUE;

        Song(ResourceLocation id, List<Chord> chords, double length) {
            this.id = id;
            this.chords = chords;
            this.length = length;
            Double kept = id == null ? null : Progress.get(id);
            this.position = kept != null && kept < length ? kept : Math.random() * length;
        }

        List<Chord> chords() {
            return this.chords;
        }

        /// Where the song is at the given game tick, in seconds.
        double position(long gameTime) {
            if (this.length <= 0.0) return 0.0;
            if (gameTime != this.lastTick) {
                if (this.lastTick != Long.MIN_VALUE) this.position = (this.position + 0.05) % this.length;
                this.lastTick = gameTime;
                if (this.id != null) Progress.put(this.id, this.position);
            }
            return this.position;
        }
    }

    /// Where each song was when a disc last played it, kept for a while: a disc thrown within KEEP_MILLIS picks the
    /// song up there, a later one from a new random place.
    static final class Progress {
        private static final long KEEP_MILLIS = 20_000L;
        private static final Map<ResourceLocation, double[]> POSITIONS = new HashMap<>();

        static Double get(ResourceLocation id) {
            double[] kept = POSITIONS.get(id);
            if (kept == null || System.currentTimeMillis() - (long) kept[1] > KEEP_MILLIS) return null;
            return kept[0];
        }

        static void put(ResourceLocation id, double position) {
            POSITIONS.put(id, new double[]{position, System.currentTimeMillis()});
        }
    }

    /// Notes starting together, and when, in seconds into the loop.
    record Chord(double time, List<Note> notes) {
    }

    /// A note of the song: when it starts (in MIDI ticks), its key, how hard it's played, and its instrument.
    record Note(long tick, int key, int velocity, int program, boolean drum) {
        /// A bass line note: General MIDI basses, or the tuba the disc transcriptions put their bass on.
        boolean bass() {
            return !this.drum && (this.program >= 32 && this.program < 40 || this.program == 58);
        }

        float volume() {
            return 0.35F + 0.65F * this.velocity / 127.0F;
        }
    }

    /// How a note sounds on a note block: the instrument closest to the MIDI one, at a pitch inside its range.
    private record Voice(SoundEvent sound, float pitch) {
        /// The note on its own instrument, or on the given one (not for drums).
        static Voice of(Note note, NoteBlockInstrument on) {
            if (note.drum()) return new Voice(sound(drum(note.key())), 1.0F);
            NoteBlockInstrument instrument = on != null ? on : instrument(note.program());
            // A note block plays an octave either side of its instrument's F#: fold the key in by octaves
            int center = 66 + octaveShift(instrument) * 12;
            int key = note.key();
            while (key < center - 12) key += 12;
            while (key > center + 12) key -= 12;
            return new Voice(sound(instrument), (float) Math.pow(2.0, (key - center) / 12.0));
        }

        /// The instrument's note block sound, heard from NOTE_RANGE blocks (arbalests:disc_note.<instrument> in
        /// sounds.json, on the vanilla file), or the vanilla sound for an instrument it doesn't list.
        private static SoundEvent sound(NoteBlockInstrument instrument) {
            return FAR.computeIfAbsent(instrument, i -> {
                ResourceLocation id = Arbalests.identifierOf("disc_note." + i.getSerializedName());
                return Minecraft.getInstance().getSoundManager().getSoundEvent(id) != null
                        ? SoundEvent.createVariableRangeEvent(id) : i.getSoundEvent().value();
            });
        }

        private static final Map<NoteBlockInstrument, SoundEvent> FAR = new java.util.EnumMap<>(NoteBlockInstrument.class);

        /// The General MIDI program families, on note block instruments.
        private static NoteBlockInstrument instrument(int program) {
            if (program < 8) return NoteBlockInstrument.HARP; // pianos
            if (program == 11 || program == 12) return NoteBlockInstrument.IRON_XYLOPHONE; // vibraphone, marimba
            if (program == 13) return NoteBlockInstrument.XYLOPHONE;
            if (program == 14) return NoteBlockInstrument.CHIME; // tubular bells
            if (program < 16) return NoteBlockInstrument.BELL; // celesta, glockenspiel, music box, dulcimer
            if (program < 24) return NoteBlockInstrument.PLING; // organs, accordions
            if (program < 32) return NoteBlockInstrument.GUITAR;
            if (program < 40) return NoteBlockInstrument.BASS;
            if (program < 56) return NoteBlockInstrument.HARP; // strings, choirs
            if (program < 64) return NoteBlockInstrument.DIDGERIDOO; // brass
            if (program < 80) return NoteBlockInstrument.FLUTE; // reeds, pipes
            if (program < 88) return NoteBlockInstrument.BIT; // synth leads
            if (program == 105) return NoteBlockInstrument.BANJO;
            return NoteBlockInstrument.HARP;
        }

        /// How many octaves each instrument's range sits above (or below) the harp's.
        private static int octaveShift(NoteBlockInstrument instrument) {
            return switch (instrument) {
                case BASS, DIDGERIDOO -> -2;
                case GUITAR -> -1;
                case FLUTE -> 1;
                case BELL, CHIME, XYLOPHONE -> 2;
                default -> 0;
            };
        }

        /// General MIDI drum keys, on the note block drums.
        private static NoteBlockInstrument drum(int key) {
            if (key == 35 || key == 36 || key == 41 || key == 43 || key == 45) return NoteBlockInstrument.BASEDRUM;
            if (key >= 37 && key <= 40) return NoteBlockInstrument.SNARE;
            return NoteBlockInstrument.HAT;
        }
    }

    /// Reads the notes of a standard MIDI file (format 0 or 1). Kept small on purpose: javax.sound.midi isn't in
    /// every Java runtime the game ships with.
    static final class Midi {
        private final byte[] data;
        private int pos;

        private Midi(byte[] data) {
            this.data = data;
        }

        final List<Note> notes = new ArrayList<>();
        /// Ticks per beat, microseconds per beat (the first tempo only), and the tick the longest track ends at.
        private int division = 480;
        private int tempo = 500000;
        long lastTick;

        double secondsPerTick() {
            return this.tempo / 1_000_000.0 / this.division;
        }

        static Midi read(byte[] data) {
            Midi midi = new Midi(data);
            if (midi.u32() != 0x4D546864L) throw new IllegalArgumentException("not a MIDI file");
            int headerEnd = (int) midi.u32() + midi.pos;
            midi.u16(); // format
            int tracks = midi.u16();
            int division = midi.u16();
            if ((division & 0x8000) == 0 && division > 0) midi.division = division; // not SMPTE time
            midi.pos = headerEnd;
            boolean tempoSet = false;
            for (int t = 0; t < tracks && midi.pos + 8 <= data.length; t++) {
                long id = midi.u32();
                int end = (int) Math.min(midi.u32() + midi.pos, data.length);
                if (id == 0x4D54726BL) tempoSet = midi.track(end, tempoSet);
                midi.pos = end;
            }
            return midi;
        }

        private boolean track(int end, boolean tempoSet) {
            List<Note> notes = this.notes;
            int[] programs = new int[16];
            long tick = 0;
            int status = 0;
            while (this.pos < end) {
                tick += this.varLength();
                int b = this.u8();
                if (b == 0xFF || b == 0xF0 || b == 0xF7) { // meta event (with a type byte) or system exclusive
                    int type = b == 0xFF ? this.u8() : -1;
                    // Read the length first: `pos += varLength()` would add it to the position from before the length
                    int length = (int) this.varLength();
                    if (type == 0x51 && length == 3 && !tempoSet) {
                        this.tempo = (this.u8() << 16) | (this.u8() << 8) | this.u8();
                        tempoSet = true;
                        length = 0;
                    }
                    this.pos += length;
                    this.lastTick = Math.max(this.lastTick, tick);
                    continue;
                }
                int d1;
                if (b >= 0x80) {
                    status = b;
                    d1 = this.u8();
                } else {
                    d1 = b; // running status: this byte is already the first data byte
                }
                int channel = status & 0x0F;
                switch (status & 0xF0) {
                    case 0x90 -> {
                        int velocity = this.u8();
                        if (velocity > 0) notes.add(new Note(tick, d1, velocity, programs[channel], channel == 9));
                    }
                    case 0xC0 -> programs[channel] = d1;
                    case 0xD0 -> {
                    }
                    default -> this.u8(); // note off, aftertouch, controller, pitch bend: a second data byte
                }
                this.lastTick = Math.max(this.lastTick, tick);
            }
            return tempoSet;
        }

        private int u8() {
            return this.data[this.pos++] & 0xFF;
        }

        private int u16() {
            return (this.u8() << 8) | this.u8();
        }

        private long u32() {
            return ((long) this.u16() << 16) | this.u16();
        }

        private long varLength() {
            long value = 0;
            int b;
            do {
                b = this.u8();
                value = (value << 7) | (b & 0x7F);
            } while ((b & 0x80) != 0);
            return value;
        }
    }
}
