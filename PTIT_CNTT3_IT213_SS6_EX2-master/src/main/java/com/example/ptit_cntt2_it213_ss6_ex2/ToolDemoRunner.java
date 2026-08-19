package com.example.ptit_cntt2_it213_ss6_ex2;

import com.example.ptit_cntt2_it213_ss6_ex2.dto.TransferRequest;
import com.example.ptit_cntt2_it213_ss6_ex2.dto.TransferResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.function.Function;

@Component
public class ToolDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ToolDemoRunner.class);

    private final ApplicationContext applicationContext;
    private final Function<TransferRequest, TransferResponse> bankTransferTool;

    public ToolDemoRunner(
            ApplicationContext applicationContext,
            @Qualifier("bankTransferTool") Function<TransferRequest, TransferResponse> bankTransferTool
    ) {
        this.applicationContext = applicationContext;
        this.bankTransferTool = bankTransferTool;
    }

    @Override
    public void run(String... args) {
        log.info("================================================================================");
        log.info("  DEMO BÀI 2: ĐĂNG KÝ VÀ THỰC THI SPRING AI TOOL (bankTransferTool)");
        log.info("================================================================================");

        // 1. Kiểm tra đăng ký Bean trong Application Context
        boolean isBeanRegistered = applicationContext.containsBean("bankTransferTool");
        log.info(">>> Kiểm tra Bean 'bankTransferTool' trong ApplicationContext: {}",
                isBeanRegistered ? "ĐÃ ĐĂNG KÝ THÀNH CÔNG (READY AS SPRING AI TOOL)" : "CHƯA ĐĂNG KÝ");

        // 2. Kịch bản chuyển tiền thành công
        log.info("--------------------------------------------------------------------------------");
        log.info(">>> [KỊCH BẢN 1] Thực thi Tool với giao dịch hợp lệ (500,000 VND):");
        TransferRequest req1 = new TransferRequest(
                "ACC-1001",
                "9876543210",
                "VCB",
                new BigDecimal("500000.00"),
                "Chuyen tien mua sach Lap Trinh Java"
        );
        TransferResponse res1 = bankTransferTool.apply(req1);
        log.info("Kết quả Tool Response -> Status: {}, TxnID: {}, Msg: {}",
                res1.status(), res1.transactionId(), res1.message());

        // 3. Kịch bản vượt số dư
        log.info("--------------------------------------------------------------------------------");
        log.info(">>> [KỊCH BẢN 2] Thực thi Tool khi vượt quá số dư (10,000,000 VND):");
        TransferRequest req2 = new TransferRequest(
                "ACC-1001",
                "9876543210",
                "TCB",
                new BigDecimal("10000000.00"),
                "Chuyen khoan mua xe"
        );
        TransferResponse res2 = bankTransferTool.apply(req2);
        log.info("Kết quả Tool Response -> Status: {}, TxnID: {}, Msg: {}",
                res2.status(), res2.transactionId(), res2.message());
        log.info("================================================================================");
    }
}
