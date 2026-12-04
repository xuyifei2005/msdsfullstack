package com.ruoyi.web.controller.system;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsLabelDTO;
import com.ruoyi.system.service.IMsdsLabelService;
import com.ruoyi.system.util.QrCodeEncoder;

/**
 * 危化品标签 · 移动端公开只读 Controller
 *
 * <p>PC 端标签接口（/system/msds/label/**）全部带 @PreAuthorize('system:msds:label:*')，
 * 小程序注册用户没有 BS 菜单权限，直接调会 403，因此手机端另开一个只读入口。</p>
 *
 * <p>本控制器只暴露只读能力：
 * <ul>
 *   <li>GET /system/msds/label/public/preview/{msdsId} 标签预览 DTO（锁定区 + 合规校验）</li>
 *   <li>GET /system/msds/label/public/qr/{msdsId}.png     MSDS 二维码 PNG</li>
 * </ul>
 *
 * <p>约束：
 * <ul>
 *   <li>装配走 buildLabelReadOnly —— 要素缺失或规则版本过期时只推导、不写 msds_label_element，
 *       避免匿名请求产生写库副作用；</li>
 *   <li>不提供任何写操作（编辑方案 / 打印留痕 / 导出 PDF 均在 PC 端，走权限与配额体系）。</li>
 * </ul>
 *
 * @author ruoyi
 * @date 2026-11-28
 */
@RestController
@RequestMapping("/system/msds/label/public")
@Anonymous
public class MsdsLabelPublicController extends BaseController
{
    /** 二维码 PNG 边长（像素） */
    private static final int QR_PIXELS = 320;

    /** 二维码静区（模块数） */
    private static final int QR_QUIET = 4;

    @Autowired
    private IMsdsLabelService msdsLabelService;

    /**
     * 标签预览（移动端只读，不落库）
     */
    @GetMapping("/preview/{msdsId}")
    public AjaxResult preview(@PathVariable("msdsId") Long msdsId,
            @RequestParam(required = false) Long templateId)
    {
        return success(msdsLabelService.buildLabelReadOnly(msdsId, templateId));
    }

    /**
     * MSDS 二维码 PNG（内容与 PDF 中一致：sys_config.msds.label.qr.base + msdsId）
     */
    @GetMapping("/qr/{msdsId}.png")
    public void qrPng(@PathVariable("msdsId") Long msdsId, HttpServletResponse response) throws IOException
    {
        MsdsLabelDTO dto = msdsLabelService.buildLabelReadOnly(msdsId, null);
        String content = dto.getMsdsQrUrl();
        if (StringUtils.isEmpty(content))
        {
            throw new ServiceException("二维码内容未配置（sys_config.msds.label.qr.base）");
        }

        byte[] png = renderQrPng(content);
        response.setContentType("image/png");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Cache-Control", "max-age=300");
        response.setContentLength(png.length);
        response.getOutputStream().write(png);
        response.getOutputStream().flush();
    }

    /**
     * 二维码渲染：复用自研 QrCodeEncoder（零第三方依赖），用 BufferedImage 输出 PNG
     */
    private byte[] renderQrPng(String content) throws IOException
    {
        QrCodeEncoder.Code code = QrCodeEncoder.encode(content, QrCodeEncoder.Ecc.M);
        int n = code.size();
        int total = n + QR_QUIET * 2;
        double scale = (double) QR_PIXELS / total;
        int cell = Math.max(1, (int) Math.floor(scale));
        int size = cell * total;

        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try
        {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, size, size);
            g.setColor(Color.BLACK);
            for (int y = 0; y < n; y++)
            {
                for (int x = 0; x < n; x++)
                {
                    if (code.isDark(x, y))
                    {
                        g.fillRect((x + QR_QUIET) * cell, (y + QR_QUIET) * cell, cell, cell);
                    }
                }
            }
        }
        finally
        {
            g.dispose();
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
