"""Makes a simple MIDI version of a disc recording: a melody line (the top voice) and, when it changes, a bass note.

Notes come from Spotify's Basic Pitch model (pip install basic-pitch onnxruntime). The melody is the highest note
starting in each short window, the bass the lowest one under C4. Rhythm is kept in real time (120 bpm, 1 beat = 0.5 s).

    python3 transcribe_disc.py <recording.ogg> <out.mid>
"""
import sys
import mido
from basic_pitch import ICASSP_2022_MODEL_PATH
from basic_pitch.inference import predict

TPB = 480
TEMPO = 500000
WINDOW = 0.06          # notes starting this close together count as one chord
MELODY_MIN = 55        # G3
BASS_MAX = 59          # B3


def main(src, dst):
    _, _, events = predict(src, ICASSP_2022_MODEL_PATH, onset_threshold=0.55, frame_threshold=0.3,
                           minimum_note_length=80, minimum_frequency=40, maximum_frequency=2100)
    events = sorted((float(s), float(e), int(p), float(a)) for s, e, p, a, *_ in events)
    groups, cur = [], []
    for ev in events:
        if cur and ev[0] - cur[0][0] > WINDOW:
            groups.append(cur); cur = []
        cur.append(ev)
    if cur:
        groups.append(cur)

    melody, bass, last_bass = [], [], None
    for g in groups:
        top = max(g, key=lambda e: (e[2], e[3]))
        if top[2] >= MELODY_MIN and top[3] > 0.3:
            melody.append(top)
        low = min(g, key=lambda e: e[2])
        if low[2] <= BASS_MAX and low[2] != last_bass and low is not top:
            bass.append(low); last_bass = low[2]

    mid = mido.MidiFile(ticks_per_beat=TPB)
    meta = mido.MidiTrack(); mid.tracks.append(meta)
    meta.append(mido.MetaMessage('set_tempo', tempo=TEMPO, time=0))
    for channel, program, name, notes in [(0, 73, 'Melody', melody), (1, 58, 'Bass', bass)]:
        tr = mido.MidiTrack(); mid.tracks.append(tr)
        tr.append(mido.MetaMessage('track_name', name=name, time=0))
        tr.append(mido.Message('program_change', channel=channel, program=program, time=0))
        msgs = []
        for s, e, p, a in notes:
            v = int(max(40, min(120, 40 + 90 * a)))
            msgs.append((s, 1, mido.Message('note_on', channel=channel, note=p, velocity=v)))
            msgs.append((min(e, s + 1.5), 0, mido.Message('note_off', channel=channel, note=p, velocity=0)))
        msgs.sort(key=lambda m: (m[0], m[1]))
        now = 0
        for t, _, m in msgs:
            tick = int(round(t * TPB * 1e6 / TEMPO))
            m.time = max(0, tick - now); now += m.time
            tr.append(m)
    mid.save(dst)
    print(f"{dst.split('/')[-1]}: {len(melody)} melody, {len(bass)} bass")


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
