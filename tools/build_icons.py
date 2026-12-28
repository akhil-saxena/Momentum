"""Writes every Momentum icon asset from one definition of the mark."""
import math, os, sys
from PIL import Image, ImageDraw, ImageFont
REPO=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PREVIEW=os.path.join(REPO,'build','icon-preview'); os.makedirs(PREVIEW,exist_ok=True)
RES=REPO+'/app/src/main/res'
# Geometry, in the 108-unit adaptive icon viewport
R=26; RING=3.8; MW=3.8; PW=1.2
# Feet sit symmetrically about the centre line (x=54); every part of the mark keeps
# at least 3 units clear of the ring's inner edge.
M=[(40.5,67.5),(48,52),(53.5,59),(60.5,47),(67.5,67.5)]
POLE=[(60.5,47),(60.5,36.0)]
# The pennant: a triangle whose two pole-side corners are square against the pole and whose
# tip alone is rounded. Its top edge starts level with the top of the pole.
PEN_TOP=(60.5,36.0); PEN_BOT=(60.5,42.6); PEN_TIP=(68.2,39.3); PEN_ROUND=1.7
def pen_shape():
    """Returns (a, b): where the straight edges stop either side of the rounded tip."""
    def back(p):
        dx,dy=p[0]-PEN_TIP[0],p[1]-PEN_TIP[1]; n=math.hypot(dx,dy)
        return (PEN_TIP[0]+dx/n*PEN_ROUND, PEN_TIP[1]+dy/n*PEN_ROUND)
    return back(PEN_TOP), back(PEN_BOT)
def pen_path():
    a,b=pen_shape(); f=lambda p:f'{p[0]:.2f},{p[1]:.2f}'
    return f'M{f(PEN_TOP)} L{f(a)} Q{f(PEN_TIP)} {f(b)} L{f(PEN_BOT)} Z'
def pen_points(n=24):
    a,b=pen_shape(); q=[]
    for i in range(n+1):
        t=i/n; q.append(((1-t)**2*a[0]+2*t*(1-t)*PEN_TIP[0]+t*t*b[0], (1-t)**2*a[1]+2*t*(1-t)*PEN_TIP[1]+t*t*b[1]))
    return [PEN_TOP]+q+[PEN_BOT]
DAY=dict(ink='#172E42',leaf='#3F9160',track='#DCEBD3',flag='#E8607A',bg='#FFFEF8',splash='#EEF2E4')
NIGHT=dict(ink='#EAF2EC',leaf='#8FD881',track='#26404F',flag='#E8607A',bg='#172A36',splash='#0E1B24')
pts=lambda p:' '.join(('M' if i==0 else 'L')+f'{x:g},{y:g}' for i,(x,y) in enumerate(p))

def vector(size, body, comment, viewport=108):
    return (f'<?xml version="1.0" encoding="utf-8"?>\n<!-- {comment} -->\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    android:width="{size}dp"\n    android:height="{size}dp"\n    android:viewportWidth="{viewport}"\n    android:viewportHeight="{viewport}">\n{body}</vector>\n')
def mark_xml(c, ring=True, track_alpha=None, ind='    '):
    out=''
    if ring:
        ta=f'\n{ind}    android:strokeAlpha="{track_alpha}"' if track_alpha else ''
        out+=(f'\n{ind}<!-- Ring track: a full circle, radius 26, inside the 66dp safe zone -->\n{ind}<path\n{ind}    android:strokeColor="{c["track"]}"{ta}\n{ind}    android:strokeWidth="{RING}"\n'
              f'{ind}    android:pathData="M54,28 A26,26 0 1 1 54,80 A26,26 0 1 1 54,28"/>\n'
              f'\n{ind}<!-- Progress: three quarters of the ring, clockwise from the top -->\n{ind}<path\n{ind}    android:strokeColor="{c["leaf"]}"\n{ind}    android:strokeWidth="{RING}"\n{ind}    android:strokeLineCap="round"\n'
              f'{ind}    android:pathData="M54,28 A26,26 0 1 1 28,54"/>\n')
    out+=(f'\n{ind}<!-- Summit: the M -->\n{ind}<path\n{ind}    android:strokeColor="{c["ink"]}"\n{ind}    android:strokeWidth="{MW}"\n{ind}    android:strokeLineCap="round"\n{ind}    android:strokeLineJoin="round"\n'
          f'{ind}    android:pathData="{pts(M)}"/>\n'
          f'\n{ind}<!-- Pennant: square against the pole, rounded only at the tip -->\n{ind}<path\n{ind}    android:fillColor="{c["flag"]}"\n'
          f'{ind}    android:pathData="{pen_path()}"/>\n'
          f'\n{ind}<!-- Flag pole on the higher peak, drawn over the straight edge of the pennant -->\n{ind}<path\n{ind}    android:strokeColor="{c["ink"]}"\n{ind}    android:strokeWidth="{PW}"\n{ind}    android:strokeLineCap="round"\n'
          f'{ind}    android:pathData="{pts(POLE)}"/>\n')
    return out
def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True); open(path,'w').write(text)

for q,c,label in [('drawable',DAY,'light'),('drawable-night',NIGHT,'dark')]:
    write(f'{RES}/{q}/ic_launcher_foreground.xml', vector(108, mark_xml(c), f'Launcher icon foreground ({label} theme): the summit-and-flag mark inside the app\'s progress ring.'))
    write(f'{RES}/{q}/ic_launcher_background.xml', vector(108, f'    <path android:fillColor="{c["bg"]}" android:pathData="M0,0h108v108h-108z"/>\n', f'Launcher icon background ({label} theme).'))
    write(f'{RES}/{q}/splash_icon.xml', vector(192, '    <group android:pivotX="54" android:pivotY="54" android:scaleX="0.82" android:scaleY="0.82">'+mark_xml(c, ind='        ')+'    </group>\n', f'Splash screen icon ({label} theme): the launcher mark, scaled to sit inside the splash circle.'))
K=dict(ink='#FF000000',leaf='#FF000000',track='#FF000000',flag='#FF000000')
write(f'{RES}/drawable/ic_launcher_monochrome.xml', vector(108, mark_xml(K, track_alpha='0.3'), 'Single-colour version for themed icons; Android applies the tint, only the alpha matters.'))
Wt=dict(ink='#FFFFFFFF',flag='#FFFFFFFF')
write(f'{RES}/drawable/ic_stat_momentum.xml', vector(24, '    <group android:translateX="-35.75" android:translateY="-34.4">'+mark_xml(Wt, ring=False, ind='        ')+'    </group>\n', 'Status bar icon for notifications: the summit and flag alone, in white (the system tints it).', viewport=36))

# ---- PNGs, drawn at 4x and scaled down
def draw_mark(d, k, ox, oy, c, ring=True):
    """Draws the mark with exact geometry: every stroke is a filled outline, so joins and
    caps are true circles of the stroke's radius (PIL's own wide lines round to whole pixels)."""
    P=lambda x,y:(ox+x*k, oy+y*k)
    def dot(x,y,w,col):
        d.ellipse([P(x-w/2,y-w/2),P(x+w/2,y+w/2)],fill=col)
    def line(p,w,col):
        for (x1,y1),(x2,y2) in zip(p,p[1:]):
            L=math.hypot(x2-x1,y2-y1); nx,ny=-(y2-y1)/L*w/2,(x2-x1)/L*w/2
            d.polygon([P(x1+nx,y1+ny),P(x2+nx,y2+ny),P(x2-nx,y2-ny),P(x1-nx,y1-ny)],fill=col)
        for q in p: dot(q[0],q[1],w,col)
    def arc(a0,a1,w,col):
        n=max(8,int(abs(a1-a0)*1.5)); ang=[math.radians(a0+(a1-a0)*i/n) for i in range(n+1)]
        outer=[P(54+(R+w/2)*math.cos(t),54+(R+w/2)*math.sin(t)) for t in ang]
        inner=[P(54+(R-w/2)*math.cos(t),54+(R-w/2)*math.sin(t)) for t in reversed(ang)]
        d.polygon(outer+inner,fill=col)
    if ring:
        arc(0,360,RING,c['track'])
        arc(-90,180,RING,c['leaf'])
        dot(54,54-R,RING,c['leaf']); dot(54-R,54,RING,c['leaf'])
    line(M,MW,c['ink']); line(POLE,PW,c['ink'])
    d.polygon([P(*q) for q in pen_points()],fill=c['flag'])
    line(POLE,PW,c['ink'])  # the pole is drawn over the pennant's straight edge
def render(size, c, shape, bg=True, ring=True):
    """shape: 'full' (whole 108 canvas), 'square' (visible 72 area, rounded), 'bleed' (visible 72 area, square)."""
    S=size*4; im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    if shape=='full': k=S/108; ox=oy=0
    else: k=S/72; ox=oy=-18*k
    if bg: d.rectangle([0,0,S,S],fill=c['bg'])
    draw_mark(d,k,ox,oy,c,ring)
    if shape=='square':
        m=Image.new('L',(S,S),0); ImageDraw.Draw(m).rounded_rectangle([0,0,S-1,S-1],radius=S*0.22,fill=255); im.putalpha(m)
    return im.resize((size,size),Image.LANCZOS)
for dpi,px in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
    render(px,DAY,'square').save(f'{RES}/mipmap-{dpi}/ic_launcher.png')
render(432,DAY,'full',bg=False).save(f'{RES}/mipmap-xxxhdpi/ic_launcher_foreground.png')
render(512,DAY,'bleed').save(f'{REPO}/store-listing/ic_launcher-playstore.png')

# ---- Play Store feature graphic, 1024 x 500
W,H=1024,500; S=3
fg=Image.new('RGB',(W*S,H*S),DAY['splash']); d=ImageDraw.Draw(fg)
font=RES+'/font/plus_jakarta_sans.ttf'
f1=ImageFont.truetype(font,84*S); f1.set_variation_by_name('ExtraBold')
f2=ImageFont.truetype(font,30*S); f2.set_variation_by_name('Medium')
tile=248; gap=56
tw=max(d.textlength('Momentum',font=f1), d.textlength('Your goals. Your momentum.',font=f2))/S
x0=(W-(tile+gap+tw))/2; y0=(H-tile)/2
from PIL import ImageFilter
sh=Image.new('RGBA',(W*S,H*S),(0,0,0,0)); sd=ImageDraw.Draw(sh)
sd.rounded_rectangle([x0*S,(y0+10)*S,(x0+tile)*S,(y0+tile+10)*S],radius=tile*0.24*S,fill=(23,46,66,46))
fg.paste(sh.filter(ImageFilter.GaussianBlur(14*S)),(0,0),sh.filter(ImageFilter.GaussianBlur(14*S)))
d=ImageDraw.Draw(fg)
d.rounded_rectangle([x0*S,y0*S,(x0+tile)*S,(y0+tile)*S],radius=tile*0.24*S,fill=DAY['bg'])
k=tile*S/72; draw_mark(d,k,x0*S-18*k,y0*S-18*k,DAY)
tx=(x0+tile+gap)*S
d.text((tx,(H/2-8)*S),'Momentum',font=f1,fill=DAY['ink'],anchor='ls')
d.text((tx+3*S,(H/2+40)*S),'Your goals. Your momentum.',font=f2,fill='#5B6B74',anchor='ls')
fg.resize((W,H),Image.LANCZOS).save(f'{REPO}/store-listing/feature-graphic.png')

# ---- preview sheet
sheet=Image.new('RGB',(1420,700),'#E4E9DA'); x=30
for im in [render(420,DAY,'square'),render(420,NIGHT,'square'),render(200,DAY,'square'),render(96,DAY,'square'),render(48,DAY,'square')]:
    sheet.paste(im,(x,30),im); x+=im.size[0]+30
sheet.paste(Image.open(f'{REPO}/store-listing/feature-graphic.png').resize((430,210)),(30,470))
ic=Image.new('RGBA',(210,210),'#3F9160'); dd=ImageDraw.Draw(ic); draw_mark(dd,210/36,-35.75*210/36,-34.4*210/36,dict(ink='#FFFFFF',flag='#FFFFFF'),ring=False); sheet.paste(ic,(490,470))
sheet.save(os.path.join(PREVIEW,'assets-preview.png'))

big=render(900,DAY,'square'); z=Image.new('RGB',(900,900),'#E4E9DA'); z.paste(big,(0,0),big); z.save(os.path.join(PREVIEW,'zoom.png'))
