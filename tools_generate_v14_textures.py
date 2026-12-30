# Run last. Armor and elytra use the game's own textures plus a gold overlay; no Mojang files are copied.
import json, os
from PIL import Image, ImageDraw
A='src/main/resources/assets/godweapons'; D='src/main/resources/data/minecraft/tags/item'
G=(222,165,35,255); L=(255,215,80,255); W=(255,244,180,255); B=(150,103,20,255)
K=(22,18,24,255); N=(62,52,70,255); S=(235,225,200,255); E=(0,0,0,0)
def path(p): os.makedirs(os.path.dirname(p), exist_ok=True); return p
def dump(p,d):
    with open(path(p),'w',encoding='utf-8') as f: json.dump(d,f,indent=1,ensure_ascii=False)
def new(w=16,h=16):
    im=Image.new('RGBA',(w,h),E); return im, ImageDraw.Draw(im)
def save(im,p): im.save(path(f'{A}/textures/{p}.png'))
def px(im,pts,c):
    for p in pts: im.putpixel(p,c)

# --- inventory icons: vanilla netherite / elytra icon + accent layer
ACCENTS={
 'helmet':  ([(7,4),(8,4),(7,5),(8,5)], [(5,6),(6,6),(9,6),(10,6)]),
 'chestplate':([(7,6),(8,6),(7,7),(8,7)], [(3,3),(4,3),(11,3),(12,3),(6,5),(9,5),(6,11),(7,11),(8,11),(9,11)]),
 'leggings':([(7,3),(8,3)], [(5,3),(6,3),(9,3),(10,3),(5,8),(10,8)]),
 'boots':   ([(4,8),(11,8)], [(3,8),(5,8),(10,8),(12,8)]),
 'elytra':  ([(7,3),(8,3)], [(5,3),(6,4),(10,3),(9,4),(5,6),(10,6)]),
}
for name,(bright,gold) in ACCENTS.items():
    im,_=new(); px(im,bright,L); px(im,gold,G); save(im,f'item/{name}_trim')
    base='minecraft:item/elytra' if name=='elytra' else f'minecraft:item/netherite_{name}'
    dump(f'{A}/models/item/{name}.json',{"parent":"minecraft:item/generated",
         "textures":{"layer0":base,"layer1":f"godweapons:item/{name}_trim"}})
    dump(f'{A}/items/{name}.json',{"model":{"type":"minecraft:model","model":f"godweapons:item/{name}"}})

# --- worn: netherite layers + gold overlay (64x32 vanilla layout)
def layers(*n): return [{"texture":t} for t in n]
dump(f'{A}/equipment/god.json',{"layers":{k:layers('minecraft:netherite','godweapons:god_trim') for k in ['humanoid','humanoid_leggings']}})
dump(f'{A}/equipment/god_elytra.json',{"layers":{"wings":layers('minecraft:elytra','godweapons:god_trim')}})
def row(im,x0,x1,y,c=G): px(im,[(x,y) for x in range(x0,x1)],c)
im,_=new(64,32)
row(im,0,32,9); px(im,[(11,8),(12,8),(11,9),(12,9)],L)                  # crown band
px(im,[(x,y) for x in (11,12) for y in range(0,8)],G)                   # crest
row(im,20,28,20,L); px(im,[(23,22),(24,22),(22,23),(25,23),(23,24),(24,24)],G); px(im,[(23,23),(24,23)],W)
row(im,32,40,20,L); px(im,[(x,y) for x in (35,36) for y in range(22,28)],B)
row(im,40,56,20,L); row(im,40,56,23)                                    # shoulders
row(im,0,16,29); px(im,[(5,30),(6,30),(5,31),(6,31)],L)                 # boots
save(im,'entity/equipment/humanoid/god_trim')
im,_=new(64,32)
row(im,16,40,27); px(im,[(23,28),(24,28)],L); row(im,0,16,24,B); px(im,[(5,23),(6,23),(5,25),(6,25)],L); px(im,[(5,24),(6,24)],W)
save(im,'entity/equipment/humanoid_leggings/god_trim')
im,d=new(64,32)
for x0 in (24,36):                       # inner and outer face of the wing (10x20 at y=2)
    row(im,x0+1,x0+9,3,L)
    for i in range(4): d.line([(x0+2+i*2,5),(x0+2+i,11+i)], fill=G)
    px(im,[(x0+4,4),(x0+5,4)],W)
save(im,'entity/equipment/wings/god_trim')

# --- bow and crossbow, drawn with the vanilla orientation: limbs toward top left, arrow tip top left
STAVE=[(12,1),(7,1),(3,3),(1,7),(1,12)]
def weapon(cross, pull=None, ammo=None):
    im,d=new()
    mid = 0 if pull is None else pull
    string=[(12,1),(6+mid,6+mid),(1,12)]
    d.line(string, fill=S)
    if cross:
        d.line([(5,5),(13,13)], fill=K, width=3); d.line([(5,5),(12,12)], fill=N); px(im,[(12,13),(13,13),(13,12)],G)
    d.line([(x+1,y+1) for x,y in STAVE], fill=K); d.line(STAVE, fill=G)
    px(im,[(12,1),(1,12),(3,3)],L); px(im,[(2,5),(5,2)],B)
    if not cross: px(im,[(3,6),(4,5),(5,4),(6,3)],K)
    if ammo:
        tail=min(12,7+mid) if ammo=='arrow' else 11
        d.line([(3,3),(tail,tail)], fill=W if ammo=='arrow' else (200,60,50,255))
        px(im,[(2,2),(3,2),(2,3)],L)
        px(im,[(tail+1,tail),(tail,tail+1)],K)
    return im
FRAMES={'bow':weapon(False),'bow_pulling_0':weapon(False,1,'arrow'),'bow_pulling_1':weapon(False,2,'arrow'),
 'bow_pulling_2':weapon(False,3,'arrow'),'crossbow':weapon(True),'crossbow_pulling_0':weapon(True,1),
 'crossbow_pulling_1':weapon(True,2),'crossbow_pulling_2':weapon(True,4),'crossbow_arrow':weapon(True,4,'arrow'),
 'crossbow_firework':weapon(True,4,'rocket')}
for n,im in FRAMES.items():
    save(im,f'item/{n}')
    dump(f'{A}/models/item/{n}.json',{"parent":"minecraft:item/crossbow" if n.startswith('cross') else "minecraft:item/bow",
         "textures":{"layer0":f"godweapons:item/{n}"}})
def m(n): return {"type":"minecraft:model","model":f"godweapons:item/{n}"}
dump(f'{A}/items/bow.json',{"model":{"type":"minecraft:condition","property":"minecraft:using_item","on_false":m('bow'),
  "on_true":{"type":"minecraft:range_dispatch","property":"minecraft:use_duration","scale":0.05,"fallback":m('bow_pulling_0'),
    "entries":[{"threshold":0.65,"model":m('bow_pulling_1')},{"threshold":0.9,"model":m('bow_pulling_2')}]}}})
dump(f'{A}/items/crossbow.json',{"model":{"type":"minecraft:select","property":"minecraft:charge_type",
  "cases":[{"when":"arrow","model":m('crossbow_arrow')},{"when":"rocket","model":m('crossbow_firework')}],
  "fallback":{"type":"minecraft:condition","property":"minecraft:using_item","on_false":m('crossbow'),
    "on_true":{"type":"minecraft:range_dispatch","property":"minecraft:crossbow/pull","fallback":m('crossbow_pulling_0'),
      "entries":[{"threshold":0.58,"model":m('crossbow_pulling_1')},{"threshold":1.0,"model":m('crossbow_pulling_2')}]}}}})

for f in ['textures/entity/equipment/humanoid/god.png','textures/entity/equipment/humanoid_leggings/god.png']:
    if os.path.exists(f'{A}/{f}'): os.remove(f'{A}/{f}')

# --- enchantments, damage type, texts
def tag(p,v):
    old=json.load(open(p))['values'] if os.path.exists(p) else []
    dump(p,{"replace":False,"values":old+[x for x in v if x not in old]})
tag(f'{D}/enchantable/bow.json',['godweapons:bow']); tag(f'{D}/enchantable/crossbow.json',['godweapons:crossbow'])
tag(f'{D}/enchantable/durability.json',['godweapons:bow','godweapons:crossbow','godweapons:elytra'])
tag(f'{D}/enchantable/equippable.json',['godweapons:elytra'])
dump('src/main/resources/data/godweapons/damage_type/laser.json',{"message_id":"godweapons.laser","scaling":"never","exhaustion":0.1})
for n in ['bypasses_armor','bypasses_shield','bypasses_enchantments','bypasses_resistance','bypasses_cooldown']:
    tag(f'src/main/resources/data/minecraft/tags/damage_type/{n}.json',['godweapons:laser'])
for lang,de in [('de_de',True),('en_us',False)]:
    p=f'{A}/lang/{lang}.json'; t=json.load(open(p,encoding='utf-8'))
    def s(k,a,b): t[k]=a if de else b
    s('item.godweapons.bow','God Bow','God Bow'); s('item.godweapons.crossbow','God Crossbow','God Crossbow')
    s('item.godweapons.elytra','God Elytra','God Elytra')
    for w,lines in [('bow',[('Sein Pfeil kennt kein Hindernis.','His arrow knows no obstacle.'),('Aktiv: Explosionspfeil (40 s), zerstört Blöcke','Active: Explosive arrow (40s), breaks blocks'),('Immer mit Stärke VI','Always Power VI'),('Treffer verursachen Hunger','Hits cause Hunger')]),
                    ('crossbow',[('Gleißendes Gold, lautlos und sicher.','Blazing gold, swift and sure.'),('Aktiv: Goldener Laser (45 s)','Active: Golden laser (45s)'),('Geschosse brennen immer','Projectiles always burn'),('Laser: Lähmung und Gift','Laser: freeze and poison')])]:
        for k,(a,b) in zip(['flavor','active','passive','effect'],lines): s(f'lore.godweapons.{w}.{k}',a,b)
    s('lore.godweapons.boots','Dash nach vorne per Taste (15 s)','Forward dash on a key (15s)')
    s('lore.godweapons.elytra','+5 Rüstung, Raketenschub per Taste (15 s)','+5 armor, rocket boost on a key (15s)')
    s('key.godweapons.dash','Dash (God Boots)','Dash (God Boots)'); s('key.godweapons.rocket','Raketenschub (God Elytra)','Rocket boost (God Elytra)')
    s('ability.godweapons.dash','Dash','Dash'); s('ability.godweapons.rocket','Raketenschub','Rocket Boost')
    s('ability.godweapons.explosive_arrow','Explosionspfeil','Explosive Arrow'); s('ability.godweapons.golden_laser','Goldener Laser','Golden Laser')
    s('message.godweapons.not_flying','Nur beim Gleiten möglich.','Only while gliding.')
    s('death.attack.godweapons.laser','%1$s wurde von einem goldenen Laser getroffen','%1$s was hit by a golden laser')
    s('death.attack.godweapons.laser.player','%1$s wurde vom Laser von %2$s getroffen','%1$s was hit by the laser of %2$s')
    dump(p,t)

sheet=Image.new('RGBA',(800,170),(150,150,160,255))
for i,(n,im) in enumerate(FRAMES.items()):
    sheet.alpha_composite(im.resize((144,144),Image.NEAREST) if False else im.resize((80,80),Image.NEAREST),((i%10)*80,40))
sheet.resize((1600,340),Image.NEAREST).save('/tmp/bows.png')
