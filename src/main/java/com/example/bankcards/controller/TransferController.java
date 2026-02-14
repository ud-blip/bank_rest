package com.example.bankcards.controller;

import com.example.bankcards.dto.transfer.TransferRequest;
import com.example.bankcards.dto.transfer.TransferResponse;
import com.example.bankcards.security.UserPrincipal;
import com.example.bankcards.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Переводы", description = "Личный кабинет: межбанковские операции и история")
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Выполнить перевод",
            description = "Перевод средств между своими активными картами. Проверяется принадлежность обеих карт пользователю.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Перевод успешно выполнен"),
            @ApiResponse(responseCode = "400", description = "Недостаточно средств или неверные параметры"),
            @ApiResponse(responseCode = "403", description = "Одна из карт не принадлежит пользователю")
    })
    public ResponseEntity<TransferResponse> makeTransfer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TransferRequest request) {

        log.info("START TRANSFER: User {} requested {} from card {} to card {}",
                principal.getUsername(), request.getAmount(),
                request.getFromCardId(), request.getToCardId());

        TransferResponse response = transferService.transferBetweenOwnCards(
                principal.getId(), request);

        log.info("END TRANSFER: Success for user {}. Transaction ID: {}",
                principal.getUsername(), response.getTransactionId());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "История переводов",
            description = "Возвращает список всех транзакций (пополнения и списания) текущего пользователя.")
    @ApiResponse(responseCode = "200", description = "История успешно получена")
    public ResponseEntity<Page<TransferResponse>> getMyTransactionHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {

        log.debug("User {} requested transaction history, page: {}",
                principal.getUsername(), pageable.getPageNumber());

        return ResponseEntity.ok(
                transferService.getUserTransactions(principal.getId(), pageable)
        );
    }
}