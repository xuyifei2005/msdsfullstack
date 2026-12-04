# -*- coding: utf-8 -*-
import io, os

base = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl'
parts = ['label_preview_tpl.txt', 'label_preview_script.txt', 'label_preview_style.txt']
chunks = [io.open(os.path.join(base, p), encoding='utf-8').read() for p in parts]
content = ''.join(chunks)

out = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/pages/label/preview.vue'
os.makedirs(os.path.dirname(out), exist_ok=True)
io.open(out, 'w', encoding='utf-8', newline='').write(content)
print('WROTE', out, len(content))

api = '''import request from '@/utils/request'

// 移动端标签预览（公开只读，匿名可访问）
export function getLabelPublicPreview(msdsId, templateId) {
  return request({
    url: '/system/msds/label/public/preview/' + msdsId,
    method: 'get',
    params: templateId ? { templateId } : {}
  })
}

// 标签候选化学品检索（复用公共检索接口，游客受配额限制）
export function searchPublicMsds(query) {
  return request({
    url: '/system/msds/public/list',
    method: 'get',
    params: query
  })
}
'''
api_out = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/api/msds/label.js'
os.makedirs(os.path.dirname(api_out), exist_ok=True)
io.open(api_out, 'w', encoding='utf-8', newline='').write(api)
print('WROTE', api_out, len(api))