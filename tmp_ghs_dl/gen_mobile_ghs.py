# -*- coding: utf-8 -*-
import os, glob
from PIL import Image

src = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/resources/ghs'
dst = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/static/images/ghs'
os.makedirs(dst, exist_ok=True)
total = 0
for p in sorted(glob.glob(os.path.join(src, 'GHS*.png'))):
    name = os.path.basename(p)
    im = Image.open(p).convert('RGBA')
    # 白底合成，避免透明底在深色/浅色背景上出现杂边
    bg = Image.new('RGB', im.size, (255, 255, 255))
    bg.paste(im, mask=im.split()[3])
    bg = bg.resize((256, 256), Image.LANCZOS)
    out = os.path.join(dst, name)
    bg.save(out, 'PNG', optimize=True)
    sz = os.path.getsize(out)
    total += sz
    # 校验红色边框存在
    px = bg.load()
    w, h = bg.size
    red = 0; cnt = 0
    for y in range(0, h, 5):
        for x in range(0, w, 5):
            cnt += 1
            r, g, b = px[x, y]
            if r > 150 and g < 90 and b < 90:
                red += 1
    print('%s  %d bytes  red_ratio=%.4f' % (name, sz, red / cnt))
print('TOTAL', total, 'bytes')