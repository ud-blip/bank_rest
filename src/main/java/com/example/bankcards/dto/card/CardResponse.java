package com.example.bankcards.dto.card;

import com.example.bankcards.entity.CardStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Ответ с информацией о карте")
public class CardResponse {

    @Schema(description = "ID карты", example = "1")
    private Long id;

    @Schema(description = "Номер карты (маскированный)", example = "**** **** **** 1234")
    private String cardNumber;

    @Schema(description = "Имя владельца карты", example = "IVAN IVANOV")
    private String cardHolder;

    @Schema(description = "Срок действия карты", example = "2026-12-31")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expirationDate;

    @Schema(description = "Статус карты", example = "ACTIVE")
    private CardStatus status;

    @Schema(description = "Баланс карты", example = "1000.00")
    private BigDecimal balance;

    @Schema(description = "ID владельца", example = "1")
    private Long userId;

    @Schema(description = "Имя пользователя владельца", example = "ivanov")
    private String username;

    @Schema(description = "Дата создания карты", example = "2024-01-15T10:30:00")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @Schema(description = "Дата последнего обновления", example = "2024-01-15T10:30:00")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime updatedAt;

    @Schema(description = "Флаг активности карты", example = "true")
    public boolean isActive() {
        return status == CardStatus.ACTIVE && !expirationDate.isBefore(LocalDate.now());
    }
}
