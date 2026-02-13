package com.example.bankcards.dto.transfer;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Запрос на перевод между картами")
public class TransferRequest {

    @NotNull(message = "From card ID is required")
    @Schema(description = "ID карты отправителя", example = "1")
    private Long fromCardId;

    @NotNull(message = "To card ID is required")
    @Schema(description = "ID карты получателя", example = "2")
    private Long toCardId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @Schema(description = "Сумма перевода", example = "1000.00")
    private BigDecimal amount;

    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be 3 uppercase letters")
    @Schema(description = "Валюта (по умолчанию RUB)", example = "RUB", defaultValue = "RUB")
    @Builder.Default
    private String currency = "RUB";

    @Schema(description = "Описание перевода", example = "Перевод между своими картами")
    private String description;
}