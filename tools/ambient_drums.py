"""Adds a disc recording's unpitched sounds (footsteps, knocks, scrapes, noises) to its MIDI as a drum track.

Basic Pitch (transcribe_disc.py) only hears pitched notes, so ambient discs like 5, 11 and 13 lose most of what makes
them. This finds the hits in the percussive part of the recording and puts each on a General MIDI drum the player
maps to a note block drum, by how bright it is: low -> bass drum (36), middle -> snare (38), bright -> hi-hat (42).

    python3 ambient_drums.py <recording.ogg> <song.mid> [sensitivity]
"""
import sys
import numpy as np
import librosa
import mido

SR = 22050
HOP = 256
MIN_GAP = 0.12


def main(src, mid_path, sensitivity=0.25):
    y, _ = librosa.load(src, sr=SR, mono=True)
    _, percussive = librosa.effects.hpss(y, margin=3.0)
    strength = librosa.onset.onset_strength(y=percussive, sr=SR, hop_length=HOP)
    onsets = librosa.onset.onset_detect(onset_envelope=strength, sr=SR, hop_length=HOP, units='frames',
                                        wait=int(MIN_GAP * SR / HOP), delta=sensitivity)
    centroid = librosa.feature.spectral_centroid(y=percussive, sr=SR, hop_length=HOP)[0]
    rms = librosa.feature.rms(y=percussive, hop_length=HOP)[0]
    floor = np.percentile(rms, 60)
    peak = rms.max()

    mid = mido.MidiFile(mid_path)
    # Drop an older drum track, if this was run before
    mid.tracks = [t for t in mid.tracks if not any(getattr(m, 'channel', -1) == 9 for m in t)]
    tempo = next((m.tempo for t in mid.tracks for m in t if m.type == 'set_tempo'), 500000)
    tpb = mid.ticks_per_beat

    hits = []
    for f in onsets:
        loud = rms[f:f + 4].max()
        if loud < floor:
            continue
        c = np.median(centroid[f:f + 4])
        key = 36 if c < 1500 else 38 if c < 4000 else 42
        vel = int(np.clip(45 + 80 * loud / peak, 40, 120))
        hits.append((f * HOP / SR, key, vel))

    tr = mido.MidiTrack()
    tr.append(mido.MetaMessage('track_name', name='Ambient', time=0))
    now = 0
    for t, key, vel in hits:
        tick = int(round(t * tpb * 1e6 / tempo))
        tr.append(mido.Message('note_on', channel=9, note=key, velocity=vel, time=max(0, tick - now)))
        now = max(now, tick)
        tr.append(mido.Message('note_off', channel=9, note=key, velocity=0, time=int(tpb / 8)))
        now += int(tpb / 8)
    mid.tracks.append(tr)
    mid.save(mid_path)
    kinds = {k: sum(1 for h in hits if h[1] == k) for k in (36, 38, 42)}
    print(f"{mid_path.split('/')[-1]}: {len(hits)} hits over {len(y)/SR:.0f}s (bass drum {kinds[36]}, snare {kinds[38]}, hi-hat {kinds[42]})")


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2], *(float(a) for a in sys.argv[3:]))
