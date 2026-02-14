package com.example.bankcards.dto.transfer;

import com.example.bankcards.entity.TransactionStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Ответ с информацией о переводе")
public class TransferResponse {

    @Schema(description = "ID транзакции")
    private UUID transactionId;

    @Schema(description = "ID карты отправителя")
    private Long fromCardId;

    @Schema(description = "Маскированный номер карты отправителя")
    private String fromCardMasked;

    @Schema(description = "ID карты получателя")
    private Long toCardId;

    @Schema(description = "Маскированный номер карты получателя")
    private String toCardMasked;

    @Schema(description = "Сумма перевода")
    private BigDecimal amount;

    @Schema(description = "Валюта")
    private String currency;

    @Schema(description = "Описание")
    private String description;

    @Schema(description = "Статус транзакции")
    private TransactionStatus status;

    @Schema(description = "Дата создания")
    private LocalDateTime createdAt;
}