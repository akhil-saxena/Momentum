"""Synthesises every Momentum sound effect as a small WAV file. No samples are used: each
sound is built from decaying sine partials and filtered noise, so there is nothing to license."""
import math, random, struct, wave, os, sys, zlib
SR = 22050
# Writes into the app's raw resources unless another folder is given.
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'app', 'src', 'main', 'res', 'raw')
N = dict(C4=261.63, E4=329.63, G4=392.0, A4=440.0, C5=523.25, D5=587.33, E5=659.25, G5=783.99,
         A5=880.0, C6=1046.5, D6=1174.66, E6=1318.51, G6=1567.98)

def silence(dur): return [0.0] * int(SR * dur)
def mix(buf, part, at=0.0, gain=1.0):
    start = int(at * SR)
    if len(buf) < start + len(part): buf.extend([0.0] * (start + len(part) - len(buf)))
    for i, v in enumerate(part): buf[start + i] += v * gain
    return buf

def note(freq, dur, pack):
    """One struck note in the pack's voice."""
    n = int(SR * dur); out = []
    for i in range(n):
        t = i / SR
        if pack == 'soft':        # kalimba-like: warm sine, gentle attack, long tail
            att = min(1.0, t / 0.012)
            v = (math.sin(2*math.pi*freq*t) * math.exp(-t/(dur*0.30))
                 + 0.18*math.sin(2*math.pi*2*freq*t) * math.exp(-t/(dur*0.16))
                 + 0.07*math.sin(2*math.pi*4.07*freq*t) * math.exp(-t/0.035))
        elif pack == 'playful':   # marimba-like: quick attack, bright knock, a small pitch bounce
            att = min(1.0, t / 0.004)
            f = freq * (1 + 0.035*math.exp(-t/0.018))
            v = (math.sin(2*math.pi*f*t) * math.exp(-t/(dur*0.22))
                 + 0.30*math.sin(2*math.pi*3.98*f*t) * math.exp(-t/0.045)
                 + 0.10*math.sin(2*math.pi*9.2*f*t) * math.exp(-t/0.012))
        else:                     # mechanical: a wooden click with a short pitched body
            att = min(1.0, t / 0.0015)
            v = (0.9*math.sin(2*math.pi*freq*0.5*t) * math.exp(-t/0.030)
                 + 0.5*math.sin(2*math.pi*freq*1.5*t) * math.exp(-t/0.014)
                 + 0.35*(random.random()*2-1) * math.exp(-t/0.006))
        out.append(v * att)
    return out

def whoosh(dur, rising, pack):
    """Soft breath of filtered noise whose brightness rises or falls."""
    n = int(SR * dur); out = []; y = 0.0
    for i in range(n):
        p = i / n
        sweep = p if rising else 1 - p
        cutoff = 300 + 2600 * sweep * (1.4 if pack == 'playful' else 1.0)
        a = 1 - math.exp(-2*math.pi*cutoff/SR)
        y += a * ((random.random()*2-1) - y)
        env = math.sin(math.pi * p) ** 1.5
        out.append(y * env * (0.6 if pack == 'mechanical' else 1.0))
    return out

def seq(notes, gap, dur, pack, gains=None):
    buf = []
    for k, name in enumerate(notes):
        mix(buf, note(N[name], dur, pack), at=k*gap, gain=(gains[k] if gains else 1.0))
    return buf

def build(event, pack):
    # crc32, not hash(): Python salts hash() per run, which made every run differ.
    random.seed(zlib.crc32(f'{event}/{pack}'.encode()) & 0xffff)
    short = 0.6 if pack == 'mechanical' else 1.0   # clicks do not ring
    def s(notes, gap, dur, gains=None): return seq(notes, gap, dur*short, pack, gains)
    if event == 'tap':            return s(['G5'], 0, 0.08), 0.20
    if event == 'toggle':         return s(['E6'], 0, 0.10), 0.22
    if event == 'nav':            return s(['C5'], 0, 0.13), 0.24
    if event == 'day_select':     return s(['A5'], 0, 0.15), 0.26
    if event == 'sheet_open':     return mix(whoosh(0.20, True, pack), note(N['G5'], 0.16*short, pack), at=0.07, gain=0.35), 0.22
    if event == 'task_complete':  return s(['E5', 'A5'], 0.085, 0.42), 0.55
    if event == 'task_undo':      return s(['A5', 'E5'], 0.07, 0.26, [0.8, 1.0]), 0.34
    if event == 'habit_step':     return s(['D5'], 0, 0.24), 0.42
    if event == 'habit_done':     return s(['C5', 'E5', 'G5'], 0.075, 0.55), 0.55
    if event == 'goal_logged':    return mix(s(['C5', 'G5'], 0.0, 0.5), note(N['E6'], 0.45*short, pack), at=0.12, gain=0.7), 0.5
    if event == 'created':        return s(['G4', 'D5', 'G5'], 0.065, 0.42, [0.7, 0.85, 1.0]), 0.46
    if event == 'archived':       return mix(whoosh(0.28, False, pack), note(N['G4'], 0.28*short, pack), at=0.05, gain=0.5), 0.30
    if event == 'deleted':        return s(['E4', 'C4'], 0.09, 0.32), 0.42
    if event == 'error':          return s(['A4', 'A4'], 0.11, 0.16), 0.36
    if event == 'streak_milestone': return s(['C5', 'E5', 'G5', 'C6', 'E6'], 0.085, 0.70), 0.60
    if event == 'badge_earned':   return mix(s(['G5', 'C6', 'E6', 'G6'], 0.09, 0.75), s(['C6', 'G6'], 0.0, 0.6), at=0.42, gain=0.5), 0.60
    if event == 'milestone_hit':  return mix(s(['C5', 'G5', 'C6'], 0.10, 0.65), s(['E6'], 0, 0.6), at=0.32, gain=0.8), 0.60
    raise ValueError(event)

EVENTS = ['tap', 'toggle', 'nav', 'day_select', 'sheet_open', 'task_complete', 'task_undo', 'habit_step',
          'habit_done', 'goal_logged', 'created', 'archived', 'deleted', 'error',
          'streak_milestone', 'badge_earned', 'milestone_hit']
total = 0
for pack in ['soft', 'playful', 'mechanical']:
    for event in EVENTS:
        buf, level = build(event, pack)
        peak = max(abs(v) for v in buf) or 1.0
        fade = int(SR * 0.012)
        data = bytearray()
        for i, v in enumerate(buf):
            g = level / peak
            if i > len(buf) - fade: g *= (len(buf) - i) / fade      # no click at the end
            data += struct.pack('<h', int(max(-1, min(1, v * g)) * 32767))
        path = os.path.join(OUT, f'{pack}_{event}.wav')
        with wave.open(path, 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(bytes(data))
        total += len(data)
print(f'{len(EVENTS)*3} files, {total//1024} KB')
