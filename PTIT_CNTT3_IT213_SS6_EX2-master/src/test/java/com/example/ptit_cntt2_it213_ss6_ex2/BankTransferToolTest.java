package com.example.ptit_cntt2_it213_ss6_ex2;

import com.example.ptit_cntt2_it213_ss6_ex2.config.BankTransferToolConfig;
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
    @DisplayName("Kiểm tra thực thi Tool: Chuyển tiền THÀNH CÔNG khi đủ số dư (500,000 VND < 5,000,000 VND)")
    void testExecuteTool_Success() {
        TransferRequest request = new TransferRequest(
                "ACC-1001",
                "9876543210",
                "VCB",
                new BigDecimal("500000.00"),
                "Chuyen tien thanh toan tien an"
        );

        TransferResponse response = bankTransferTool.apply(request);

        System.out.println("==================================================");
        System.out.println("TEST SUCCESS CASE:");
        System.out.println("Status: " + response.status());
        System.out.println("TransactionId: " + response.transactionId());
        System.out.println("Message: " + response.message());
        System.out.println("==================================================");

        assertEquals("SUCCESS", response.status());
        assertNotNull(response.transactionId());
        assertTrue(response.transactionId().startsWith("TXN-"));
    }

    @Test
    @DisplayName("Kiểm tra thực thi Tool: Chuyển tiền THẤT BẠI khi vượt quá số dư (10,000,000 VND > số dư)")
    void testExecuteTool_InsufficientBalance() {
        TransferRequest overDraftRequest = new TransferRequest(
                "ACC-1001",
                "9876543210",
                "MB",
                new BigDecimal("10000000.00"), // 10 triệu > 5 triệu
                "Chuyen khoan so tien lon"
        );

        TransferResponse response = bankTransferTool.apply(overDraftRequest);

        System.out.println("==================================================");
        System.out.println("TEST FAILED CASE (Số dư không đủ):");
        System.out.println("Status: " + response.status());
        System.out.println("TransactionId: " + response.transactionId());
        System.out.println("Message: " + response.message());
        System.out.println("==================================================");

        assertEquals("FAILED", response.status());
        assertNull(response.transactionId());
        assertTrue(response.message().contains("không đủ"));
    }
}
