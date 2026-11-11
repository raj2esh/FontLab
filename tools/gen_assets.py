#!/usr/bin/env python3
"""Generates the bundled template and symbol data (original designs; all fonts are the bundled OFL fonts)."""
import json, os
ROOT=os.path.join(os.path.dirname(__file__),'..','app','src','main','assets')
def c(h):  # '#RRGGBB' or '#AARRGGBB' -> signed 32-bit ARGB int as used by android.graphics.Color
    h=h.lstrip('#'); v=int(('FF'+h) if len(h)==6 else h,16); return v-(1<<32) if v>=(1<<31) else v
def grad(colors,angle): return {"colors":[c(x) for x in colors],"angle":angle}
def text(id,name,t,font,size,x,y,color='#FFFFFF',weight=700,**kw):
    d={"type":"text","id":id,"name":name,"text":t,"font":font,"weight":weight,"size":size,"color":c(color),"x":x,"y":y,"align":"CENTER","ls":0,"line":1.1,"rot":0,"opacity":1,"box":0}
    for k,v in kw.items():
        if k in('gradient',): d[k]=grad(*v)
        elif k in('shadow',): d[k]={"c":c(v[0]),"dx":v[1],"dy":v[2],"b":v[3]}
        elif k in('outline','outline2'): d[k]={"c":c(v[0]),"w":v[1]}
        elif k=='glow': d[k]={"c":c(v[0]),"r":v[1]}
        elif k=='depth': d[k]={"c":c(v[0]),"n":v[1],"dx":v[2],"dy":v[3]}
        elif k=='highlight': d[k]=c(v)
        else: d[k]=v
    return d
def shape(id,name,kind,x,y,w,h,fill=None,gradient=None,stroke=None,radius=32,rot=0,opacity=1):
    d={"type":"shape","id":id,"name":name,"kind":kind,"w":w,"h":h,"x":x,"y":y,"rot":rot,"opacity":opacity,"radius":radius}
    if fill: d["fill"]=c(fill)
    if gradient: d["gradient"]=grad(*gradient)
    if stroke: d["stroke"]={"c":c(stroke[0]),"w":stroke[1]}
    return d
def design(id,name,w,h,bg,layers): return {"version":1,"id":id,"name":name,"w":w,"h":h,"background":bg,"layers":layers,"created":0,"updated":0,"template":id}
solid=lambda col:{"type":"solid","color":c(col)}
lin=lambda cols,a:{"type":"linear","gradient":grad(cols,a)}
T=[]  # (category, design)
def add(cat,d): T.append((cat,d))
# ---- Quotes ----
add("Quotes",design("quote_minimal","Minimal quote",1080,1080,solid('#F5EFE6'),[
 text("l1","Quote","The best way to predict\nthe future is to create it.","playfair_display",76,540,500,'#17120F',weight=600,line=1.25),
 shape("l2","Rule","RECT",540,740,120,6,fill='#FF4D8D'),
 text("l3","Author","PETER DRUCKER","poppins_regular",34,540,830,'#17120F',weight=400,ls=0.25)]))
add("Quotes",design("quote_dark","Dark aesthetic quote",1080,1350,lin(['#0B0A14','#1A1033'],90),[
 text("l1","Quote","Stay hungry.\nStay humble.","cormorant_garamond",130,540,560,'#F1EEFF',weight=500,line=1.05),
 text("l2","Author","— unknown","dancing_script",58,540,900,'#A78BFA',weight=600),
 shape("l3","Moon","ELLIPSE",540,230,150,150,fill='#F0ABFC',opacity=0.9)]))
add("Quotes",design("quote_gradient","Gradient quote",1080,1080,lin(['#7C3AED','#EC4899','#F59E0B'],45),[
 text("l1","Quote","Make it\nhappen","abril_fatface",190,540,470,'#FFFFFF',line=0.95,shadow=('#55000000',0,10,24)),
 text("l2","Author","@yourname","poppins_regular",40,540,880,'#FFFFFF',weight=400,ls=0.2,opacity=0.9)]))
add("Quotes",design("quote_editorial","Editorial quote",1080,1350,solid('#121014'),[
 text("l1","Big word","WORDS","bebas_neue",330,540,420,'#FF4D8D',line=0.85),
 text("l2","Quote","have the power to\nchange the world.","playfair_display",70,540,860,'#F5EFE6',weight=500,line=1.2),
 shape("l3","Line","RECT",540,1100,900,3,fill='#F5EFE6',opacity=0.5),
 text("l4","Author","ISSUE 01","poppins_regular",30,540,1180,'#F5EFE6',weight=400,ls=0.4)]))
# ---- Motivational ----
add("Motivational",design("moti_bold","Bold motivation",1080,1920,lin(['#111827','#312E81'],90),[
 text("l1","Line 1","NEVER","anton",320,540,520,'#FFFFFF',line=0.9),text("l2","Line 2","GIVE","anton",320,540,860,'#22D3EE',line=0.9),text("l3","Line 3","UP","anton",320,540,1200,'#FFFFFF',line=0.9),
 text("l4","Tagline","keep going","caveat",110,540,1560,'#F0ABFC',weight=700)]))
add("Motivational",design("moti_sunrise","Sunrise",1080,1080,lin(['#F97316','#EC4899'],70),[
 text("l1","Quote","Today is a\ngood day to\nstart.","lobster",150,540,500,'#FFFFFF',line=1.0,shadow=('#66000000',0,8,18)),
 shape("l2","Sun","ELLIPSE",540,960,220,220,fill='#FFF7ED',opacity=0.85)]))
# ---- Social posts ----
add("Social posts",design("social_launch","Launch announcement",1080,1080,lin(['#0F172A','#7C3AED'],60),[
 text("l1","Kicker","COMING SOON","poppins_bold",44,540,260,'#22D3EE',ls=0.3),
 text("l2","Title","Something\nbig is here","playfair_display",150,540,560,'#FFFFFF',weight=800,line=1.0,gradient=(['#FFFFFF','#E9D5FF'],90)),
 shape("l3","Button","ROUND_RECT",540,880,420,110,fill='#EC4899',radius=55),
 text("l4","Button label","Follow us","poppins_bold",46,540,880,'#FFFFFF')]))
add("Social posts",design("social_sale","Sale post",1080,1350,solid('#FFE14D'),[
 text("l1","Big","SALE","anton",420,540,430,'#111111',line=0.9),
 text("l2","Discount","UP TO 50% OFF","bebas_neue",120,540,780,'#111111'),
 shape("l3","Tag","ROUND_RECT",540,1000,560,110,fill='#111111',radius=20),
 text("l4","Tag text","THIS WEEKEND ONLY","poppins_bold",40,540,1000,'#FFE14D',ls=0.1)]))
# ---- Personal names ----
add("Personal names",design("name_script","Script name",1080,1080,lin(['#1E1B4B','#831843'],60),[
 text("l1","Name","Aarav","pacifico",250,540,520,'#FFFFFF',glow=('#F0ABFC',36),shadow=('#88000000',0,8,16)),
 text("l2","Subtitle","creative","poppins_regular",44,540,720,'#F0ABFC',weight=400,ls=0.6)]))
add("Personal names",design("name_neon","Neon name",1080,1080,solid('#07060F'),[
 text("l1","Name","NEHA","monoton",260,540,540,'#22D3EE',glow=('#22D3EE',46))]))
# ---- Business branding ----
add("Business branding",design("brand_mono","Monogram badge",1080,1080,solid('#0F172A'),[
 shape("l1","Badge","ELLIPSE",540,520,640,640,stroke=('#F59E0B',10),fill=None),
 text("l2","Monogram","FL","cinzel",300,540,500,'#F59E0B',weight=700),
 text("l3","Name","FONTLAB STUDIO","cinzel",56,540,860,'#F8FAFC',weight=500,ls=0.3)]))
add("Business branding",design("brand_clean","Clean wordmark",1080,540,solid('#FFFFFF'),[
 text("l1","Brand","northwind","inter",160,540,230,'#111827',weight=800,ls=-0.03),
 text("l2","Tagline","DESIGN · BUILD · SHIP","space_grotesk",34,540,370,'#6B7280',weight=500,ls=0.35),
 shape("l3","Dot","ELLIPSE",905,196,34,34,fill='#7C3AED')]))
# ---- Gaming names ----
add("Gaming names",design("game_tag","Gamer tag",1080,1080,lin(['#020617','#1E1B4B'],90),[
 text("l1","Tag","SH4DOW","orbitron",190,540,500,'#A855F7',weight=900,glow=('#A855F7',40),outline=('#FFFFFF',3)),
 text("l2","Clan","[ ELITE ]","orbitron",60,540,700,'#22D3EE',weight=700,ls=0.4)]))
add("Gaming names",design("game_3d","3D username",1080,1080,solid('#111111'),[
 text("l1","Name","NOVA","righteous",300,540,520,'#FDE047',depth=('#B45309',14,4,4),outline=('#7C2D12',4))]))
# ---- Event posters ----
add("Event posters",design("event_party","Party poster",1080,1920,lin(['#7C3AED','#DB2777','#F59E0B'],80),[
 text("l1","Title","NIGHT\nPARTY","anton",330,540,560,'#FFFFFF',line=0.9,outline=('#111111',6)),
 shape("l2","Strip","RECT",540,1010,1080,120,fill='#111111'),
 text("l3","Date","SAT · 21 DEC · 9 PM","bebas_neue",90,540,1010,'#FFE14D',ls=0.1),
 text("l4","Place","Skyline Rooftop","dancing_script",110,540,1300,'#FFFFFF',weight=700)]))
add("Event posters",design("event_elegant","Elegant invitation",1240,1754,solid('#F8F1E7'),[
 shape("l1","Frame","RECT",620,877,1100,1500,stroke=('#B08D57',6),fill=None,radius=0),
 text("l2","Kicker","YOU ARE INVITED","cinzel",54,620,420,'#7A5C2E',weight=500,ls=0.3),
 text("l3","Names","Anya & Rohan","dancing_script",230,620,800,'#3B2A14',weight=700),
 text("l4","Details","14 FEBRUARY 2027\nTHE GARDEN HOUSE","cormorant_garamond",70,620,1180,'#3B2A14',weight=600,line=1.4,ls=0.15)]))
# ---- Minimal typography ----
add("Minimal typography",design("min_type","Minimal type",1080,1080,solid('#FAFAFA'),[
 text("l1","Word","less\nis more","inter",200,540,520,'#111111',weight=300,line=1.0,ls=-0.04),
 shape("l2","Dot","ELLIPSE",800,740,40,40,fill='#FF4D8D')]))
add("Minimal typography",design("min_outline","Outline word",1080,1080,solid('#0B0B0F'),[
 text("l1","Word","DESIGN","bebas_neue",340,540,540,'#FFFFFF',outlineOnly=True,outline=('#FFFFFF',3))]))
os.makedirs(os.path.join(ROOT,'templates'),exist_ok=True)
index=[]
for cat,d in T:
    json.dump(d,open(os.path.join(ROOT,'templates',d['id']+'.json'),'w'),ensure_ascii=False,indent=1)
    index.append({"id":d['id'],"category":cat,"name":d['name'],"file":d['id']+'.json'})
json.dump(index,open(os.path.join(ROOT,'templates','index.json'),'w'),ensure_ascii=False,indent=1)
print(len(T),'templates in',len(set(i['category'] for i in index)),'categories')
# ---- symbols ----
S={
 "Aesthetic":[("✦","sparkle four point"),("✧","sparkle outline"),("★","star"),("☆","star outline"),("✨","sparkles"),("❀","flower"),("✿","flower"),("❁","flower"),("☾","moon crescent"),("☽","moon"),("♡","heart outline"),("❥","heart"),("✺","burst"),("✹","star burst"),("๑","dot"),("•","bullet"),("˚","degree"),("ೃ","swirl"),("༄","wave"),("☁","cloud"),("☂","umbrella"),("❝","quote open"),("❞","quote close"),("⌒","arc"),("°","degree"),("♪","note"),("♫","notes"),("⋆","star small"),("✶","six point star"),("❖","diamond")],
 "Minimal":[("·","middle dot"),("—","em dash"),("–","en dash"),("|","bar"),("/","slash"),("\\","backslash"),("○","circle"),("●","dot"),("◦","small circle"),("□","square"),("■","black square"),("▫","small square"),("▪","small black square"),("△","triangle"),("▲","black triangle"),("▽","down triangle"),("◇","diamond"),("◆","black diamond"),("＋","plus"),("−","minus"),("×","times"),("÷","divide"),("…","ellipsis"),("§","section"),("¶","paragraph")],
 "Gaming":[("☠","skull"),("⚔","swords"),("🗡","dagger"),("🛡","shield"),("⚡","bolt"),("🔥","fire"),("💀","skull"),("👑","crown"),("☢","radiation"),("☣","biohazard"),("✪","star circle"),("⌖","target"),("⚑","flag"),("♛","queen"),("♚","king"),("♞","knight"),("♜","rook"),("🎮","controller"),("🏆","trophy"),("💎","gem"),("⛧","pentagram star"),("⚜","fleur"),("☬","khanda")],
 "Cute":[("♥","heart"),("💗","growing heart"),("💖","sparkling heart"),("🌸","blossom"),("🐾","paw"),("🐱","cat"),("🐰","rabbit"),("🌈","rainbow"),("🍓","strawberry"),("🍒","cherry"),("🧸","teddy"),("🎀","ribbon"),("⭐","star"),("🌙","moon"),("☺","smile"),("ʕ•ᴥ•ʔ","bear face"),("(◕‿◕)","happy face"),("(｡♥‿♥｡)","love face"),("ฅ^•ﻌ•^ฅ","cat face"),("ᵔᴥᵔ","dog face"),("✿◕ ‿ ◕✿","flower face")],
 "Professional":[("©","copyright"),("®","registered"),("™","trademark"),("№","number"),("§","section"),("¶","paragraph"),("†","dagger"),("‡","double dagger"),("•","bullet"),("✓","check"),("✔","heavy check"),("✗","cross"),("✘","heavy cross"),("→","right arrow"),("←","left arrow"),("↑","up arrow"),("↓","down arrow"),("€","euro"),("£","pound"),("¥","yen"),("₹","rupee"),("$","dollar"),("¢","cent"),("°","degree"),("%","percent"),("‰","per mille"),("@","at"),("#","hash"),("&","ampersand")],
 "Mathematical":[("±","plus minus"),("∓","minus plus"),("×","times"),("÷","divide"),("≠","not equal"),("≈","approx"),("≡","identical"),("≤","less equal"),("≥","greater equal"),("∞","infinity"),("√","root"),("∛","cube root"),("∑","sum"),("∏","product"),("∫","integral"),("∂","partial"),("∆","delta"),("∇","nabla"),("π","pi"),("θ","theta"),("λ","lambda"),("μ","mu"),("Ω","omega"),("α","alpha"),("β","beta"),("γ","gamma"),("∈","element"),("∉","not element"),("⊂","subset"),("∪","union"),("∩","intersection"),("∀","for all"),("∃","exists"),("∴","therefore"),("∵","because"),("⇒","implies"),("⇔","iff"),("½","half"),("⅓","third"),("¼","quarter"),("²","squared"),("³","cubed")],
 "Decorative":[("【】","lenticular brackets"),("「」","corner brackets"),("『』","white corner brackets"),("〔〕","tortoise brackets"),("《》","double angle"),("〈〉","angle"),("❨❩","ornament parens"),("❪❫","ornament parens"),("⟦⟧","white square brackets"),("⦅⦆","white parens"),("━━━━━━","heavy line"),("═════","double line"),("┈┈┈┈┈","dotted line"),("• • • • •","dots"),("✦ ✦ ✦","sparkle row"),("❖ ❖ ❖","diamond row"),("· · · ✦ · · ·","centered sparkle"),("—— ✦ ——","divider sparkle"),("⋆｡°✩","sparkle trail"),("꧁꧂","ornament"),("❦","leaf"),("❧","rotated leaf"),("☙","reversed leaf"),("✠","maltese"),("♔","white king"),("♕","white queen"),("⚝","outlined star"),("⌘","command"),("☸","wheel"),("❂","sun")],
 "Arrows & Stars":[("➜","arrow"),("➤","arrowhead"),("➔","arrow"),("⟶","long arrow"),("↦","maps to"),("↩","return"),("↪","return right"),("⇨","white arrow"),("➥","curved arrow"),("★","star"),("✯","pinwheel star"),("✰","shadowed star"),("✩","outlined star"),("✫","open star"),("✬","black center star"),("✭","outlined black star"),("✮","heavy outlined star"),("❄","snowflake"),("☀","sun"),("☼","sun"),("♠","spade"),("♣","club"),("♦","diamond"),("♥","heart")]}
sy=[{"category":cat,"items":[{"s":s,"n":n} for s,n in items]} for cat,items in S.items()]
json.dump(sy,open(os.path.join(ROOT,'data','symbols.json'),'w'),ensure_ascii=False,indent=1)
print(sum(len(v) for v in S.values()),'symbols in',len(S),'categories')
