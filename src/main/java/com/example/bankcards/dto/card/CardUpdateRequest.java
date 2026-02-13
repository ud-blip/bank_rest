package com.example.bankcards.dto.card;

import com.example.bankcards.entity.CardStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Запрос на обновление статуса карты")
public class CardUpdateRequest {

    @NotNull(message = "Статус не может быть пустым")
    @Schema(description = "Новый статус карты", example = "BLOCKED")
    private CardStatus status;
}
