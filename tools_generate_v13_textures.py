# Run after the other two generators: overrides armor, totem and shield assets.
import json, random
from PIL import Image, ImageDraw
A='src/main/resources/assets/godweapons'
C={'.':(0,0,0,0),'o':(27,23,26,255),'d':(49,42,45,255),'n':(68,60,63,255),'m':(84,76,80,255),'h':(108,99,104,255),
   'G':(255,215,80,255),'g':(222,165,35,255),'b':(150,103,20,255),'w':(255,244,180,255),
   'k':(25,20,22,255),'E':(60,235,100,255),'e':(20,140,55,255)}
ICONS = {
 'helmet': ["................","................","....oooooooo....","...ohhhGGmmmo...","..ohmmmggmmnno..",
  "..omggggggggno..","..omnnnmmnnndo..","..onn......ndo..","..ogn......ngo..","..ond......ddo..","...oo......oo...",
  "................","................","................","................","................"],
 'chestplate': ["................","..ooo......ooo..",".ogggo....ogggo.",".ohmmgo..ogmnno.",".ohmmmggggmnnno.",".ommommGGmmonno.",
  "..oo.omggmno.oo.","....ohmmmmno....","....ommggnno....","....onngGndo....","....onnmmndo....","....ogggggbo....",
  "....oddddddo....",".....oooooo.....","................","................"],
 'leggings': ["................","....oooooooo....","...ogggGGgggo...","...ohmmggmnno...","...ommmmmnnno...",
  "...omnnoonndo...","...ohno..onno...","...omno..onno...","...oggo..oggo...","...omno..onno...",
  "...onno..ondo...","...onno..ondo...","...oggo..obbo...","....oo....oo....","................","................"],
 'boots': ["................","................","................","................","..oooo....oooo..",
  "..oggo....oggo..","..ohmo....omno..","..ommo....omno..","..ommo....onno..",".oGgmo....omgGo.",
  "ohmmmo....ommnno","onnndo....odnndo",".oooo......oooo.","................","................","................"],
 'totem': ["................",".....kkkkkk.....","....kGGGGGgk....","....kGggggbk....","....kEEggEEk....",
  "....keEggEek....","....kggkkggk....","..kkkbgggggkkk..",".kGGGGkGGkGggbk.",".kggggGkkGggbbk.","..kkbkGggggkkk..",
  "....kkGgggbk....",".....kkggbk.....","......kgbk......",".......kk.......","................"],
}
for name, rows in ICONS.items():
    im=Image.new('RGBA',(16,16))
    for y,row in enumerate(rows):
        assert len(row)==16,(name,y,row)
        for x,ch in enumerate(row): im.putpixel((x,y),C[ch])
    im.save(f'{A}/textures/item/{name}.png')

# Worn armor: netherite-like plates (mottled dark metal, bevels) with gold accents
rng=random.Random(3)
def plate(im,x0,y0,x1,y1):
    for y in range(y0,y1):
        for x in range(x0,x1):
            c = rng.choice('nnnmmd')
            if y==y0: c='h'
            elif y==y1-1 or x==x1-1: c='o'
            elif x==x0: c='m'
            im.putpixel((x,y),C[c])
def line(im,pts,c):
    for p in pts: im.putpixel(p,C[c])
def row(im,x0,x1,y,c='g'): line(im,[(x,y) for x in range(x0,x1)],c)

im=Image.new('RGBA',(64,32))
for f in [(8,0,16,8),(0,8,8,16),(8,8,16,16),(16,8,24,16),(24,8,32,16),      # head
          (20,16,28,20),(16,20,20,32),(20,20,28,32),(28,20,32,32),(32,20,40,32),  # body
          (44,16,48,20),(40,20,44,30),(44,20,48,30),(48,20,52,30),(52,20,56,30),  # arms
          (8,16,12,20),(0,26,4,32),(4,26,8,32),(8,26,12,32),(12,26,16,32)]:       # boots
    plate(im,*f)
for y in range(12,16):               # open face
    for x in range(10,14): im.putpixel((x,y),C['.'])
line(im,[(9,13),(9,14),(9,15),(14,13),(14,14),(14,15)],'d')
row(im,0,32,10); row(im,10,14,11,'b'); line(im,[(11,8),(12,8),(11,9),(12,9),(11,10),(12,10)],'G')  # brow band, crest
line(im,[(11,y) for y in range(0,8)]+[(12,y) for y in range(0,8)],'g')
row(im,20,28,20,'G'); line(im,[(23,22),(24,22),(22,23),(25,23),(23,24),(24,24)],'g'); line(im,[(23,23),(24,23)],'w')
row(im,16,40,29); row(im,23,25,29,'w')                                                  # belt
line(im,[(x,y) for x in (21,26) for y in (21,22)],'b')
row(im,40,56,20,'G'); row(im,40,56,24,'g'); line(im,[(45,17),(46,18),(45,18),(46,17)],'g')  # shoulders
row(im,0,16,26); row(im,4,8,30,'b'); line(im,[(5,31),(6,31)],'G')                        # boot trim and toe
im.save(f'{A}/textures/entity/equipment/humanoid/god.png')

im=Image.new('RGBA',(64,32))
for f in [(4,16,8,20),(0,20,4,29),(4,20,8,29),(8,20,12,29),(12,20,16,29),
          (16,27,20,32),(20,27,28,32),(28,27,32,32),(32,27,40,32)]:
    plate(im,*f)
row(im,16,40,27); line(im,[(23,28),(24,28),(23,29),(24,29)],'G')
row(im,0,16,24,'b'); line(im,[(5,23),(6,23),(5,24),(6,24),(5,25),(6,25)],'G')            # knees
im.save(f'{A}/textures/entity/equipment/humanoid_leggings/god.png')

# Shield with exactly the geometry of the vanilla shield, so the vanilla transforms fit
def uv(i): x,y=i%4*4,i//4*4; return [x+0.5,y+0.5,x+3.5,y+3.5]
def box(i,a,b): return {"from":a,"to":b,"faces":{f:{"uv":uv(i),"texture":"#p"} for f in ['north','south','east','west','up','down']}}
els=[box(0,[-6,-11,1],[6,11,2]), box(1,[-1,-3,-5],[1,3,1]),
     box(2,[-6,9,2],[6,11,2.4]), box(2,[-6,-11,2],[6,-9,2.4]), box(2,[-6,-9,2],[-4,9,2.4]), box(2,[4,-9,2],[6,9,2.4]),
     box(3,[-0.7,-8,2],[0.7,8,2.5]), box(3,[-4,1,2],[4,2.6,2.5]), box(5,[-2,-0.5,2],[2,4,2.9]), box(7,[-1,0.8,2.9],[1,2.8,3.2])]
def t(r,tr=(0,0,0),s=1): return {"rotation":list(r),"translation":list(tr),"scale":[s,s,s]}
normal={"thirdperson_righthand":t((0,90,0),(10,6,-4)),"thirdperson_lefthand":t((0,90,0),(10,6,12)),
  "firstperson_righthand":t((0,180,5),(-10,2,-10),1.25),"firstperson_lefthand":t((0,180,5),(10,0,-10),1.25),
  "gui":t((15,-25,-5),(2,3,0),0.65),"fixed":t((0,180,0),(-2,4,-5),0.5),"ground":t((0,0,0),(4,4,2),0.25)}
blocking=dict(normal, thirdperson_righthand=t((45,135,0),(3.51,11,-2)), thirdperson_lefthand=t((45,135,0),(13.51,3,5)),
  firstperson_righthand=t((0,180,-5),(-15,5,-11),1.25), firstperson_lefthand=t((0,180,-5),(5,5,-11),1.25))
for name,display in [('shield',normal),('shield_blocking',blocking)]:
    json.dump({"textures":{"p":"godweapons:item/palette","particle":"godweapons:item/palette"},"gui_light":"front",
               "elements":els,"display":display}, open(f'{A}/models/item/{name}.json','w'), indent=1)

# Preview sheet for checking the pixel art
def scaled(p,s): 
    i=Image.open(p).convert('RGBA'); return i.resize((i.width*s,i.height*s),Image.NEAREST)
sheet=Image.new('RGBA',(1000,480),(150,150,160,255))
for n,name in enumerate(ICONS): sheet.alpha_composite(scaled(f'{A}/textures/item/{name}.png',10),(n*168+4,8))
h=Image.open(f'{A}/textures/entity/equipment/humanoid/god.png'); l=Image.open(f'{A}/textures/entity/equipment/humanoid_leggings/god.png')
body=Image.new('RGBA',(16,32))
for src,box_,pos in [(l,(4,20,8,32),(4,20)),(l,(4,20,8,32),(8,20)),(l,(20,20,28,32),(4,8)),
    (h,(4,20,8,32),(4,20)),(h,(4,20,8,32),(8,20)),(h,(20,20,28,32),(4,8)),(h,(44,20,48,32),(0,8)),(h,(44,20,48,32),(12,8)),(h,(8,8,16,16),(4,0))]:
    body.alpha_composite(src.crop(box_),pos)
sheet.alpha_composite(body.resize((144,288),Image.NEAREST),(420,185))
sheet.save('/tmp/preview.png')
