package com.example.bankcards.service;

import com.example.bankcards.dto.card.CardRequest;
import com.example.bankcards.dto.card.CardResponse;
import com.example.bankcards.dto.card.CardUpdateRequest;
import com.example.bankcards.entity.*;
import com.example.bankcards.exception.CardException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.CardNumberGenerator;
import com.example.bankcards.util.EncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardService {

    private static final int MAX_CARD_GENERATION_ATTEMPTS = 100;

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionUtil encryptionUtil;

    /**
     * Обновление статуса карты админом (активация, окончательная блокировка и т.д.)
     */
    @Transactional
    public CardResponse adminUpdateCardStatus(Long cardId, CardUpdateRequest request) {
        log.info("Admin: updating status for card ID {} to {}", cardId, request.getStatus());

        Card card = cardRepository.findById(cardId)
                .orElseThrow(CardException::notFound);

        validateStatusTransition(card.getStatus(), request.getStatus());

        card.setStatus(request.getStatus());
        return mapToResponse(cardRepository.save(card));
    }

    /**
     * Удаление карты. Разрешено только если баланс равен нулю.
     */
    @Transactional
    public void deleteCard(Long cardId) {
        log.info("Admin: deleting card ID {}", cardId);

        Card card = cardRepository.findById(cardId)
                .orElseThrow(CardException::notFound);

        if (card.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new CardException("Нельзя удалить карту с ненулевым балансом (" + card.getBalance() + ")");
        }

        cardRepository.delete(card);
        log.info("Admin: card ID {} deleted successfully", cardId);
    }

    /**
     * Получение всех карт в системе
     */
    public Page<CardResponse> getAllCards(CardStatus status, Pageable pageable) {
        log.debug("Fetching all cards with status filter: {}", status);

        if (status != null) {
            return cardRepository.findAll((root, query, cb) ->
                            cb.equal(root.get("status"), status), pageable)
                    .map(this::mapToResponse);
        }
        return cardRepository.findAll(pageable).map(this::mapToResponse);
    }

    // ============= ПОЛЬЗОВАТЕЛЬСКИЕ ОПЕРАЦИИ =============

    /**
     * Запрос на блокировку карты пользователем.
     * Переводит в промежуточный статус BLOCK_REQUESTED.
     */
    @Transactional
    public CardResponse requestCardBlock(Long cardId, Long userId) {
        log.info("User ID {}: requesting block for card ID {}", userId, cardId);

        Card card = cardRepository.findById(cardId)
                .orElseThrow(CardException::notFound);

        // Проверка владения
        if (!card.getUser().getId().equals(userId)) {
            throw CardException.notOwnedByUser();
        }

        if (card.getStatus() != CardStatus.ACTIVE) {
            throw new CardException("Блокировка возможна только для активных карт");
        }

        card.setStatus(CardStatus.BLOCK_REQUESTED);
        return mapToResponse(cardRepository.save(card));
    }

    /**
     * Получение детальной информации по конкретной карте пользователя
     */
    public CardResponse getCardById(Long cardId, Long userId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(CardException::notFound);

        if (!card.getUser().getId().equals(userId)) {
            throw CardException.notOwnedByUser();
        }

        return mapToResponse(card);
    }

    /**
     * Список карт пользователя с фильтрами
     */
    public Page<CardResponse> getUserCards(Long userId, CardStatus status, String cardHolder, Pageable pageable) {
        log.debug("Fetching cards for user ID {} with filters", userId);

        return cardRepository.findByUserIdWithFilters(userId, status, cardHolder, pageable)
                .map(this::mapToResponse);
    }

    // ============= СОЗДАНИЕ И БАЛАНС ================

    /**
     * Создание новой карты. Вызывается админом.
     */
    @Transactional
    public CardResponse createCardForUser(String username, CardRequest request) {
        log.info("Admin: creating new card for user {}", username);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new CardException("Пользователь " + username + " не найден"));

        String cardNumber = generateUniqueCardNumber();

        Card card = Card.builder()
                .cardNumberEncrypted(encryptionUtil.encrypt(cardNumber))
                .cardNumberHash(encryptionUtil.generateHash(cardNumber))
                .maskedNumber(EncryptionUtil.maskCardNumber(cardNumber))
                .cardHolder(request.getCardHolder().toUpperCase())
                .expirationDate(request.getExpirationDate())
                .status(CardStatus.ACTIVE)
                .balance(BigDecimal.ZERO)
                .user(user)
                .build();

        Card savedCard = cardRepository.save(card);
        log.info("Card created. ID: {}, Number: {}", savedCard.getId(), savedCard.getMaskedNumber());

        return mapToResponse(savedCard);
    }

    /**
     * Пополнение баланса админом
     */
    @Transactional
    public CardResponse addBalance(Long cardId, BigDecimal amount) {
        log.info("Admin: adding {} to card ID {}", amount, cardId);

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new CardException("Amount must be positive");
        }

        Card card = cardRepository.findById(cardId)
                .orElseThrow(CardException::notFound);

        if (!card.isActive()) {
            throw CardException.notActive();
        }

        card.setBalance(card.getBalance().add(amount));
        return mapToResponse(cardRepository.save(card));
    }

    // ============= СИСТЕМНЫЕ ЗАДАЧИ =============

    /**
     * Автоматическое закрытие просроченных карт в полночь
     */
    @Transactional
    @Scheduled(cron = "0 0 0 * * ?")
    public void checkExpiredCards() {
        LocalDate today = LocalDate.now();
        List<Card> expiredCards = cardRepository.findByStatusAndExpirationDateBefore(CardStatus.ACTIVE, today);

        if (!expiredCards.isEmpty()) {
            expiredCards.forEach(card -> card.setStatus(CardStatus.EXPIRED));
            cardRepository.saveAll(expiredCards);
            log.info("Scheduled Task: {} cards marked as EXPIRED", expiredCards.size());
        }
    }

    // ============= ПРИВАТНЫЕ МЕТОДЫ =============

    private String generateUniqueCardNumber() {
        int attempts = 0;
        String cardNumber;
        String hash;
        do {
            if (++attempts > MAX_CARD_GENERATION_ATTEMPTS) {
                throw new CardException("Ошибка генерации уникального номера карты");
            }
            cardNumber = CardNumberGenerator.generate();
            hash = encryptionUtil.generateHash(cardNumber);
        } while (cardRepository.existsByCardNumberHash(hash));
        return cardNumber;
    }

    private void validateStatusTransition(CardStatus current, CardStatus next) {
        if (current == next) throw new CardException("Карта уже имеет статус " + next);
        if (current == CardStatus.EXPIRED) throw new CardException("Нельзя менять статус просроченной карты");

        if (current == CardStatus.BLOCKED && next != CardStatus.ACTIVE) {
            throw new CardException("Заблокированную карту можно только активировать");
        }
    }

    private CardResponse mapToResponse(Card card) {
        return CardResponse.builder()
                .id(card.getId())
                .cardNumber(card.getMaskedNumber())
                .cardHolder(card.getCardHolder())
                .expirationDate(card.getExpirationDate())
                .status(card.getStatus())
                .balance(card.getBalance())
                .userId(card.getUser().getId())
                .username(card.getUser().getUsername())
                .createdAt(card.getCreatedAt())
                .updatedAt(card.getUpdatedAt())
                .build();
    }
}
