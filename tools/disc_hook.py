"""Cuts a disc's transcription (from transcribe_disc.py) down to its most recognisable phrase, to be looped (its rhythm kept).

The phrase is the run of melody notes that comes back most often in the song (allowing a few wrong notes, since the
transcription isn't exact), preferring longer phrases and ones that actually move around. Bass notes that start with
the phrase's notes are kept, sparser.

    python3 disc_hook.py <full.mid> <hook.mid>
"""
import sys
import numpy as np
import mido

LENGTHS = [24, 16, 12]
MIN_DISTINCT = 4
TEMPO = 500000


def notes(mid, track):
    out, now = [], 0
    for msg in mid.tracks[track]:
        now += msg.time
        if msg.type == 'note_on' and msg.velocity > 0:
            out.append((now, msg.note, msg.velocity))
    return out


def best_phrase(pitches):
    p = np.array(pitches)
    n = len(p)
    best = None
    for L in LENGTHS:
        if n < 2 * L:
            continue
        windows = np.lib.stride_tricks.sliding_window_view(p, L)
        tolerance = L // 4
        for i in range(len(windows)):
            w = windows[i]
            if len(set(w.tolist())) < MIN_DISTINCT:
                continue
            mismatches = (windows != w).sum(axis=1)
            hits = np.flatnonzero(mismatches <= tolerance)
            # Count non-overlapping repeats only
            count, last = 0, -L
            for h in hits:
                if h - last >= L:
                    count += 1
                    last = h
            closeness = -mismatches[hits].mean()
            # A long phrase that comes back a few times beats a short riff that comes back a lot
            score = (min(count, 4) * L, L, closeness)
            if count >= 2 and (best is None or score > best[0]):
                best = (score, i, L)
    if best is None:  # nothing repeats: take the opening
        L = min(16, n)
        return 0, L, 1
    return best[1], best[2], best[0][0] // best[2]


def main(src, dst):
    mid = mido.MidiFile(src)
    melody = notes(mid, 1)
    bass = notes(mid, 2) if len(mid.tracks) > 2 else []
    start, L, count = best_phrase([n[1] for n in melody])
    phrase = melody[start:start + L]
    t0 = phrase[0][0]
    t_end = melody[start + L][0] if start + L < len(melody) else phrase[-1][0] + mid.ticks_per_beat
    kept_bass = [b for b in bass if t0 <= b[0] < t_end]
    # Sparser: at most one bass note a beat
    sparse, last = [], None
    for b in kept_bass:
        if last is None or b[0] - last >= mid.ticks_per_beat:
            sparse.append(b); last = b[0]
    kept_bass = sparse

    out = mido.MidiFile(ticks_per_beat=mid.ticks_per_beat)
    meta = mido.MidiTrack(); out.tracks.append(meta)
    meta.append(mido.MetaMessage('set_tempo', tempo=TEMPO, time=0))
    # Airy, like wind past the spinning disc: flute for the melody, a low tuba (didgeridoo in game) for the bass.
    # The meta track's end marks where the loop wraps around.
    meta.append(mido.MetaMessage('end_of_track', time=t_end - t0))
    for channel, program, name, events in [(0, 73, 'Melody', phrase), (1, 58, 'Bass', kept_bass)]:
        tr = mido.MidiTrack(); out.tracks.append(tr)
        tr.append(mido.MetaMessage('track_name', name=name, time=0))
        tr.append(mido.Message('program_change', channel=channel, program=program, time=0))
        ends = [t for t, _, _ in phrase[1:]] + [t_end]
        msgs = []
        for t, key, vel in events:
            nxt = min([e for e in ends if e > t], default=t + mid.ticks_per_beat)
            msgs.append((t - t0, 1, mido.Message('note_on', channel=channel, note=key, velocity=vel)))
            msgs.append((t - t0 + int((nxt - t) * 0.95), 0, mido.Message('note_off', channel=channel, note=key, velocity=0)))
        msgs.sort(key=lambda m: (m[0], m[1]))
        now = 0
        for t, _, m in msgs:
            m.time = max(0, t - now)
            now += m.time
            tr.append(m)
    out.save(dst)
    secs = (t_end - t0) / mid.ticks_per_beat * TEMPO / 1e6
    print(f"{dst.split('/')[-1]}: {L} notes from note {start} ({secs:.1f}s), repeats {count}x, {len(kept_bass)} bass")


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
