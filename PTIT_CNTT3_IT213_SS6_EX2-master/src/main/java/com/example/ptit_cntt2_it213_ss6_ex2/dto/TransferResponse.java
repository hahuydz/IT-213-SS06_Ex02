package com.example.ptit_cntt2_it213_ss6_ex2.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * Record đại diện cho kết quả giao dịch chuyển khoản từ Core Banking (TransferResponse).
 */
public record TransferResponse(
        @JsonPropertyDescription("Mã giao dịch duy nhất được tạo bởi Core Banking")
        String transactionId,

        @JsonPropertyDescription("Trạng thái giao dịch: SUCCESS hoặc FAILED")
        String status,

        @JsonPropertyDescription("Thông báo chi tiết về kết quả giao dịch")
        String message
) {
}
