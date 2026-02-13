package com.example.bankcards.controller;

import com.example.bankcards.dto.card.CardResponse;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.security.UserPrincipal;
import com.example.bankcards.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Карты", description = "Личный кабинет пользователя: управление своими картами")
public class CardController {

    private final CardService cardService;

    @PostMapping("/{id}/block-request")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Запросить блокировку своей карты",
            description = "Переводит карту в статус BLOCK_REQUESTED. Действие необратимо со стороны пользователя.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Запрос на блокировку принят"),
            @ApiResponse(responseCode = "403", description = "Попытка заблокировать чужую карту"),
            @ApiResponse(responseCode = "404", description = "Карта не найдена")
    })
    public ResponseEntity<CardResponse> requestCardBlock(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.info("User {} requested block for card ID: {}", principal.getUsername(), id);
        return ResponseEntity.ok(cardService.requestCardBlock(id, principal.getId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Список моих карт",
            description = "Возвращает список всех карт текущего пользователя с фильтрацией по статусу")
    public ResponseEntity<Page<CardResponse>> getMyCards(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) CardStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        log.debug("User {} fetching their cards with status filter: {}", principal.getUsername(), status);
        // Передаем null в cardHolder, так как пользователю не нужен поиск по имени (он видит только свои)
        return ResponseEntity.ok(cardService.getUserCards(principal.getId(), status, null, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Детальная информация по карте",
            description = "Возвращает данные конкретной карты, если она принадлежит текущему пользователю")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Данные получены"),
            @ApiResponse(responseCode = "403", description = "Доступ к чужой карте запрещен"),
            @ApiResponse(responseCode = "404", description = "Карта не найдена")
    })
    public ResponseEntity<CardResponse> getCard(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        log.debug("User {} requested details for card ID: {}", principal.getUsername(), id);
        return ResponseEntity.ok(cardService.getCardById(id, principal.getId()));
    }
}