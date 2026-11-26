package com.ruoyi.system.pay;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 微信虚拟支付「消息推送」报文解析器
 *
 * <p>微信把 xpay_* 事件通过小程序「消息推送」通道推给开发者服务器，数据格式可选
 * XML 或 JSON（由 MP 后台配置决定），本类把两种格式统一摊平成「点号路径 → 文本」，
 * 上层只管取值，不必关心格式差异。</p>
 *
 * <p>取值用两套方法：</p>
 * <ul>
 *   <li>{@link #get(String)} 精确路径，例如 {@code WeChatPayInfo.MchOrderNo}</li>
 *   <li>{@link #getAny(String)} 按叶子名全局找，例如 {@code MchOrderNo}；
 *       官方文档里同一语义在不同事件中挂在不同层级，用叶子名取更稳</li>
 * </ul>
 *
 * <p>XML 解析已关闭 DTD 与外部实体，避免 XXE。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public class MsdsWxPushPayload
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /** 是否 JSON 格式 */
    private final boolean json;

    /** 点号路径 → 文本值 */
    private final Map<String, String> values = new LinkedHashMap<>();

    private MsdsWxPushPayload(boolean json)
    {
        this.json = json;
    }

    /**
     * 解析推送报文
     *
     * @param body 报文原文（XML 或 JSON）
     * @return 解析结果
     */
    public static MsdsWxPushPayload parse(String body)
    {
        if (body == null || body.trim().isEmpty())
        {
            throw new IllegalArgumentException("推送报文为空");
        }
        String text = body.trim();
        if (text.startsWith("{"))
        {
            MsdsWxPushPayload payload = new MsdsWxPushPayload(true);
            try
            {
                payload.collectJson(OBJECT_MAPPER.readTree(text), "");
            }
            catch (Exception e)
            {
                throw new IllegalArgumentException("推送报文不是合法 JSON");
            }
            return payload;
        }
        MsdsWxPushPayload payload = new MsdsWxPushPayload(false);
        payload.collectXml(text);
        return payload;
    }

    /**
     * 从原始报文里取出加密体（安全模式下的 Encrypt 字段）
     *
     * @param body 报文原文
     * @return 密文，XML 或 JSON 都支持；没有则返回 null
     */
    public static String extractEncrypt(String body)
    {
        if (body == null)
        {
            return null;
        }
        int start = body.indexOf("<Encrypt>");
        if (start >= 0)
        {
            int end = body.indexOf("</Encrypt>", start);
            if (end > start)
            {
                return body.substring(start + "<Encrypt>".length(), end).trim();
            }
        }
        int json = body.indexOf("\"Encrypt\"");
        if (json >= 0)
        {
            int colon = body.indexOf(':', json);
            if (colon > 0)
            {
                int quote1 = body.indexOf('"', colon);
                if (quote1 > 0)
                {
                    int quote2 = body.indexOf('"', quote1 + 1);
                    if (quote2 > quote1)
                    {
                        return body.substring(quote1 + 1, quote2).trim();
                    }
                }
            }
        }
        return null;
    }

    public boolean isJson()
    {
        return json;
    }

    /** 按精确点号路径取值 */
    public String get(String path)
    {
        return values.get(path);
    }

    /** 按叶子名全局取值（忽略层级） */
    public String getAny(String name)
    {
        if (name == null)
        {
            return null;
        }
        for (Map.Entry<String, String> entry : values.entrySet())
        {
            String key = entry.getKey();
            int index = key.lastIndexOf('.');
            String leaf = index >= 0 ? key.substring(index + 1) : key;
            if (leaf.equalsIgnoreCase(name))
            {
                return entry.getValue();
            }
        }
        return null;
    }

    /** 按叶子名取长整型，解析不了返回 0 */
    public long getLongAny(String name)
    {
        String value = getAny(name);
        if (value == null || value.trim().isEmpty())
        {
            return 0L;
        }
        try
        {
            return Long.parseLong(value.trim());
        }
        catch (NumberFormatException e)
        {
            return 0L;
        }
    }

    /** 按叶子名取整型，解析不了返回 0 */
    public int getIntAny(String name)
    {
        return (int) getLongAny(name);
    }

    /**
     * 生成推送应答体，格式跟随推送格式（XML 推 XML，JSON 推 JSON）
     *
     * @param extra 额外字段，例如 iOS 退款问询的 IosRefundQueryResponse
     * @return 应答报文
     */
    public String ack(Map<String, Object> extra)
    {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ErrCode", 0);
        payload.put("ErrMsg", "success");
        if (extra != null)
        {
            payload.putAll(extra);
        }
        if (json)
        {
            try
            {
                return OBJECT_MAPPER.writeValueAsString(payload);
            }
            catch (Exception e)
            {
                return "{\"ErrCode\":0,\"ErrMsg\":\"success\"}";
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<xml>");
        appendXml(sb, payload);
        sb.append("</xml>");
        return sb.toString();
    }

    /**
     * 生成失败应答（ErrCode 非 0，微信会按 2/4/8/16… 重推，最多 15 次）
     *
     * @param msg 失败原因
     */
    public String ackFail(String msg)
    {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("ErrCode", 1);
        payload.put("ErrMsg", msg == null ? "fail" : msg);
        if (json)
        {
            try
            {
                return OBJECT_MAPPER.writeValueAsString(payload);
            }
            catch (Exception e)
            {
                return "{\"ErrCode\":1}";
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<xml>");
        appendXml(sb, payload);
        sb.append("</xml>");
        return sb.toString();
    }

    /** JSON 摊平 */
    private void collectJson(JsonNode node, String path)
    {
        if (node == null)
        {
            return;
        }
        if (node.isObject())
        {
            Iterator<String> names = node.fieldNames();
            while (names.hasNext())
            {
                String name = names.next();
                collectJson(node.get(name), path.isEmpty() ? name : path + "." + name);
            }
        }
        else if (node.isArray())
        {
            for (int i = 0; i < node.size(); i++)
            {
                collectJson(node.get(i), path + "." + i);
            }
        }
        else if (!path.isEmpty())
        {
            values.put(path, node.asText());
        }
    }

    /** XML 摊平 */
    private void collectXml(String text)
    {
        try
        {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            setFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
            setFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
            setFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);
            factory.setXIncludeAware(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
            collectXmlNode(document.getDocumentElement(), "");
        }
        catch (Exception e)
        {
            throw new IllegalArgumentException("推送报文不是合法 XML");
        }
    }

    private void collectXmlNode(Element element, String path)
    {
        String name = element.getNodeName();
        String current = path.isEmpty() ? name : path + "." + name;
        NodeList children = element.getChildNodes();
        boolean hasElement = false;
        for (int i = 0; i < children.getLength(); i++)
        {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE)
            {
                hasElement = true;
                collectXmlNode((Element) child, current);
            }
        }
        if (!hasElement)
        {
            String text = element.getTextContent();
            values.put(current, text == null ? "" : text.trim());
        }
    }

    private void setFeature(DocumentBuilderFactory factory, String name, boolean value)
    {
        try
        {
            factory.setFeature(name, value);
        }
        catch (Exception e)
        {
            // 部分实现不支持该特性，忽略即可（后续仍会关闭外部实体展开）
        }
    }

    @SuppressWarnings("unchecked")
    private void appendXml(StringBuilder sb, Map<String, Object> map)
    {
        for (Map.Entry<String, Object> entry : map.entrySet())
        {
            String key = entry.getKey();
            sb.append("<").append(key).append(">");
            Object value = entry.getValue();
            if (value instanceof Map)
            {
                appendXml(sb, (Map<String, Object>) value);
            }
            else if (value instanceof List)
            {
                for (Object item : (List<Object>) value)
                {
                    sb.append(escapeXml(String.valueOf(item)));
                }
            }
            else
            {
                sb.append(escapeXml(value == null ? "" : String.valueOf(value)));
            }
            sb.append("</").append(key).append(">");
        }
    }

    private static String escapeXml(String value)
    {
        if (value == null)
        {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    /** 便于测试：直接构造一份载荷 */
    public static MsdsWxPushPayload of(boolean json, Map<String, String> flat)
    {
        MsdsWxPushPayload payload = new MsdsWxPushPayload(json);
        if (flat != null)
        {
            payload.values.putAll(flat);
        }
        return payload;
    }

    /** 便于测试：列出全部键值 */
    public Map<String, String> all()
    {
        return new LinkedHashMap<>(values);
    }

    /** 便于测试：空列表占位，避免未使用告警 */
    public List<String> keys()
    {
        return new ArrayList<>(values.keySet());
    }
}
