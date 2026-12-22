from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
art=Path("art"); png=art/"png"; res=Path("app/src/main/res")
nodpi=res/"drawable-nodpi"; nodpi.mkdir(exist_ok=True)

# resource stickers/avatars at 256px
for p in sorted(png.glob("act_*.png"))+sorted(png.glob("ava_*.png")):
    if p.name in ("ava_empty.png","ava_custom.png") or p.name.startswith("act_") or p.name.startswith("ava_lap"):
        im=Image.open(p).convert("RGBA").resize((256,256),Image.LANCZOS)
        im.save(nodpi/p.name)
        print("res",p.name)

# hero portrait from reference
ref=Image.open(art/"ref_lappland.png").convert("RGB")
# remove black letterbox bars and crop approximately square around the character
crop=ref.crop((0,28,381,408))  # 381 x 380
# scale to 512 square with slight crop
w,h=crop.size
side=min(w,h)
crop=crop.crop(((w-side)//2,0,(w-side)//2+side,side)).resize((512,512),Image.LANCZOS)
# subtle dark vignette on the edges
vign=Image.new("L",(512,512),0); vd=ImageDraw.Draw(vign)
vd.ellipse((-80,-80,592,592),fill=255)
vign=vign.filter(ImageFilter.GaussianBlur(30))
dark=Image.new("RGB",(512,512),(6,5,8))
hero=Image.composite(crop,dark,vign)
# rounded corners with red rim
mask=Image.new("L",(512,512),0); ImageDraw.Draw(mask).rounded_rectangle((0,0,511,511),radius=52,fill=255)
out=Image.new("RGBA",(512,512),(0,0,0,0)); out.paste(hero,(0,0),mask)
d=ImageDraw.Draw(out); d.rounded_rectangle((4,4,507,507),radius=50,outline=(209,16,46,255),width=7)
out.save(nodpi/"lapp_hero.png")
print("hero saved")

# launcher icon from lap1 with opaque dark rounded background
av=Image.open(png/"ava_lap1.png").convert("RGBA")
icon=Image.new("RGBA",(512,512),(0,0,0,0)); bg=Image.new("RGBA",(512,512),(0,0,0,0))
bd=ImageDraw.Draw(bg); bd.rounded_rectangle((0,0,511,511),radius=112,fill=(11,11,15,255))
# red diagonal band
bd.polygon([(330,0),(512,0),(512,120),(170,512),(0,512),(0,390)],fill=(120,10,26,255))
icon=Image.alpha_composite(icon,bg)
av2=av.resize((480,480),Image.LANCZOS); icon.alpha_composite(av2,(16,16))
icon.save(art/"app_icon_512.png")
for name,size in (("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)):
    icon.resize((size,size),Image.LANCZOS).save(res/("mipmap-"+name)/"ic_launcher.png")
print("icons saved")
