package com.example.bankcards.dto.card;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Schema(description = "Запрос на создание/обновление карты")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardRequest {

    @NotBlank(message = "Имя владельца не может быть пустым")
    @Size(max = 100, message = "Имя владельца не может превышать 100 символов")
    @Schema(description = "Имя владельца карты", example = "IVAN IVANOV")
    private String cardHolder;

    @NotNull(message = "Срок действия не может быть пустым")
    @Future(message = "Срок действия должен быть в будущем")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "Срок действия карты (ГГГГ-ММ-ДД)", example = "2026-12-31")
    private LocalDate expirationDate;

}
