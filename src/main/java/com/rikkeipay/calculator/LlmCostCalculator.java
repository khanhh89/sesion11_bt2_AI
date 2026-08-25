package com.rikkeipay.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Utility Class tính toán chi phí tiêu thụ Token LLM sử dụng kiểu dữ liệu BigDecimal.
 * Đảm bảo độ chính xác tuyệt đối trong các toán tử tài chính và kiểm toán của RikkeiPay.
 */
public class LlmCostCalculator {

    public static final String MODEL_GEMINI_2_5_FLASH = "gemini-2.5-flash";

    // Giá gemini-2.5-flash qua OpenRouter:
    // Input Tokens: $0.075 / 1,000,000 tokens
    // Output Tokens: $0.300 / 1,000,000 tokens
    private static final BigDecimal GEMINI_FLASH_INPUT_RATE_PER_MILLION = new BigDecimal("0.075");
    private static final BigDecimal GEMINI_FLASH_OUTPUT_RATE_PER_MILLION = new BigDecimal("0.300");

    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    /**
     * Tính toán tổng chi phí LLM dựa trên số lượng Input Tokens, Output Tokens và Mô hình AI.
     * 
     * @param inputTokens  Số lượng tokens đầu vào
     * @param outputTokens Số lượng tokens đầu ra
     * @param model        Tên mô hình (mặc định gemini-2.5-flash)
     * @return BigDecimal chi phí tính toán theo USD (scale = 8, RoundingMode.HALF_UP)
     */
    public static BigDecimal calculateCost(long inputTokens, long outputTokens, String model) {
        if (inputTokens < 0 || outputTokens < 0) {
            throw new IllegalArgumentException("Token count cannot be negative");
        }

        BigDecimal inputRate = GEMINI_FLASH_INPUT_RATE_PER_MILLION;
        BigDecimal outputRate = GEMINI_FLASH_OUTPUT_RATE_PER_MILLION;

        if (model != null && !model.equalsIgnoreCase(MODEL_GEMINI_2_5_FLASH)) {
            // Cho phép mở rộng rate cho các model khác nếu cần
        }

        // inputCost = (inputTokens * inputRate) / 1,000,000
        BigDecimal inputTokensBd = BigDecimal.valueOf(inputTokens);
        BigDecimal inputCost = inputTokensBd.multiply(inputRate)
                .divide(ONE_MILLION, 12, RoundingMode.HALF_UP);

        // outputCost = (outputTokens * outputRate) / 1,000,000
        BigDecimal outputTokensBd = BigDecimal.valueOf(outputTokens);
        BigDecimal outputCost = outputTokensBd.multiply(outputRate)
                .divide(ONE_MILLION, 12, RoundingMode.HALF_UP);

        // totalCost = inputCost + outputCost, quy đổi về scale = 8
        return inputCost.add(outputCost).setScale(8, RoundingMode.HALF_UP);
    }

    /**
     * Định dạng chuỗi hiển thị dạng $0.00000000 (scale = 8) phục vụ ghi log kiểm toán.
     * 
     * @param cost Giá trị BigDecimal chi phí
     * @return Chuỗi định dạng tài chính dạng "$0.00000000"
     */
    public static String formatCost(BigDecimal cost) {
        if (cost == null) {
            return "$0.00000000";
        }
        BigDecimal scaled = cost.setScale(8, RoundingMode.HALF_UP);
        return String.format("$%.8f", scaled);
    }
}
