# Bài Tập 2: Quy Trình Tính Chi Phí LLM (BigDecimal) & Metadata Tagging (Session 11)

## 1. Bối Cảnh Nghiệp Vụ & Bài Toán Tài Chính

Ban Tài chính của **RikkeiPay** yêu cầu đo đạc, kiểm toán và phân bổ chi phí tiêu thụ Token LLM của **RikkeiPay Assistant** theo từng phòng ban (`department`) và từng môi trường hệ thống (`environment`: dev, staging, prod).

Bảng giá niêm yết của mô hình **`gemini-2.5-flash`** qua cổng OpenRouter:
- **Input Tokens**: $0.075 / 1,000,000 tokens ($0.000000075 / token)
- **Output Tokens**: $0.300 / 1,000,000 tokens ($0.000000300 / token)

Để phục vụ ghi log kiểm toán (audit log) và báo cáo tài chính chính xác tuyệt đối, toàn bộ công thức tính toán chi phí phải được quy đổi về dạng chuỗi định dạng tài chính 8 chữ số thập phân (`$0.00000000`).

---

## 2. Phân Tích Lý Thuyết: Tại Sao KHÔNG Dùng `double` / `float` Cho Bài Toán Tài Chính?

### 2.1 Chuẩn Số Thực Dấu Phẩy Động IEEE 754 & Lỗi Biểu Diễn Nhị Phân
Trong ngôn ngữ Java, kiểu dữ liệu primitive `float` (32-bit) và `double` (64-bit) tuân theo chuẩn quốc tế **IEEE 754**.
Máy tính tính toán dựa trên hệ cơ số 2 (binary base-2). Trong hệ nhị phân:
- Các số nguyên như `1, 2, 4, 8` hoặc các phân số có mẫu số dạng $2^n$ (như $1/2 = 0.5$, $1/4 = 0.25$) được biểu diễn chính xác.
- Tuy nhiên, các số thập phân thông dụng trong hệ cơ số 10 như `0.1`, `0.2`, `0.075`, `0.3` **KHÔNG THỂ** biểu diễn dưới dạng chuỗi bit nhị phân hữu hạn (tương tự như số $1/3 = 0.33333...$ trong hệ thập phân).

**Ví dụ thực tế trong Java**:
- Số `0.1` khi lưu trong `double` thực chất có giá trị là:
  `0.1000000000000000055511151231257827021181583404541015625`
- Phép cộng đơn giản `0.1 + 0.2` trong Java trả về:
  `0.30000000000000004` (Sai số ở hàng thập phân thứ 17!).

### 2.2 Tác Hại Của Tích Lũy Sai Số (Accumulated Roundoff Errors) Trong Ngân Hàng
Hệ thống RikkeiPay Assistant xử lý hàng chục triệu giao dịch AI prompt/completion mỗi tháng.
- Nếu dùng `double`: Việc nhân `15,000 * 0.075 / 1000000.0` sẽ sản sinh các chữ số lẻ rác ở đuôi bit. Khi cộng dồn hàng triệu giao dịch, các sai số cực nhỏ này tích lũy (accumulated) thành những khoản chênh lệch tài chính hàng trăm/hàng nghìn USD, khiến báo cáo kiểm toán tài chính bị sụt giảm tính khớp (reconciliation error) và vi phạm quy định kế toán ngân hàng.

### 2.3 Giải Pháp `BigDecimal` Và Quy Tắc Làm Tròn `RoundingMode.HALF_UP`
Kiểu dữ liệu `java.math.BigDecimal` xử lý số liệu theo hệ thập phân (Base-10 Exact Arithmetic):
- `BigDecimal` biểu diễn số dưới dạng số nguyên có độ dài tùy ý (*unscaled value*) kết hợp với số chữ số thập phân (*scale*).
- Loại bỏ hoàn toàn lỗi biểu diễn nhị phân IEEE 754.
- Khi thực hiện phép chia (`divide`), bắt buộc phải chỉ định `scale` (ví dụ: 12 hoặc 8) và chế độ làm tròn `RoundingMode.HALF_UP` (làm tròn thương mại chuẩn) để tránh ngoại lệ `ArithmeticException` khi gặp phân số vô hạn.

---

## 3. Mã Nguồn Cấu Trúc Triển Khai

### 3.1 Utility Class Tính Chi Phí (`LlmCostCalculator.java`)

```java
package com.rikkeipay.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class LlmCostCalculator {

    public static final String MODEL_GEMINI_2_5_FLASH = "gemini-2.5-flash";

    private static final BigDecimal GEMINI_FLASH_INPUT_RATE_PER_MILLION = new BigDecimal("0.075");
    private static final BigDecimal GEMINI_FLASH_OUTPUT_RATE_PER_MILLION = new BigDecimal("0.300");
    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    public static BigDecimal calculateCost(long inputTokens, long outputTokens, String model) {
        if (inputTokens < 0 || outputTokens < 0) {
            throw new IllegalArgumentException("Token count cannot be negative");
        }

        BigDecimal inputTokensBd = BigDecimal.valueOf(inputTokens);
        BigDecimal inputCost = inputTokensBd.multiply(GEMINI_FLASH_INPUT_RATE_PER_MILLION)
                .divide(ONE_MILLION, 12, RoundingMode.HALF_UP);

        BigDecimal outputTokensBd = BigDecimal.valueOf(outputTokens);
        BigDecimal outputCost = outputTokensBd.multiply(GEMINI_FLASH_OUTPUT_RATE_PER_MILLION)
                .divide(ONE_MILLION, 12, RoundingMode.HALF_UP);

        return inputCost.add(outputCost).setScale(8, RoundingMode.HALF_UP);
    }

    public static String formatCost(BigDecimal cost) {
        if (cost == null) {
            return "$0.00000000";
        }
        BigDecimal scaled = cost.setScale(8, RoundingMode.HALF_UP);
        return String.format("$%.8f", scaled);
    }
}
```

### 3.2 Trace Metadata Record (`TraceMetadata.java`)

```java
package com.rikkeipay.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public record TraceMetadata(
        String department,
        String environment,
        String userId,
        String sessionId,
        String model,
        BigDecimal estimatedCost
) {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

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

    public String toJson() {
        try {
            return OBJECT_MAPPER.writeValueAsString(toMap());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing TraceMetadata to JSON", e);
        }
    }
}
```

---

## 4. Kết Quả Kiểm Thử Unit Test (`LlmCostCalculatorTest.java`)

### 4.1 Chi Tiết Các Bộ Test Case

1. **Test Case 1 (`input = 15,000`, `output = 1,200`)**:
   - `Input Cost  = (15,000 * 0.075) / 1,000,000 = 0.00112500`
   - `Output Cost = (1,200 * 0.300) / 1,000,000  = 0.00036000`
   - `Total Cost  = 0.00148500` ($0.00148500).

2. **Test Case 2 (`input = 250,000`, `output = 45,000`)**:
   - `Input Cost  = (250,000 * 0.075) / 1,000,000 = 0.01875000`
   - `Output Cost = (45,000 * 0.300) / 1,000,000  = 0.01350000`
   - `Total Cost  = 0.03225000` ($0.03225000).

---

## 5. Minh Chứng Chạy Thực Tế (Console Log Verification)

Log console thực tế khi chạy lệnh `gradle test` trên project `sesion11/bt2`:

```text
=== TEST CASE 1 ===
Input Tokens : 15000
Output Tokens: 1200
Calculated   : 0.00148500
Formatted    : $0.00148500

=== TEST CASE 2 ===
Input Tokens : 250000
Output Tokens: 45000
Calculated   : 0.03225000
Formatted    : $0.03225000

=== IEEE 754 vs BIGDECIMAL COMPARISON ===
Double 0.1 + 0.2     = 0.30000000000000004 (Lỗi sai số nhị phân!)
BigDecimal 0.1 + 0.2 = 0.3 (Chính xác tuyệt đối)

=== TRACE METADATA JSON ===
{"department":"FINANCE_DEPT","environment":"prod","userId":"USER_9988","sessionId":"SESS_102030","model":"gemini-2.5-flash","estimatedCost":"0.00148500","estimatedCostFormatted":"$0.00148500"}

BUILD SUCCESSFUL in 4s
```
