"""Makes a simple MIDI version of a recording: a melody line and, now and then, a bass note.

Note starts come from onset detection; each note's pitch is the constant-Q bin with the most energy summed over its
first harmonics (so a strong overtone doesn't win over the note itself), taken in a melody range and a bass range.
"""
import sys
import numpy as np
import librosa
import mido

SR = 22050
HOP = 256
BINS_PER_OCTAVE = 12
FMIN = librosa.note_to_hz('C1')
N_BINS = 12 * 7          # C1..B7
MELODY = (librosa.note_to_midi('C4'), librosa.note_to_midi('C7'))
BASS = (librosa.note_to_midi('C2'), librosa.note_to_midi('B3'))
HARMONICS = [1, 2, 3, 4, 5]
MIN_GAP = 0.09           # seconds between note starts
TEMPO = 500000           # 120 bpm: 1 beat = 0.5 s
TPB = 480


def salience(C):
    """Energy of each pitch summed over its harmonics, lowered a little for each harmonic up."""
    S = np.zeros_like(C)
    for k, h in enumerate(HARMONICS):
        shift = int(round(12 * np.log2(h)))
        S[:C.shape[0] - shift] += C[shift:] * (0.8 ** k)
    return S


def transcribe(path, out):
    y, _ = librosa.load(path, sr=SR, mono=True)
    harmonic = librosa.effects.harmonic(y, margin=2.0)
    C = np.abs(librosa.cqt(harmonic, sr=SR, hop_length=HOP, fmin=FMIN, n_bins=N_BINS, bins_per_octave=BINS_PER_OCTAVE))
    S = salience(C)
    midi0 = librosa.hz_to_midi(FMIN)
    onsets = librosa.onset.onset_detect(y=y, sr=SR, hop_length=HOP, backtrack=False, units='frames',
                                        wait=int(MIN_GAP * SR / HOP), delta=0.07)
    frames = S.shape[1]
    bounds = list(onsets) + [frames]
    rms = librosa.feature.rms(y=y, hop_length=HOP)[0]
    loud_floor = np.percentile(rms, 30)

    def best(seg, lo, hi):
        a, b = int(lo - midi0), int(hi - midi0) + 1
        prof = seg[a:b]
        i = int(np.argmax(prof))
        return int(lo + i), float(prof[i]), float(np.median(prof))

    events = []  # (start_s, end_s, key, velocity, track)
    last_bass = None
    for n, start in enumerate(onsets):
        end = bounds[n + 1]
        # Look at the start of the note, after the attack
        a, b = start + 2, min(end, start + 12)
        if b <= a:
            continue
        # What starts here: energy that rose at this onset, so notes held from before (pads, drones) don't win
        before = C[:, max(0, start - 6):max(1, start - 1)].mean(axis=1)
        rise = np.maximum(C[:, a:b].mean(axis=1) - before, 0.0)
        seg = salience(rise[:, None])[:, 0]
        if rms[start:b].max() < loud_floor:
            continue
        t0, t1 = start * HOP / SR, end * HOP / SR
        key, peak, med = best(seg, *MELODY)
        if peak > 2.5 * med:
            vel = int(np.clip(50 + 70 * rms[start:b].max() / rms.max(), 40, 120))
            events.append((t0, t1, key, vel, 0))
        bkey, bpeak, bmed = best(seg, *BASS)
        if bpeak > 3.0 * bmed and bkey != last_bass and bpeak > 0.6 * peak:
            events.append((t0, t1, bkey, 70, 1))
            last_bass = bkey

    mid = mido.MidiFile(ticks_per_beat=TPB)
    meta = mido.MidiTrack(); mid.tracks.append(meta)
    meta.append(mido.MetaMessage('set_tempo', tempo=TEMPO, time=0))
    for track, (channel, program, name) in enumerate([(0, 11, 'Melody'), (1, 32, 'Bass')]):
        tr = mido.MidiTrack(); mid.tracks.append(tr)
        tr.append(mido.MetaMessage('track_name', name=name, time=0))
        tr.append(mido.Message('program_change', channel=channel, program=program, time=0))
        msgs = []
        for t0, t1, key, vel, tk in events:
            if tk != track:
                continue
            dur = min(t1 - t0, 1.5)
            msgs.append((t0, 1, mido.Message('note_on', channel=channel, note=key, velocity=vel)))
            msgs.append((t0 + dur * 0.95, 0, mido.Message('note_off', channel=channel, note=key, velocity=0)))
        msgs.sort(key=lambda m: (m[0], m[1]))
        now = 0
        for t, _, m in msgs:
            tick = int(round(t * TPB * 1e6 / TEMPO))
            m.time = max(0, tick - now)
            now += m.time
            tr.append(m)
    mid.save(out)
    mel = sum(1 for e in events if e[4] == 0)
    bas = len(events) - mel
    print(f"{out.split('/')[-1]}: {len(y)/SR:.0f}s, {mel} melody notes, {bas} bass notes")


if __name__ == '__main__':
    transcribe(sys.argv[1], sys.argv[2])
