package com.rikkeipay.calculator;

import com.rikkeipay.model.TraceMetadata;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmCostCalculatorTest {

    @Test
    @DisplayName("Test Case 1: input = 15,000 tokens, output = 1,200 tokens")
    void testCalculateCostTestCase1() {
        long inputTokens = 15000L;
        long outputTokens = 1200L;

        BigDecimal cost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, LlmCostCalculator.MODEL_GEMINI_2_5_FLASH);
        String formattedCost = LlmCostCalculator.formatCost(cost);

        // Input Cost  = (15,000 * 0.075) / 1,000,000 = 0.00112500
        // Output Cost = (1,200 * 0.300) / 1,000,000  = 0.00036000
        // Total Cost  = 0.00148500
        BigDecimal expectedCost = new BigDecimal("0.00148500");

        System.out.println("=== TEST CASE 1 ===");
        System.out.println("Input Tokens : " + inputTokens);
        System.out.println("Output Tokens: " + outputTokens);
        System.out.println("Calculated   : " + cost.toPlainString());
        System.out.println("Formatted    : " + formattedCost);

        assertThat(cost).isEqualTo(expectedCost);
        assertThat(formattedCost).isEqualTo("$0.00148500");
    }

    @Test
    @DisplayName("Test Case 2: input = 250,000 tokens, output = 45,000 tokens")
    void testCalculateCostTestCase2() {
        long inputTokens = 250000L;
        long outputTokens = 45000L;

        BigDecimal cost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, LlmCostCalculator.MODEL_GEMINI_2_5_FLASH);
        String formattedCost = LlmCostCalculator.formatCost(cost);

        // Input Cost  = (250,000 * 0.075) / 1,000,000 = 0.01875000
        // Output Cost = (45,000 * 0.300) / 1,000,000  = 0.01350000
        // Total Cost  = 0.03225000
        BigDecimal expectedCost = new BigDecimal("0.03225000");

        System.out.println("=== TEST CASE 2 ===");
        System.out.println("Input Tokens : " + inputTokens);
        System.out.println("Output Tokens: " + outputTokens);
        System.out.println("Calculated   : " + cost.toPlainString());
        System.out.println("Formatted    : " + formattedCost);

        assertThat(cost).isEqualTo(expectedCost);
        assertThat(formattedCost).isEqualTo("$0.03225000");
    }

    @Test
    @DisplayName("Test IEEE 754 Floating-Point Precision Flaw vs BigDecimal Accuracy")
    void testIeee754PrecisionFlawComparison() {
        // Ví dụ minh họa lỗi IEEE 754 với primitive double
        double doubleSum = 0.1 + 0.2;
        BigDecimal bigDecimalSum = new BigDecimal("0.1").add(new BigDecimal("0.2"));

        System.out.println("=== IEEE 754 vs BIGDECIMAL COMPARISON ===");
        System.out.println("Double 0.1 + 0.2     = " + doubleSum + " (Lỗi sai số nhị phân!)");
        System.out.println("BigDecimal 0.1 + 0.2 = " + bigDecimalSum + " (Chính xác tuyệt đối)");

        // double 0.1 + 0.2 không bằng 0.3 do lỗi bit nhị phân
        assertThat(doubleSum).isNotEqualTo(0.3);
        assertThat(bigDecimalSum).isEqualTo(new BigDecimal("0.3"));
    }

    @Test
    @DisplayName("Test TraceMetadata serialization to Map and JSON")
    void testTraceMetadataTagging() {
        BigDecimal cost = new BigDecimal("0.00148500");
        TraceMetadata metadata = new TraceMetadata(
                "FINANCE_DEPT",
                "prod",
                "USER_9988",
                "SESS_102030",
                "gemini-2.5-flash",
                cost
        );

        Map<String, Object> map = metadata.toMap();
        String json = metadata.toJson();

        System.out.println("=== TRACE METADATA JSON ===");
        System.out.println(json);

        assertThat(map).containsEntry("department", "FINANCE_DEPT");
        assertThat(map).containsEntry("environment", "prod");
        assertThat(map).containsEntry("estimatedCost", "0.00148500");
        assertThat(map).containsEntry("estimatedCostFormatted", "$0.00148500");
        assertThat(json).contains("FINANCE_DEPT").contains("prod").contains("$0.00148500");
    }

    @Test
    @DisplayName("Test Invalid Input Handling")
    void testInvalidInputHandling() {
        assertThatThrownBy(() -> LlmCostCalculator.calculateCost(-1, 100, "gemini-2.5-flash"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
