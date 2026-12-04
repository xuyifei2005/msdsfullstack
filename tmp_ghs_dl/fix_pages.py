import io, json, subprocess, os

BASE = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack"
CUR  = os.path.join(BASE, "wechatapps", "RuoYi-Msds-App", "pages.json")

cur_raw = open(CUR, "rb").read()
print("CUR bytes=%d  CRLF=%d  LF=%d  BOM=%s" % (
    len(cur_raw), cur_raw.count(b"\r\n"), cur_raw.count(b"\n"), cur_raw[:3] == b"\xef\xbb\xbf"))

head_txt = subprocess.check_output(
    ["git", "show", "HEAD:wechatapps/RuoYi-Msds-App/pages.json"],
    cwd=BASE).decode("utf-8")

old = '''  }, {
    "path": "pages/document/detail",'''
new = '''  }, {
    "path": "pages/label/preview",
    "style": {
      "navigationBarTitleText": "危化品标签",
      "navigationStyle": "custom"
    }
  }, {
    "path": "pages/document/detail",'''

assert head_txt.count(old) == 1, head_txt.count(old)
out = head_txt.replace(old, new, 1)

# 校验：语义必须等于当前文件
a = json.loads(out)
b = json.loads(cur_raw.decode("utf-8"))
assert a == b, "spliced file differs semantically from current!"
print("semantic equality with current file: OK")

with io.open(CUR, "w", encoding="utf-8", newline="") as fh:
    fh.write(out)
print("written bytes:", len(out.encode("utf-8")))
