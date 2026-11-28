path = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/util/QrCodeEncoder.java'
src = open(path, encoding='utf-8').read()
anchor = '        size = version * 4 + 17;'
guard = [
'        // 校验内容是否真的放得下（强制版本时尤其重要，避免静默截断）',
'        int neededBits = 4 + (ascii ? 0 : 12) + countBits(version) + raw.length * 8;',
'        if (neededBits > dataCodewords(version, ecc) * 8)',
'        {',
'            throw new IllegalArgumentException("内容长度超出所选版本(ver=" + version + ")的容量");',
'        }',
'',
]
if 'neededBits' not in src:
    src = src.replace(anchor, chr(10).join(guard) + anchor, 1)
    open(path, 'w', encoding='utf-8').write(src)
    print('GUARD_ADDED')
else:
    print('GUARD_ALREADY')
