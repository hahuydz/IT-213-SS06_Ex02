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

/**
 * Lớp cấu hình đăng ký Function Bean đóng vai trò là Spring AI Tool.
 */
@Configuration
public class BankTransferToolConfig {

    private static final Logger log = LoggerFactory.getLogger(BankTransferToolConfig.class);

    // Giả lập số dư ban đầu của tài khoản nguồn trong hệ thống Core Banking: 5,000,000 VND
    private final AtomicReference<BigDecimal> mockAccountBalance =
            new AtomicReference<>(new BigDecimal("5000000.00"));

    /**
     * Khai báo Tool `bankTransferTool` dưới dạng một Function Bean.
     * Sử dụng @Description để cung cấp metadata chi tiết cho LLM nhận diện chức năng và tham số.
     */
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
            log.info(">>> [CORE BANKING] Số dư hiện tại của tài khoản {}: {} VND",
                    request.senderAccountId(), formatCurrency(currentBalance));

            // Kiểm tra số dư tài khoản
            if (currentBalance.compareTo(request.amount()) < 0) {
                String errorMsg = String.format(
                        "Giao dịch thất bại: Số dư tài khoản nguồn %s (%s VND) không đủ để thực hiện chuyển %s VND.",
                        request.senderAccountId(), formatCurrency(currentBalance), formatCurrency(request.amount())
                );
                log.warn("<<< [CORE BANKING] " + errorMsg);
                return new TransferResponse(null, "FAILED", errorMsg);
            }

            // Trừ tiền trong tài khoản
            BigDecimal updatedBalance = currentBalance.subtract(request.amount());
            mockAccountBalance.set(updatedBalance);

            // Tạo mã giao dịch duy nhất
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
