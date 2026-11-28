import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)

start_marker = '    /** 页脚：生产企业信息 + 应急咨询电话 + 二维码 */'
end_marker = '    /** 象形图单独绘制（右上角） */'
i = s.find(start_marker)
j = s.find(end_marker)
assert i > 0 and j > i, 'footer block not found'

new_footer = '''    /** 是否绘制二维码 */
    private boolean showQr(Map<String, Object> editable)
    {
        Object v = editable == null ? null : editable.get("showQrCode");
        return !"false".equals(String.valueOf(v));
    }

    /** 页脚高度（含二维码时按二维码边长 + 间距，否则按提示语单行） */
    private float footerHeight(MsdsLabelDTO dto, Map<String, Object> editable)
    {
        boolean hasQr = showQr(editable) && StringUtils.isNotEmpty(dto.getMsdsQrUrl());
        return hasQr ? (QR_MM + 2f) * MM : 6f * MM;
    }

    /** 页脚：生产企业信息 + 应急咨询电话 + 提示语 + 二维码 */
    private void drawFooter(PDDocument doc, PDPageContentStream cs, Layout L, MsdsLabelDTO dto,
            Map<String, Object> editable, float frameBottom, float cx, float cw) throws IOException
    {
        boolean hasQr = showQr(editable) && StringUtils.isNotEmpty(dto.getMsdsQrUrl());
        float qrSide = QR_MM * MM;
        float leftW = hasQr ? cw - qrSide - 2 * MM : cw;
        float footerTop = frameBottom + footerHeight(dto, editable);

        // 分隔线
        cs.setStrokingColor(C_BLACK);
        cs.setNonStrokingColor(C_BLACK);
        cs.setLineWidth(0.25f * MM);
        cs.addRect(cx, footerTop, cw, 0f);
        cs.stroke();

        // 左侧：生产企业与应急咨询
        L.left = cx;
        L.width = leftW;
        L.cursor = footerTop - 1.2f * MM;

        MsdsLabelDTO.Supplier sup = dto.getSupplier();
        if (sup != null)
        {
            if (StringUtils.isNotEmpty(sup.getName()))
            {
                L.drawText("生产企业：" + sup.getName(), L.font, 2.2f * MM, C_BLACK, leftW, cx, true);
            }
            StringBuilder addr = new StringBuilder();
            if (StringUtils.isNotEmpty(sup.getAddress()))
            {
                addr.append(sup.getAddress());
            }
            if (StringUtils.isNotEmpty(sup.getZipCode()))
            {
                if (addr.length() > 0)
                {
                    addr.append("　");
                }
                addr.append("邮编：").append(sup.getZipCode());
            }
            if (addr.length() > 0)
            {
                L.drawText(addr.toString(), L.font, 2.2f * MM, C_TEXT, leftW, cx, false);
            }
            if (StringUtils.isNotEmpty(sup.getPhone()))
            {
                L.drawText("联系电话：" + sup.getPhone(), L.font, 2.2f * MM, C_TEXT, leftW, cx, false);
            }
            if (StringUtils.isNotEmpty(sup.getEmergencyPhone()))
            {
                L.drawText("应急咨询电话：" + sup.getEmergencyPhone(), L.font, 2.2f * MM, C_DANGER, leftW, cx, false);
            }
        }

        // 4.2.7 提示语（固定文案，与二维码同区）
        String prompt = StringUtils.isNotEmpty(dto.getMsdsPrompt()) ? dto.getMsdsPrompt()
                : "请向供应商索取安全技术说明书";
        L.drawText(prompt, L.font, 1.8f * MM, C_MUTED, leftW, cx, false);

        // 二维码（右下角，完整落在边框内）
        if (hasQr)
        {
            float qrX = cx + cw - qrSide;
            float qrY = frameBottom + 1f * MM;
            try
            {
                QrCodeEncoder.Code code = QrCodeEncoder.encode(dto.getMsdsQrUrl(), QrCodeEncoder.Ecc.M);
                int n = code.size();
                int quiet = 2;
                float module = qrSide / (n + quiet * 2);
                cs.setNonStrokingColor(Color.WHITE);
                cs.addRect(qrX, qrY, qrSide, qrSide);
                cs.fill();
                cs.setNonStrokingColor(Color.BLACK);
                for (int y = 0; y < n; y++)
                {
                    for (int x = 0; x < n; x++)
                    {
                        if (code.isDark(x, y))
                        {
                            float px = qrX + (x + quiet) * module;
                            float py = qrY + (n - 1 - y + quiet) * module;
                            cs.addRect(px, py, module, module);
                            cs.fill();
                        }
                    }
                }
            }
            catch (Exception e)
            {
                log.warn("二维码生成失败：{}", e.getMessage());
            }
        }
    }

'''
s = s[:i] + new_footer + s[j:]

# drawLabel 中的页脚高度改用同一算法
s = s.replace('float footerH = QR_MM * MM + 2 * MM;', 'float footerH = footerHeight(dto, editable);')
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('FOOTER_REWRITTEN footerHeight_refs=', s.count('footerHeight(dto, editable)'), 'old_footer_left=', ('页脚：生产企业信息 + 应急咨询电话 + 二维码' in s))
