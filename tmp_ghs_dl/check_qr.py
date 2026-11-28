import fitz, zxingcpp
from PIL import Image

doc = fitz.open('tmp_ghs_dl/final_single.pdf')
page = doc[0]
# 标签 100x100mm；二维码在右下角，取右下 1/3 区域裁剪
rect = page.rect
clip = fitz.Rect(rect.width*0.62, rect.height*0.62, rect.width, rect.height)
pix = page.get_pixmap(dpi=300, clip=clip)
pix.save('tmp_ghs_dl/qr_crop.png')
img = Image.open('tmp_ghs_dl/qr_crop.png')
res = zxingcpp.read_barcode(img)
print('QR_DECODE:', (res.text if res else None), '| format:', (res.format if res else None))
if res:
    print('QR_CONTENT_MATCHES_EXPECTED:', res.text == 'http://localhost:3000/msds/detail/3057')
doc.close()
