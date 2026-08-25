package com.rikkeipay.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model chứa thông tin Metadata gán nhãn cho Trace trên Langfuse Server
 * phục vụ phân tích chi phí tiêu thụ LLM Token theo từng phòng ban và môi trường.
 */
public record TraceMetadata(
        String department,
        String environment,
        String userId,
        String sessionId,
        String model,
        BigDecimal estimatedCost
) {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * Chuyển đổi TraceMetadata sang Map<String, Object> để tích hợp sẵn sàng vào Langfuse Trace Metadata.
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("department", department);
        map.put("environment", environment);
        map.put("userId", userId);
        map.put("sessionId", sessionId);
        map.put("model", model);
        map.put("estimatedCost", estimatedCost != null ? estimatedCost.toPlainString() : "0.00000000");
        map.put("estimatedCostFormatted", String.format("$%.8f", estimatedCost != null ? estimatedCost : BigDecimal.ZERO));
        return map;
    }

    /**
     * Chuyển đổi TraceMetadata sang chuỗi JSON biểu diễn.
     */
    public String toJson() {
        try {
            return OBJECT_MAPPER.writeValueAsString(toMap());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing TraceMetadata to JSON", e);
        }
    }
}
