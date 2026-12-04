# -*- coding: utf-8 -*-
import io, os
from PIL import Image

print('PIL ok')
src1 = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/label_preview_visual.html'
src2 = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/label_picker_visual.html'
print('html exist:', os.path.exists(src1), os.path.exists(src2))
print('target dir exist:', os.path.isdir(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/aboutproject/UX_Spec/preview'))