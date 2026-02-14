package com.example.bankcards.controller;

import com.example.bankcards.dto.card.CardRequest;
import com.example.bankcards.dto.card.CardResponse;
import com.example.bankcards.dto.card.CardUpdateRequest;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Slf4j
@RestController
@RequestMapping("/api/admin/cards")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Администратор", description = "API для административных операций с картами")
public class AdminController {

    private final CardService cardService;

    @PutMapping("/{id}/status")
    @Operation(summary = "Обновление статуса карты",
            description = "Админ вручную устанавливает статус. Используется для подтверждения блокировки или активации.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Статус успешно обновлен"),
            @ApiResponse(responseCode = "404", description = "Карта не найдена")
    })
    public ResponseEntity<CardResponse> updateCardStatus(
            @PathVariable Long id,
            @Valid @RequestBody CardUpdateRequest request) {
        log.info("Admin is updating status for card ID {}: new status = {}", id, request.getStatus());
        CardResponse response = cardService.adminUpdateCardStatus(id, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/pending-blocks")
    @Operation(summary = "Список карт на блокировку",
            description = "Возвращает карты со статусом BLOCK_REQUESTED")
    public ResponseEntity<Page<CardResponse>> getPendingBlockRequests(
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.ASC) Pageable pageable) {
        log.debug("Admin requested list of cards pending block");
        return ResponseEntity.ok(cardService.getAllCards(CardStatus.BLOCK_REQUESTED, pageable));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удаление карты", description = "Полное удаление карты и связанных транзакций")
    @ApiResponse(responseCode = "204", description = "Карта удалена")
    public ResponseEntity<Void> deleteCard(@PathVariable Long id) {
        log.warn("Admin is DELETING card ID: {}", id);
        cardService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    @Operation(summary = "Создание карты для пользователя",
            description = "Привязывает новую карту к пользователю по его username")
    @ApiResponse(responseCode = "201", description = "Карта успешно создана")
    public ResponseEntity<CardResponse> createCardForUser(
            @RequestParam String username,
            @Valid @RequestBody CardRequest request) {
        log.info("Admin creating card for user: {}, holder name: {}", username, request.getCardHolder());
        CardResponse response = cardService.createCardForUser(username, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/balance")
    @Operation(summary = "Пополнение баланса",
            description = "Прямое зачисление средств на карту. Сумма должна быть положительной.")
    @ApiResponse(responseCode = "200", description = "Баланс успешно пополнен")
    public ResponseEntity<CardResponse> addBalance(
            @PathVariable Long id,
            @RequestParam @Positive(message = "Сумма должна быть больше нуля") BigDecimal amount) {
        log.info("Admin adding balance: {} to card ID: {}", amount, id);
        CardResponse response = cardService.addBalance(id, amount);
        return ResponseEntity.ok(response);
    }
}