package com.example.erc20.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record TransferRequest(
        @Schema(description = "Recipient wallet address", example = "0x000000000000000000000000000000000000dEaD")
        @NotNull
        @Pattern(regexp = "^0x[a-fA-F0-9]{40}$", message = "Invalid wallet address")
        String toAddress,

        @Schema(description = "Amount in token units (not wei), e.g. 1.5", example = "1.5")
        @NotNull
        @DecimalMin(value = "0", inclusive = false)
        BigDecimal amount) {
}
