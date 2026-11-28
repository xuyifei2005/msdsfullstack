package com.ruoyi.web.controller.system;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.service.IMsdsLabelPdfService;

/**
 * 危化品标签 PDF Controller（导出 / 批量拼版 / 归档）
 *
 * @author ruoyi
 * @date 2026-11-28
 */
@RestController
@RequestMapping("/system/msds/label/pdf")
public class MsdsLabelPdfController extends BaseController
{
    @Autowired
    private IMsdsLabelPdfService msdsLabelPdfService;

    /**
     * 导出单个标签 PDF（浏览器直接下载 / 预览）
     */
    @PreAuthorize("@ss.hasPermi('system:msds:label:export')")
    @GetMapping("/{msdsId}")
    public void exportSingle(@PathVariable("msdsId") Long msdsId,
            @RequestParam(required = false) Long templateId,
            @RequestParam(required = false, defaultValue = "false") boolean warnConfirmed,
            HttpServletResponse response) throws IOException
    {
        byte[] pdf = msdsLabelPdfService.buildSinglePdf(msdsId, templateId, new HashMap<String, Object>(),
                warnConfirmed);
        writePdf(response, pdf, "MSDS" + msdsId + "_标签.pdf");
    }

    /**
     * 批量拼版 PDF（a4=A4 多标签拼版，roll=卷标连续纸）
     */
    @PreAuthorize("@ss.hasPermi('system:msds:label:export')")
    @PostMapping("/batch")
    public void exportBatch(@RequestBody Map<String, Object> body, HttpServletResponse response) throws IOException
    {
        List<Long> ids = new ArrayList<>();
        Object raw = body.get("msdsIds");
        if (raw instanceof List)
        {
            for (Object o : (List<?>) raw)
            {
                ids.add(Long.valueOf(String.valueOf(o)));
            }
        }
        Long templateId = body.get("templateId") == null ? null : Long.valueOf(String.valueOf(body.get("templateId")));
        String mode = body.get("mode") == null ? "a4" : String.valueOf(body.get("mode"));
        boolean warn = Boolean.parseBoolean(String.valueOf(body.get("warnConfirmed")));
        Map<String, Object> editable = editableOf(body);
        byte[] pdf = msdsLabelPdfService.buildBatchPdf(ids, templateId, editable, mode, warn);
        writePdf(response, pdf, "标签拼版_" + mode + ".pdf");
    }

    /**
     * 生成并归档
     */
    @PreAuthorize("@ss.hasPermi('system:msds:label:export')")
    @PostMapping("/archive")
    public AjaxResult archive(@RequestBody Map<String, Object> body)
    {
        Long msdsId = body.get("msdsId") == null ? null : Long.valueOf(String.valueOf(body.get("msdsId")));
        Long templateId = body.get("templateId") == null ? null : Long.valueOf(String.valueOf(body.get("templateId")));
        boolean warn = Boolean.parseBoolean(String.valueOf(body.get("warnConfirmed")));
        Map<String, Object> record = msdsLabelPdfService.archive(msdsId, templateId, editableOf(body), warn);
        return AjaxResult.success(record);
    }

    /**
     * 归档列表
     */
    @PreAuthorize("@ss.hasPermi('system:msds:label:export')")
    @GetMapping("/archive/list")
    public TableDataInfo archiveList(@RequestParam(required = false) Long msdsId,
            @RequestParam(required = false) String productName)
    {
        Map<String, Object> query = new HashMap<>();
        query.put("msdsId", msdsId);
        query.put("productName", productName);
        List<Map<String, Object>> list = msdsLabelPdfService.listArchive(query);
        return getDataTable(list);
    }

    /**
     * 下载归档文件
     */
    @PreAuthorize("@ss.hasPermi('system:msds:label:export')")
    @GetMapping("/archive/{id}/download")
    public void downloadArchive(@PathVariable("id") Long id, HttpServletResponse response) throws IOException
    {
        String path = msdsLabelPdfService.resolveArchivePath(id);
        if (path == null)
        {
            throw new ServiceException("归档文件不存在或已被清理");
        }
        byte[] data = Files.readAllBytes(Paths.get(path));
        String name = path.substring(path.lastIndexOf('/') + 1);
        writePdf(response, data, name);
    }

    private Map<String, Object> editableOf(Map<String, Object> body)
    {
        Map<String, Object> editable = new HashMap<>();
        Object raw = body.get("editable");
        if (raw instanceof Map)
        {
            editable.putAll((Map<String, Object>) raw);
        }
        for (String key : new String[] { "batchNo", "productionDate", "shift", "containerNo", "extraNote",
                "showQrCode" })
        {
            if (body.containsKey(key))
            {
                editable.put(key, body.get(key));
            }
        }
        return editable;
    }

    private void writePdf(HttpServletResponse response, byte[] data, String fileName) throws IOException
    {
        response.setContentType("application/pdf");
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replace("+", "%20");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        response.setContentLength(data.length);
        OutputStream os = response.getOutputStream();
        os.write(data);
        os.flush();
    }
}
