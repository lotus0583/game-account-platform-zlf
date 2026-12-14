package com.zlf.gametrade.product.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 账号图片 JSON 与 List&lt;String&gt; 互转工具（商品服务）。
 *
 * <p>数据库 game_account_zlf.images 存储 JSON 数组文本，本工具使用 Jackson ObjectMapper 完成序列化/反序列化。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public final class ImageUtils {

    /** 独立 ObjectMapper（仅处理字符串数组，无需 Spring 容器） */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final TypeReference<List<String>> LIST_TYPE = new TypeReference<>() {
    };

    private ImageUtils() {
    }

    /**
     * 图片列表转 JSON 数组文本（过滤空值、去空格）。
     *
     * @param images 图片地址列表，可为 null
     * @return JSON 数组文本；入参为 null 返回 null
     */
    public static String toJson(List<String> images) {
        if (images == null) {
            return null;
        }
        List<String> cleaned = new ArrayList<>();
        for (String image : images) {
            if (image == null || image.isBlank()) {
                continue;
            }
            String url = image.trim();
            if (!cleaned.contains(url)) {
                cleaned.add(url);
            }
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(cleaned);
        } catch (Exception e) {
            return "[]";
        }
    }

    /**
     * JSON 数组文本转图片列表。
     *
     * @param json JSON 文本，可为 null
     * @return 图片列表，解析失败返回空列表
     */
    public static List<String> parse(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<String> images = OBJECT_MAPPER.readValue(json, LIST_TYPE);
            return images == null ? new ArrayList<>() : images.stream().filter(Objects::nonNull).toList();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
