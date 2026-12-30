import json, math, os, random, subprocess, wave
import numpy as np
from PIL import Image, ImageDraw

A = 'src/main/resources/assets/godweapons'
def path(p):
    os.makedirs(os.path.dirname(f'{A}/{p}'), exist_ok=True); return f'{A}/{p}'
def dump(p, d):
    with open(path(p), 'w', encoding='utf-8') as f: json.dump(d, f, indent=1, ensure_ascii=False)

# Palette texture: 4x4 swatches of 4x4 pixels
COLORS = dict(black=(18,14,22), dark=(38,30,46), gold=(232,180,40), bright=(255,220,90),
              bronze=(150,105,25), glow=(255,248,200), red=(150,30,35), violet=(95,45,140))
rng = random.Random(7)
img = Image.new('RGBA', (16,16), (0,0,0,255)); UV = {}
for i,(name,c) in enumerate(COLORS.items()):
    x, y = i%4*4, i//4*4
    for dx in range(4):
        for dy in range(4):
            s = rng.randint(-10,10) + (10 if dy == 0 else 0)
            img.putpixel((x+dx,y+dy), tuple(max(0,min(255,v+s)) for v in c)+(255,))
    UV[name] = [x+0.5, y+0.5, x+3.5, y+3.5]
img.save(path('textures/item/palette.png'))

def box(color, x, y, w, h, d=2.0, z=None):
    z = 8-d/2 if z is None else z
    return {"from":[x,y,z], "to":[x+w,y+h,z+d],
            "faces":{f:{"uv":UV[color],"texture":"#p"} for f in ['north','south','east','west','up','down']}}
def sym(color, dx, y, w, h, d=2.0):   # mirrored pair around x = 8
    return [box(color, 8+dx, y, w, h, d), box(color, 8-dx-w, y, w, h, d)]

models = {
 'sword': [box('bright',6.5,-8,3,3,3), box('black',7,-5,2,8,2), box('gold',6.8,-2,2.4,1,2.4),
    box('gold',4,3,8,2,3), *sym('bronze',4,4,2,3,2), box('violet',7,3,2,2,3.6),
    box('black',6,5,4,17,1), box('glow',7.5,5,1,18,1.4), *sym('gold',2,5,0.8,16,1.2),
    box('gold',6.5,22,3,2,1.1), box('bright',7.25,24,1.5,3,1)],
 'axe': [box('gold',6.5,-8,3,2,3), box('black',7,-6,2,26,2), box('gold',6.7,-1,2.6,1,2.6),
    box('gold',6.5,12,3,8,3), box('red',7,15,2,2,4), *sym('black',1.5,13,4,6,1.4),
    *sym('black',5.5,11,3,10,1), *sym('gold',8.5,10,1,12,1.2), *sym('bright',7,21,1.5,2,1),
    *sym('bright',7,9,1.5,2,1), box('bright',7.25,20,1.5,5,1.5)],
 'mace': [box('gold',6.5,-8,3,3,3), box('black',7,-5,2,19,2), box('bronze',6.6,4,2.8,1,2.8),
    box('gold',6,13,4,2,4), box('black',4,15,8,8,8), box('gold',3.5,18,9,2,9),
    box('gold',7,14.5,2,9,9), box('violet',6.5,17.5,3,3,10), box('gold',6,23,4,1.5,4),
    box('glow',7,24.5,2,3,2), *sym('bright',4,18,2,2,2)],
 'spear': [box('bright',7.25,-14,1.5,3,1.5), box('black',7.25,-11,1.5,28,1.5),
    box('gold',6.9,-3,2.2,1,2.2), box('gold',6.9,3,2.2,1,2.2), box('gold',6.5,16,3,2,3),
    *sym('gold',1.5,17,3,1.2,1), *sym('bright',3.5,18,1,5,1), box('black',6,18,4,6,1),
    box('glow',7.4,18,1.2,10,1.4), box('gold',6.5,24,3,3,1.1), box('bright',7,27,2,3,1),
    box('glow',7.5,30,1,2,1)],
}
for name, elements in models.items():
    s = 0.45 if name == 'spear' else 0.52
    dump(f'models/item/{name}.json', {"textures":{"p":"godweapons:item/palette","particle":"godweapons:item/palette"},
      "gui_light":"front", "elements":elements, "display":{
        "gui":{"rotation":[0,20,-45],"translation":[-0.5,-0.5,0],"scale":[s,s,s]},
        "ground":{"translation":[0,3,0],"scale":[0.5,0.5,0.5]},
        "fixed":{"rotation":[0,0,-45],"scale":[s,s,s]},
        "thirdperson_righthand":{"rotation":[0,-90,10],"translation":[0,5,0.5],"scale":[0.8,0.8,0.8]},
        "thirdperson_lefthand":{"rotation":[0,90,-10],"translation":[0,5,0.5],"scale":[0.8,0.8,0.8]},
        "firstperson_righthand":{"rotation":[0,-90,-15],"translation":[1.1,4,1.1],"scale":[0.6,0.6,0.6]},
        "firstperson_lefthand":{"rotation":[0,90,15],"translation":[1.1,4,1.1],"scale":[0.6,0.6,0.6]}}})
    dump(f'items/{name}.json', {"model":{"type":"minecraft:model","model":f"godweapons:item/{name}"}})

# Particle textures and icon
for name, core, edge in [('divine_spark',(255,250,210),(255,190,30)), ('void_mote',(8,4,12),(70,35,100))]:
    im = Image.new('RGBA',(8,8),(0,0,0,0))
    for x in range(8):
        for y in range(8):
            d = abs(x-3.5)+abs(y-3.5)
            if d <= 4: im.putpixel((x,y), (core if d <= 2 else edge)+(255,))
    im.save(path(f'textures/particle/{name}.png'))
    dump(f'particles/{name}.json', {"textures":[f"godweapons:{name}"]})
icon = Image.new('RGBA',(128,128),(16,12,20,255)); d = ImageDraw.Draw(icon)
d.rectangle([4,4,123,123], outline=(232,180,40), width=4)
d.polygon([(64,14),(76,36),(72,88),(56,88),(52,36)], fill=(232,180,40))
d.rectangle([36,86,92,96], fill=(255,220,90)); d.rectangle([59,96,69,116], fill=(232,180,40))
icon.save(path('icon.png'))

# Sounds, synthesised from scratch
R = 44100
def t(sec): return np.linspace(0, sec, int(R*sec), False)
def sweep(sec, f0, f1):
    f = np.linspace(f0, f1, int(R*sec)); return np.sin(2*np.pi*np.cumsum(f)/R)
def noise(sec, smooth, seed):
    n = np.random.default_rng(seed).uniform(-1,1,int(R*sec))
    n = np.convolve(n, np.ones(smooth)/smooth, 'same'); return n/np.abs(n).max()
def bell(sec, freqs): return sum(np.sin(2*np.pi*f*t(sec))*np.exp(-t(sec)*(2+i*2)) for i,f in enumerate(freqs))
sounds = {
 'time_freeze': sweep(1.4,1400,180)*np.exp(-t(1.4)*1.5) + 0.6*bell(1.4,[880,1320,1760]),
 'gravity_crush': (sweep(1.6,40,140)+0.5*noise(1.6,200,1))*np.sin(np.pi*t(1.6)/1.6),
 'skyfall': (noise(1.0,20,2)+sweep(1.0,150,900))*np.exp(-t(1.0)*2.2),
 'meteor_strike': (noise(1.2,60,3)+sweep(1.2,110,30))*np.exp(-t(1.2)*4),
 'lightning_spear': noise(1.5,2,4)*np.exp(-t(1.5)*7) + (noise(1.5,120,5)+sweep(1.5,80,35))*np.exp(-t(1.5)*2.5),
 'life_steal': sweep(0.4,300,700)*np.sin(np.pi*t(0.4)/0.4),
 'berserker': np.tanh(3*(sweep(0.45,130,70)+0.4*noise(0.45,30,6)))*np.exp(-t(0.45)*6),
 'shock_absorb': (sweep(0.5,180,60)+0.3*noise(0.5,100,7))*np.exp(-t(0.5)*8),
 'wind_ward': noise(0.7,12,8)*np.sin(np.pi*t(0.7)/0.7),
 'ready': bell(0.9,[1046,1568,2093]),
}
for name, s in sounds.items():
    fade = min(len(s), 400); s[:fade] *= np.linspace(0,1,fade); s[-fade:] *= np.linspace(1,0,fade)
    pcm = (s/np.abs(s).max()*0.8*32767).astype('<i2').tobytes()
    with wave.open('/tmp/s.wav','wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(R); w.writeframes(pcm)
    subprocess.run(['ffmpeg','-y','-loglevel','error','-i','/tmp/s.wav','-c:a','libvorbis','-q:a','4',path(f'sounds/{name}.ogg')], check=True)
dump('sounds.json', {n:{"sounds":[f"godweapons:{n}"]} for n in sounds})

# Language files
def lang(names, lore, extra):
    d = dict(extra)
    for w,n in names.items():
        d[f'item.godweapons.{w}'] = n
        for k,v in zip(['flavor','active','passive','effect'], lore[w]): d[f'lore.godweapons.{w}.{k}'] = v
    return d
names = dict(sword='God Sword', axe='God Axe', mace='God Mace', spear='God Spear')
dump('lang/de_de.json', lang(names, dict(
 sword=['Die Klinge, vor der selbst die Zeit innehält.','Aktiv: Time Freeze (60 s)','Passiv: Life Steal','Im Inventar: Stärke II'],
 axe=['Ihr Gewicht krümmt die Welt um sich.','Aktiv: Gravity Crush (30 s)','Passiv: Berserker','Im Inventar: Resistenz II'],
 mace=['Geschmiedet aus einem gefallenen Stern.','Aktiv: Skyfall (15 s)','Passiv: Shock Absorption, Meteor Strike','Im Inventar: Feuerresistenz'],
 spear=['Der Himmel antwortet auf seinen Wurf.','Aktiv: Lightning Spear (60 s)','Passiv: Wind Resistance','Im Inventar: Schnelligkeit II']), {
 'key.godweapons.ability':'Waffenfähigkeit aktivieren', 'key.category.godweapons.main':'God Weapons',
 'ability.godweapons.time_freeze':'Time Freeze','ability.godweapons.gravity_crush':'Gravity Crush',
 'ability.godweapons.skyfall':'Skyfall','ability.godweapons.lightning_spear':'Lightning Spear',
 'hud.godweapons.ready':'Bereit [%s]','hud.godweapons.cooldown':'Cooldown: %s s',
 'message.godweapons.no_target':'Kein gültiges Ziel anvisiert.',
 'command.godweapons.no_permission':'Dafür brauchst du OP-Rechte.',
 'command.godweapons.given':'%s God Weapon(s) erhalten.'}))
dump('lang/en_us.json', lang(names, dict(
 sword=['The blade before which time itself halts.','Active: Time Freeze (60s)','Passive: Life Steal','In inventory: Strength II'],
 axe=['Its weight bends the world around it.','Active: Gravity Crush (30s)','Passive: Berserker','In inventory: Resistance II'],
 mace=['Forged from a fallen star.','Active: Skyfall (15s)','Passive: Shock Absorption, Meteor Strike','In inventory: Fire Resistance'],
 spear=['The sky answers its call.','Active: Lightning Spear (60s)','Passive: Wind Resistance','In inventory: Speed II']), {
 'key.godweapons.ability':'Activate weapon ability', 'key.category.godweapons.main':'God Weapons',
 'ability.godweapons.time_freeze':'Time Freeze','ability.godweapons.gravity_crush':'Gravity Crush',
 'ability.godweapons.skyfall':'Skyfall','ability.godweapons.lightning_spear':'Lightning Spear',
 'hud.godweapons.ready':'Ready [%s]','hud.godweapons.cooldown':'Cooldown: %ss',
 'message.godweapons.no_target':'No valid target.',
 'command.godweapons.no_permission':'You need operator permissions for this.',
 'command.godweapons.given':'Received %s God Weapon(s).'}))
