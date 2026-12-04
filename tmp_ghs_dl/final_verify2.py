# -*- coding: utf-8 -*-
import json, urllib.request, urllib.error

BASE = 'http://localhost:18081'

def call(url, data=None, headers=None):
    req = urllib.request.Request(url, data=data, headers=headers or {})
    try:
        with urllib.request.urlopen(req, timeout=25) as r:
            return r.status, r.read().decode('utf-8', 'replace')
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode('utf-8', 'replace')

def brief(body):
    try:
        j = json.loads(body)
        return 'code=%s msg=%s' % (j.get('code'), j.get('msg'))
    except Exception:
        return body[:120].replace(chr(10), ' ')

print('=== 写接口（移动端不得有写路径）===')
for path in ['/system/msds/label/design',
             '/system/msds/label/print-log',
             '/system/msds/label/elements']:
    st, body = call(BASE + path, b'{}', {'Content-Type': 'application/json'})
    print('  POST %-34s http=%s  %s' % (path, st, brief(body)))

print('')
print('=== PC 端带权限接口（无 token）===')
for path in ['/system/msds/label/preview/3057',
             '/system/msds/label/chemicals',
             '/system/msds/label/pdf/3057']:
    st, body = call(BASE + path)
    print('  GET  %-34s http=%s  %s' % (path, st, brief(body)))

print('')
print('=== 移动端公开只读接口（无 token，应 200 且 code=200）===')
for path in ['/system/msds/label/public/preview/3057',
             '/system/msds/label/public/qr/3057.png']:
    st, body = call(BASE + path)
    print('  GET  %-40s http=%s  %s' % (path, st, brief(body) if 'json' in body[:20] else 'PNG %d bytes' % len(body)))

print('')
print('=== 确认 public 控制器没有暴露任何写方法 ===')
import re
src = open(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/MsdsLabelPublicController.java', encoding='utf-8').read()
print('  @PostMapping/@PutMapping/@DeleteMapping 出现次数:', len(re.findall(r'@(Post|Put|Delete)Mapping', src)))
print('  @PreAuthorize 出现次数:', src.count('@PreAuthorize'))
print('  类上 @Anonymous:', '@Anonymous' in src)
print('  映射路径:', re.findall(r'@GetMapping\("([^"]+)"\)', src))