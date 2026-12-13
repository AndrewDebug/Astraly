"""Render the two original Genesis studies as mono PCM and their cover art as PNG."""
import math, wave, array, random, struct, zlib
from pathlib import Path

out = Path(__file__).resolve().parents[1] / 'app/src/main/res/raw'
rate = 22050
for name, roots, notes, tint in [
    ('orbita', [45,41,48,43], [0,7,12,15,19,22,19,12], (170,95,251)),
    ('aurora', [38,45,41,43], [12,19,24,14,17,21,19,7], (76,203,218))
]:
    samples = [0.] * (rate * 36)
    for beat in range(64):
        root = roots[beat // 8 % 4]
        chord = [0,7,12] if beat % 8 == 0 else []
        for pitch in chord + [12 + notes[beat % 8]]:
            hz = 440 * 2 ** ((root + pitch - 69) / 12)
            for i in range(4 * rate):
                t = i / rate
                x = math.tau * hz * t
                env = min(1,t*30) * math.exp(-t*(1.2 if chord else 2)) * min(1,4-t)
                samples[beat * rate // 2 + i] += env * (math.sin(x) + .22*math.sin(2.001*x))
    with wave.open(str(out / (name+'.wav')), 'wb') as f:
        f.setparams((1,2,rate,0,'NONE',''))
        f.writeframes(array.array('h',(int(24500*math.tanh(s*.33)) for s in samples)).tobytes())

    def chunk(tag, data):
        return struct.pack('>I',len(data))+tag+data+struct.pack('>I',zlib.crc32(tag+data))
    rng = random.Random(name)
    pixels = bytearray()
    for y in range(400):
        pixels.append(0)
        for x in range(400):
            r = math.hypot(x-200,y-212)
            halo = math.exp(-abs(r-112)/54)
            light = halo*(.24 if r<110 else .91)+.55*math.exp(-abs(y-155-x*.24)/4)
            sparkle = rng.randrange(65,177) if rng.random()<.002 else 0
            pixels.extend(min(255,int(12+c*light)+sparkle) for c in tint)
    (out / (name+'_cover.png')).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',400,400,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(pixels))+chunk(b'IEND',b''))
