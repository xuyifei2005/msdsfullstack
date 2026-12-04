# -*- coding: utf-8 -*-
import io

IFACE = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/IMsdsLabelService.java'
IMPL  = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelServiceImpl.java'

def rw(p, fn):
    t = io.open(p, encoding='utf-8').read()
    t2 = fn(t)
    assert t2 != t, 'no change: ' + p
    io.open(p, 'w', encoding='utf-8', newline='').write(t2)

def fix_iface(t):
    old = """    public MsdsLabelDTO buildLabel(Long msdsId, Long templateId);"""
    new = """    public MsdsLabelDTO buildLabel(Long msdsId, Long templateId);

    /**
     * 装配标签预览数据（只读，不落库）
     *
     * <p>用于移动端公开只读接口：要素缺失或规则版本过期时只推导、不写 msds_label_element，
     * 避免匿名请求产生写库副作用。</p>
     *
     * @param msdsId MSDS 主键
     * @param templateId 模板 ID，为空时取系统默认模板
     * @return 标签装配结果
     */
    public MsdsLabelDTO buildLabelReadOnly(Long msdsId, Long templateId);"""
    assert old in t
    return t.replace(old, new, 1)

rw(IFACE, fix_iface)
print('IFACE OK')