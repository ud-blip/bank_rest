package com.example.bankcards.service;

import com.example.bankcards.dto.transfer.TransferRequest;
import com.example.bankcards.dto.transfer.TransferResponse;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.TransactionStatus;
import com.example.bankcards.exception.TransferException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.TransactionRepository;
import com.example.bankcards.util.TransferValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransferService {

    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;
    private final TransferValidator transferValidator;

    @Transactional
    public TransferResponse transferBetweenOwnCards(Long userId, TransferRequest request) {
        log.info("Processing transfer for user {}: {} -> {}", userId, request.getFromCardId(), request.getToCardId());

        if (request.getFromCardId().equals(request.getToCardId())) {
            throw new TransferException("Нельзя перевести средства на ту же самую карту");
        }

        Long firstId = Math.min(request.getFromCardId(), request.getToCardId());
        Long secondId = Math.max(request.getFromCardId(), request.getToCardId());

        Card firstCard = cardRepository.findByIdWithLock(firstId)
                .orElseThrow(() -> new TransferException("Карта " + firstId + " не найдена"));
        Card secondCard = cardRepository.findByIdWithLock(secondId)
                .orElseThrow(() -> new TransferException("Карта " + secondId + " не найдена"));

        Card fromCard = firstCard.getId().equals(request.getFromCardId()) ? firstCard : secondCard;
        Card toCard = secondCard.getId().equals(request.getToCardId()) ? secondCard : firstCard;


        if (!fromCard.getUser().getId().equals(userId) || !toCard.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Вы можете совершать переводы только между своими картами");
        }

        transferValidator.validateTransfer(fromCard, toCard, request.getAmount());

        fromCard.setBalance(fromCard.getBalance().subtract(request.getAmount()));
        toCard.setBalance(toCard.getBalance().add(request.getAmount()));

        Transaction transaction = Transaction.builder()
                .transactionId(UUID.randomUUID())
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(request.getAmount())
                .currency(request.getCurrency() != null ? request.getCurrency() : "RUB")
                .description(request.getDescription())
                .status(TransactionStatus.COMPLETED)
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);
        log.info("Transfer successful. Transaction ID: {}", savedTransaction.getTransactionId());

        return mapToResponse(savedTransaction);
    }



    /**
     * Получение истории транзакций пользователя с пагинацией и фильтрами по дате
     */
    public Page<TransferResponse> getUserTransactions(Long userId,
                                                      LocalDateTime fromDate,
                                                      LocalDateTime toDate,
                                                      Pageable pageable) {
        log.debug("Fetching transaction history for user ID: {}", userId);

        List<Long> cardIds = cardRepository.findByUserId(userId)
                .stream().map(Card::getId).toList();

        if (cardIds.isEmpty()) {
            return Page.empty();
        }

        Page<Transaction> transactions = transactionRepository.findAllByCardIdsAndDateRange(
                cardIds, fromDate, toDate, pageable);

        return transactions.map(this::mapToResponse);
    }

    public Page<TransferResponse> getUserTransactions(Long userId, Pageable pageable) {
        return getUserTransactions(userId, null, null, pageable);
    }

    public TransferResponse getTransactionById(UUID transactionId, Long userId) {
        Transaction transaction = transactionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new TransferException("Транзакция не найдена"));

        boolean isOwner = transaction.getFromCard().getUser().getId().equals(userId) ||
                transaction.getToCard().getUser().getId().equals(userId);

        if (!isOwner) {
            throw new AccessDeniedException("У вас нет доступа к деталям этой транзакции");
        }

        return mapToResponse(transaction);
    }

    private TransferResponse mapToResponse(Transaction transaction) {
        return TransferResponse.builder()
                .transactionId(transaction.getTransactionId())
                .fromCardId(transaction.getFromCard().getId())
                .fromCardMasked(transaction.getFromCard().getMaskedNumber())
                .toCardId(transaction.getToCard().getId())
                .toCardMasked(transaction.getToCard().getMaskedNumber())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .description(transaction.getDescription())
                .status(transaction.getStatus())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}