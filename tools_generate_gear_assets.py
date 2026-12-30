import json, os, subprocess, wave
import numpy as np
from PIL import Image, ImageDraw
R_ = 'src/main/resources'; A = f'{R_}/assets/godweapons'
def path(p):
    os.makedirs(os.path.dirname(p), exist_ok=True); return p
def load(p): return json.load(open(p, encoding='utf-8')) if os.path.exists(p) else None
def dump(p, d):
    with open(path(p), 'w', encoding='utf-8') as f: json.dump(d, f, indent=1, ensure_ascii=False)
K, D, G, L, W = (16,12,20,255), (40,32,50,255), (232,180,40,255), (255,222,95,255), (255,248,205,255)

def icon(name, draw):
    im = Image.new('RGBA', (16,16), (0,0,0,0)); draw(ImageDraw.Draw(im)); im.save(path(f'{A}/textures/item/{name}.png'))
    dump(f'{A}/models/item/{name}.json', {"parent":"minecraft:item/generated","textures":{"layer0":f"godweapons:item/{name}"}})
    dump(f'{A}/items/{name}.json', {"model":{"type":"minecraft:model","model":f"godweapons:item/{name}"}})
def helmet(d):
    d.rectangle([2,3,13,12], fill=K, outline=G); d.rectangle([5,8,10,13], fill=(0,0,0,0)); d.line([7,1,7,6], fill=L, width=2)
def chest(d):
    d.polygon([(1,2),(5,2),(7,4),(10,2),(14,2),(14,7),(12,7),(12,14),(3,14),(3,7),(1,7)], fill=K, outline=G)
    d.polygon([(7,6),(10,8),(7,11),(5,8)], fill=L)
def legs(d):
    d.polygon([(3,2),(12,2),(13,14),(9,14),(8,7),(7,7),(6,14),(2,14)], fill=K, outline=G); d.line([3,4,12,4], fill=L)
def boots(d):
    for x in (1,9):
        d.rectangle([x,5,x+4,13], fill=K, outline=G); d.rectangle([x,11,x+5,13], fill=K, outline=G); d.line([x+1,7,x+3,7], fill=L)
def carrot(d):
    d.polygon([(2,14),(8,5),(11,8)], fill=G); d.line([4,12,9,7], fill=W); d.line([10,6,13,2], fill=D, width=2); d.line([10,5,9,1], fill=K, width=2)
def apple(d):
    d.ellipse([2,4,13,14], fill=G, outline=K); d.ellipse([4,6,7,9], fill=W); d.line([8,4,9,1], fill=K, width=2); d.polygon([(9,3),(13,1),(12,4)], fill=D)
def totem(d):
    d.rectangle([5,1,10,7], fill=G, outline=K); d.point([(6,3),(9,3)], fill=K); d.rectangle([1,8,14,10], fill=G, outline=K)
    d.rectangle([5,8,10,14], fill=D, outline=G); d.line([7,10,8,12], fill=L)
for n, f in dict(helmet=helmet, chestplate=chest, leggings=legs, boots=boots, carrot=carrot, apple=apple, totem=totem).items(): icon(n, f)

# Worn armor textures (vanilla 64x32 layout)
dump(f'{A}/equipment/god.json', {"layers":{k:[{"texture":"godweapons:god"}] for k in ['humanoid','humanoid_leggings']}})
def panel(d, box, trim=True):
    x0,y0,x1,y1 = box; d.rectangle([x0,y0,x1-1,y1-1], fill=K)
    if trim: d.rectangle([x0,y0,x1-1,y1-1], outline=G)
im = Image.new('RGBA', (64,32), (0,0,0,0)); d = ImageDraw.Draw(im)
for b in [(8,0,16,8),(0,8,8,16),(8,8,16,16),(16,8,24,16),(24,8,32,16),                      # head
          (20,16,28,20),(16,20,20,32),(20,20,28,32),(28,20,32,32),(32,20,40,32),            # body
          (44,16,48,20),(40,20,44,30),(44,20,48,30),(48,20,52,30),(52,20,56,30),            # arms
          (8,16,12,20),(0,27,4,32),(4,27,8,32),(8,27,12,32),(12,27,16,32)]:                 # boots
    panel(d, b)
d.rectangle([10,12,13,15], fill=(0,0,0,0)); d.polygon([(23,23),(26,26),(23,29),(21,26)], fill=L)
im.save(path(f'{A}/textures/entity/equipment/humanoid/god.png'))
im = Image.new('RGBA', (64,32), (0,0,0,0)); d = ImageDraw.Draw(im)
for b in [(4,16,8,20),(0,20,4,29),(4,20,8,29),(8,20,12,29),(12,20,16,29),(16,27,20,32),(20,27,28,32),(28,27,32,32),(32,27,40,32)]:
    panel(d, b)
im.save(path(f'{A}/textures/entity/equipment/humanoid_leggings/god.png'))

# 3D shield, using the weapon palette
def uv(i): x, y = i%4*4, i//4*4; return [x+0.5, y+0.5, x+3.5, y+3.5]
def box(i, a, b): return {"from":a,"to":b,"faces":{f:{"uv":uv(i),"texture":"#p"} for f in ['north','south','east','west','up','down']}}
elements = [box(0,[2,-3,7],[14,19,8]), box(2,[2,18,6.8],[14,20,8.2]), box(2,[2,-4,6.8],[14,-2,8.2]),
    box(2,[1,-3,6.8],[3,19,8.2]), box(2,[13,-3,6.8],[15,19,8.2]), box(3,[7,0,8],[9,16,8.6]),
    box(3,[4,9,8],[12,11,8.6]), box(5,[6,8,8],[10,12,9.2]), box(1,[7,5,3],[9,11,7])]
def shield(name, third, first):
    dump(f'{A}/models/item/{name}.json', {"textures":{"p":"godweapons:item/palette","particle":"godweapons:item/palette"},
      "gui_light":"front","elements":elements,"display":{
      "thirdperson_righthand":third,"thirdperson_lefthand":third,
      "firstperson_righthand":first,"firstperson_lefthand":first,
      "gui":{"rotation":[0,-20,0],"scale":[0.65,0.65,0.65]},
      "ground":{"translation":[0,3,0],"scale":[0.4,0.4,0.4]},"fixed":{"scale":[0.7,0.7,0.7]}}})
shield('shield', {"rotation":[0,90,0],"translation":[0,0,0],"scale":[0.7,0.7,0.7]},
                 {"rotation":[0,180,0],"translation":[0,-1,0],"scale":[0.65,0.65,0.65]})
shield('shield_blocking', {"rotation":[0,45,0],"translation":[0,3,0],"scale":[0.75,0.75,0.75]},
                 {"rotation":[0,180,-5],"translation":[-3,2,-2],"scale":[0.7,0.7,0.7]})
dump(f'{A}/items/shield.json', {"model":{"type":"minecraft:condition","property":"minecraft:using_item",
    "on_false":{"type":"minecraft:model","model":"godweapons:item/shield"},
    "on_true":{"type":"minecraft:model","model":"godweapons:item/shield_blocking"}}})

# Item tags make the normal enchantments available
def tag(kind, name, values):
    p = f'{R_}/data/minecraft/tags/{kind}/{name}.json'
    old = (load(p) or {}).get('values', [])
    dump(p, {"replace":False,"values":old + [v for v in values if v not in old]})
for name, item in [('head_armor','helmet'),('chest_armor','chestplate'),('leg_armor','leggings'),('foot_armor','boots')]:
    tag('item', name, [f'godweapons:{item}'])
tag('item', 'enchantable/durability', ['godweapons:shield'])
dump(f'{R_}/data/godweapons/damage_type/shockwave.json', {"message_id":"godweapons.shockwave","scaling":"never","exhaustion":0.1})
for name in ['bypasses_armor','bypasses_shield','bypasses_enchantments','bypasses_resistance','bypasses_cooldown']:
    tag('damage_type', name, ['godweapons:shockwave'])

# Sounds
S = 44100
def t(s): return np.linspace(0, s, int(S*s), False)
def sweep(s, a, b): return np.sin(2*np.pi*np.cumsum(np.linspace(a, b, int(S*s)))/S)
def noise(s, k):
    n = np.convolve(np.random.default_rng(k).uniform(-1,1,int(S*s)), np.ones(k)/k, 'same'); return n/np.abs(n).max()
sounds = {
 'sonic_boom': np.tanh(3*(sweep(1.5,300,45)+0.6*noise(1.5,40)))*np.exp(-t(1.5)*2),
 'shockwave': (sweep(1.0,120,35)+noise(1.0,150))*np.exp(-t(1.0)*4),
 'double_jump': sweep(0.3,250,650)*np.exp(-t(0.3)*8)+0.3*noise(0.3,10)*np.exp(-t(0.3)*10),
 'totem': sum(sweep(2.0,f,f*1.5) for f in (330,415,494))*np.sin(np.pi*t(2.0)/2.0),
}
all_sounds = load(f'{A}/sounds.json')
for name, s in sounds.items():
    s[:300] *= np.linspace(0,1,300); s[-300:] *= np.linspace(1,0,300)
    with wave.open('/tmp/s.wav','wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(S); w.writeframes((s/np.abs(s).max()*26000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg','-y','-loglevel','error','-i','/tmp/s.wav','-c:a','libvorbis',path(f'{A}/sounds/{name}.ogg')], check=True)
    all_sounds[name] = {"sounds":[f"godweapons:{name}"]}
dump(f'{A}/sounds.json', all_sounds)

names = dict(helmet='God Helmet', chestplate='God Chestplate', leggings='God Leggings', boots='God Boots',
             shield='God Shield', carrot='God Karotte', apple='God Apfel', totem='God Totem')
for lang, lore, extra in [
 ('de_de', ['+10 Herzen','Wirft 15 % des Schadens zurück','Keine Verlangsamung durch Spinnweben und Seelensand',
   'Doppelsprung mit der Sprungtaste','Regeneration I, 5 % Ausweichchance, Schockwelle','Volle Sättigung, kurze Regeneration',
   'Heilt Gebrechen und verleiht göttliche Kraft','Bewahrt dich in der Hand vor dem Tod'],
  {'key.godweapons.sonic_boom':'Sonic Boom (volle Rüstung)','key.godweapons.shockwave':'Schild-Schockwelle',
   'ability.godweapons.sonic_boom':'Sonic Boom','ability.godweapons.shockwave':'Schockwelle',
   'death.attack.godweapons.shockwave':'%1$s wurde von einer Schockwelle erfasst',
   'death.attack.godweapons.shockwave.player':'%1$s wurde von der Schockwelle von %2$s erfasst',
   'command.godweapons.given':'%s God-Item(s) erhalten.'}),
 ('en_us', ['+10 hearts','Reflects 15% of damage taken','No slowdown from cobwebs and soul sand','Double jump with the jump key',
   'Regeneration I, 5% evasion, shockwave','Full food and saturation, short regeneration','Cleanses ailments and grants divine power',
   'Saves you from death while held'],
  {'key.godweapons.sonic_boom':'Sonic boom (full armor)','key.godweapons.shockwave':'Shield shockwave',
   'ability.godweapons.sonic_boom':'Sonic Boom','ability.godweapons.shockwave':'Shockwave',
   'death.attack.godweapons.shockwave':'%1$s was caught in a shockwave',
   'death.attack.godweapons.shockwave.player':'%1$s was caught in the shockwave of %2$s',
   'command.godweapons.given':'Received %s God item(s).'})]:
    d = load(f'{A}/lang/{lang}.json')
    for (k, v), text in zip(names.items(), lore):
        d[f'item.godweapons.{k}'] = v if lang == 'de_de' else v.replace('Karotte','Carrot').replace('Apfel','Apple')
        d[f'lore.godweapons.{k}'] = text
    d.update(extra); dump(f'{A}/lang/{lang}.json', d)
