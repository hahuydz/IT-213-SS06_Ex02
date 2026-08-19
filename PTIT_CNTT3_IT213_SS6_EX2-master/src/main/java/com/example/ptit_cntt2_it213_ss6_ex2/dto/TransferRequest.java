package com.example.ptit_cntt2_it213_ss6_ex2.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Record đại diện cho yêu cầu chuyển khoản (TransferRequest).
 * Được trang bị JsonPropertyDescription để cung cấp metadata cho LLM Tool Calling.
 */
public record TransferRequest(
        @JsonProperty(required = true)
        @JsonPropertyDescription("ID tài khoản nguồn của người gửi (ví dụ: ACC-123456)")
        @NotBlank(message = "ID tài khoản nguồn không được để trống")
        String senderAccountId,

        @JsonProperty(required = true)
        @JsonPropertyDescription("Số tài khoản người nhận (ví dụ: 9876543210)")
        @NotBlank(message = "Số tài khoản nhận không được để trống")
        @Pattern(regexp = "^[0-9]{6,20}$", message = "Số tài khoản nhận phải từ 6 đến 20 chữ số")
        String receiverAccountNumber,

        @JsonProperty(required = true)
        @JsonPropertyDescription("Mã ngân hàng người nhận (VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB)")
        @NotBlank(message = "Mã ngân hàng nhận không được để trống")
        @Pattern(
                regexp = "^(VCB|TCB|MB|BIDV|CTG|ACB|VPB|TPB)$",
                message = "Mã ngân hàng nhận không hợp lệ. Các mã hỗ trợ: VCB, TCB, MB, BIDV, CTG, ACB, VPB, TPB"
        )
        String bankCode,

        @JsonProperty(required = true)
        @JsonPropertyDescription("Số tiền chuyển khoản tính bằng VND (phải lớn hơn 10,000 VND)")
        @NotNull(message = "Số tiền chuyển khoản không được để trống")
        @DecimalMin(value = "10000.01", inclusive = true, message = "Số tiền chuyển khoản phải lớn hơn 10,000 VND")
        BigDecimal amount,

        @JsonPropertyDescription("Nội dung chuyển khoản (tùy chọn, tối đa 255 ký tự)")
        @Size(max = 255, message = "Nội dung chuyển khoản không được vượt quá 255 ký tự")
        String description
) {
}
