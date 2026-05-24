package com.example.worldweb.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 * JSON 工具：包一個共用的 Jackson ObjectMapper。
 *
 * <p>為什麼包一層？
 * <ul>
 *   <li>整個系統共用同一份設定（例如：要不要 pretty print）</li>
 *   <li>呼叫端不必再處理 checked exception，學習成本低</li>
 * </ul>
 */
public final class JsonUtil {

    /** 全域共用的 ObjectMapper（thread-safe） */
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private JsonUtil() { /* 工具類別不可 new */ }

    /** 將任意物件序列化成 JSON 字串（pretty print）。 */
    public static String toJson(Object o) {
        try {
            return MAPPER.writeValueAsString(o);
        } catch (Exception e) {
            throw new RuntimeException("toJson 失敗", e);
        }
    }

    /** 將 JSON 字串反序列化成指定型別。 */
    public static <T> T fromJson(String json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (Exception e) {
            throw new RuntimeException("fromJson 失敗", e);
        }
    }

    /** 將 JSON 字串解析成 JsonNode（樹狀結構，可隨意取欄位）。 */
    public static JsonNode readTree(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            throw new RuntimeException("readTree 失敗", e);
        }
    }
}
