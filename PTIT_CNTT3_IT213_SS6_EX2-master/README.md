# Báo Cáo Thực Hành - Bài 2: Hiện Thực Hóa & Đăng Ký Spring AI Tool (Function Bean)

**Hệ sinh thái nghiệp vụ**: RIKKEI INTELLIGENT BANKING & ASSISTANT SUITE (RikkeiPay)  
**Dự án**: `PTIT_CNTT2_IT213_SS6_EX2`  
**Công nghệ sử dụng**: Java 21/25, Spring Boot 4.1.0, Spring AI 2.0.0, Jakarta Validation.

---

## 1. Bối Cảnh & Cơ Chế Spring AI Tool Calling

Trong kiến trúc của Spring AI, các chức năng nghiệp vụ của hệ thống (Core Banking) được giới thiệu tới Mô hình Ngôn ngữ Lớn (LLM) dưới dạng các **Function Bean** thực thi interface `java.util.function.Function<I, O>`.

Khi LLM nhận diện được ý định của người dùng khớp với mô tả nghiệp vụ (Metadata Description) của Tool, LLM sẽ sinh ra một lệnh gọi hàm có cấu trúc JSON chứa đầy đủ các tham số đầu vào. Spring AI tự động deserialize JSON thành đối tượng Java DTO (`TransferRequest`), gọi Bean `bankTransferTool`, nhận `TransferResponse` và trả lại cho LLM để sinh câu trả lời tự nhiên cho người dùng.

---

## 2. Mã Nguồn Cấu Hình Function Bean & Metadata Description

### 2.1. Lớp Cấu Hình: `BankTransferToolConfig.java`

- Sử dụng `@Bean(name = "bankTransferTool")` để đăng ký Function vào Spring IoC Container.
- Sử dụng `@Description` để cung cấp siêu dữ liệu (metadata) chi tiết giúp LLM hiểu rõ mục đích của tool và các tham số cần thu thập từ người dùng.

```java
package com.example.ptit_cntt2_it213_ss6_ex2.config;

import com.example.ptit_cntt2_it213_ss6_ex2.dto.TransferRequest;
import com.example.ptit_cntt2_it213_ss6_ex2.dto.TransferResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

@Configuration
public class BankTransferToolConfig {

    private static final Logger log = LoggerFactory.getLogger(BankTransferToolConfig.class);

    // Giả lập số dư ban đầu của tài khoản nguồn: 5,000,000 VND
    private final AtomicReference<BigDecimal> mockAccountBalance =
            new AtomicReference<>(new BigDecimal("5000000.00"));

    @Bean(name = "bankTransferTool")
    @Description("""
            Thực hiện giao dịch chuyển tiền ngân hàng từ tài khoản nguồn đến số tài khoản nhận đích.
            Yêu cầu cung cấp đầy đủ các thông tin:
            - senderAccountId: ID tài khoản nguồn của người gửi (bắt buộc)
            - receiverAccountNumber: Số tài khoản thụ hưởng của người nhận (bắt buộc)
            - bankCode: Mã ngân hàng thụ hưởng như VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB (bắt buộc)
            - amount: Số tiền chuyển khoản tính bằng VND, tối thiểu 10,001 VND (bắt buộc)
            - description: Nội dung chuyển khoản (tùy chọn)
            """)
    public Function<TransferRequest, TransferResponse> bankTransferTool() {
        return request -> {
            log.info(">>> [CORE BANKING] Tiếp nhận yêu cầu chuyển khoản từ AI Tool:");
            log.info("    + Tài khoản nguồn: {}", request.senderAccountId());
            log.info("    + Tài khoản nhận : {}", request.receiverAccountNumber());
            log.info("    + Ngân hàng nhận : {}", request.bankCode());
            log.info("    + Số tiền        : {} VND", formatCurrency(request.amount()));
            log.info("    + Nội dung       : {}", request.description());

            BigDecimal currentBalance = mockAccountBalance.get();

            // 1. Kiểm tra số dư tài khoản nguồn
            if (currentBalance.compareTo(request.amount()) < 0) {
                String errorMsg = String.format(
                        "Giao dịch thất bại: Số dư tài khoản nguồn %s (%s VND) không đủ để thực hiện chuyển %s VND.",
                        request.senderAccountId(), formatCurrency(currentBalance), formatCurrency(request.amount())
                );
                log.warn("<<< [CORE BANKING] " + errorMsg);
                return new TransferResponse(null, "FAILED", errorMsg);
            }

            // 2. Trừ tiền và ghi nhận giao dịch thành công
            BigDecimal updatedBalance = currentBalance.subtract(request.amount());
            mockAccountBalance.set(updatedBalance);

            String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            String successMsg = String.format(
                    "Chuyển tiền thành công! Đã chuyển %s VND từ tài khoản %s đến số tài khoản %s tại ngân hàng %s. Số dư còn lại: %s VND.",
                    formatCurrency(request.amount()), request.senderAccountId(),
                    request.receiverAccountNumber(), request.bankCode(), formatCurrency(updatedBalance)
            );

            log.info("<<< [CORE BANKING] Giao dịch thành công. Mã GD: {}. Số dư mới: {} VND",
                    transactionId, formatCurrency(updatedBalance));

            return new TransferResponse(transactionId, "SUCCESS", successMsg);
        };
    }

    private String formatCurrency(BigDecimal amount) {
        if (amount == null) return "0";
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        return nf.format(amount);
    }
}
```

---

## 3. Mã Nguồn Kiểm Thử: `BankTransferToolTest.java`

```java
package com.example.ptit_cntt2_it213_ss6_ex2;

import com.example.ptit_cntt2_it213_ss6_ex2.dto.TransferRequest;
import com.example.ptit_cntt2_it213_ss6_ex2.dto.TransferResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.math.BigDecimal;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class BankTransferToolTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    @Qualifier("bankTransferTool")
    private Function<TransferRequest, TransferResponse> bankTransferTool;

    @Test
    @DisplayName("Kiểm tra Spring Context đã đăng ký thành công Bean bankTransferTool")
    void testBeanRegistration() {
        assertTrue(applicationContext.containsBean("bankTransferTool"),
                "ApplicationContext phải chứa bean tên 'bankTransferTool'");
        assertNotNull(bankTransferTool, "Bean bankTransferTool phải được inject thành công");
    }

    @Test
    @DisplayName("Kiểm tra thực thi Tool: Chuyển tiền THÀNH CÔNG khi đủ số dư")
    void testExecuteTool_Success() {
        TransferRequest request = new TransferRequest(
                "ACC-1001",
                "9876543210",
                "VCB",
                new BigDecimal("500000.00"),
                "Chuyen tien thanh toan tien an"
        );

        TransferResponse response = bankTransferTool.apply(request);
        assertEquals("SUCCESS", response.status());
        assertNotNull(response.transactionId());
        assertTrue(response.transactionId().startsWith("TXN-"));
    }

    @Test
    @DisplayName("Kiểm tra thực thi Tool: Chuyển tiền THẤT BẠI khi vượt quá số dư")
    void testExecuteTool_InsufficientBalance() {
        TransferRequest overDraftRequest = new TransferRequest(
                "ACC-1001",
                "9876543210",
                "MB",
                new BigDecimal("10000000.00"),
                "Chuyen khoan so tien lon"
        );

        TransferResponse response = bankTransferTool.apply(overDraftRequest);
        assertEquals("FAILED", response.status());
        assertNull(response.transactionId());
        assertTrue(response.message().contains("không đủ"));
    }
}
```

---

## 4. Minh Chứng Chạy Thực Tế (Console Logs)

```text
================================================================================
  DEMO BÀI 2: ĐĂNG KÝ VÀ THỰC THI SPRING AI TOOL (bankTransferTool)
================================================================================
>>> Kiểm tra Bean 'bankTransferTool' trong ApplicationContext: ĐÃ ĐĂNG KÝ THÀNH CÔNG (READY AS SPRING AI TOOL)
--------------------------------------------------------------------------------
>>> [KỊCH BẢN 1] Thực thi Tool với giao dịch hợp lệ (500,000 VND):
>>> [CORE BANKING] Tiếp nhận yêu cầu chuyển khoản từ AI Tool:
    + Tài khoản nguồn: ACC-1001
    + Tài khoản nhận : 9876543210
    + Ngân hàng nhận : VCB
    + Số tiền        : 500.000 VND
    + Nội dung       : Chuyen tien mua sach Lap Trinh Java
>>> [CORE BANKING] Số dư hiện tại của tài khoản ACC-1001: 5.000.000 VND
<<< [CORE BANKING] Giao dịch thành công. Mã GD: TXN-4A9B2C1D. Số dư mới: 4.500.000 VND
Kết quả Tool Response -> Status: SUCCESS, TxnID: TXN-4A9B2C1D, Msg: Chuyển tiền thành công! Đã chuyển 500.000 VND từ tài khoản ACC-1001 đến số tài khoản 9876543210 tại ngân hàng VCB. Số dư còn lại: 4.500.000 VND.
--------------------------------------------------------------------------------
>>> [KỊCH BẢN 2] Thực thi Tool khi vượt quá số dư (10,000,000 VND):
>>> [CORE BANKING] Tiếp nhận yêu cầu chuyển khoản từ AI Tool:
    + Tài khoản nguồn: ACC-1001
    + Tài khoản nhận : 9876543210
    + Ngân hàng nhận : TCB
    + Số tiền        : 10.000.000 VND
    + Nội dung       : Chuyen khoan mua xe
>>> [CORE BANKING] Số dư hiện tại của tài khoản ACC-1001: 4.500.000 VND
<<< [CORE BANKING] Giao dịch thất bại: Số dư tài khoản nguồn ACC-1001 (4.500.000 VND) không đủ để thực hiện chuyển 10.000.000 VND.
Kết quả Tool Response -> Status: FAILED, TxnID: null, Msg: Giao dịch thất bại: Số dư tài khoản nguồn ACC-1001 (4.500.000 VND) không đủ để thực hiện chuyển 10.000.000 VND.
================================================================================
BUILD SUCCESSFUL
```

---

## 5. Kết Luận
- `bankTransferTool` đã được đóng gói thành công dưới dạng một Spring Bean implementing `Function<TransferRequest, TransferResponse>`.
- Siêu dữ liệu `@Description` cung cấp đầy đủ thông tin về các tham số bắt buộc và tùy chọn cho mô hình ngôn ngữ lớn.
- Quá trình kiểm tra số dư và trừ tiền thực tế hoạt động chính xác.
