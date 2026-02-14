package com.example.bankcards.service;

import com.example.bankcards.dto.card.CardRequest;
import com.example.bankcards.dto.card.CardResponse;
import com.example.bankcards.dto.card.CardUpdateRequest;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.CardException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.EncryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock private CardRepository cardRepository;
    @Mock private UserRepository userRepository;
    @Mock private EncryptionUtil encryptionUtil;

    @InjectMocks private CardService cardService;

    private User user;
    private Card activeCard;
    private final Long USER_ID = 1L;
    private final Long CARD_ID = 1L;

    @BeforeEach
    void setUp() {
        user = User.builder().id(USER_ID).username("testuser").build();
        activeCard = Card.builder()
                .id(CARD_ID)
                .cardHolder("TEST USER")
                .maskedNumber("1111 **** **** 1111")
                .expirationDate(LocalDate.now().plusYears(1))
                .status(CardStatus.ACTIVE)
                .balance(BigDecimal.ZERO)
                .user(user)
                .build();
    }

    // --- ADMIN OPERATIONS ---

    @Test
    @DisplayName("Админ: Успешное обновление статуса на BLOCKED")
    void adminUpdateCardStatus_Success() {
        CardUpdateRequest request = new CardUpdateRequest();
        request.setStatus(CardStatus.BLOCKED);

        given(cardRepository.findById(CARD_ID)).willReturn(Optional.of(activeCard));
        given(cardRepository.save(any(Card.class))).willAnswer(i -> i.getArgument(0));

        CardResponse response = cardService.adminUpdateCardStatus(CARD_ID, request);

        assertThat(response.getStatus()).isEqualTo(CardStatus.BLOCKED);
        verify(cardRepository).save(activeCard);
    }

    @Test
    @DisplayName("Админ: Ошибка при попытке смены статуса на тот же самый")
    void adminUpdateCardStatus_SameStatus_ThrowsException() {
        CardUpdateRequest request = new CardUpdateRequest();
        request.setStatus(CardStatus.ACTIVE);

        given(cardRepository.findById(CARD_ID)).willReturn(Optional.of(activeCard));

        assertThatThrownBy(() -> cardService.adminUpdateCardStatus(CARD_ID, request))
                .isInstanceOf(CardException.class)
                .hasMessageContaining("Карта уже имеет статус ACTIVE");
    }

    @Test
    @DisplayName("Админ: Удаление карты разрешено только при нулевом балансе")
    void deleteCard_WithBalance_ThrowsException() {
        activeCard.setBalance(BigDecimal.TEN);
        given(cardRepository.findById(CARD_ID)).willReturn(Optional.of(activeCard));

        assertThatThrownBy(() -> cardService.deleteCard(CARD_ID))
                .isInstanceOf(CardException.class)
                .hasMessageContaining("ненулевым балансом");

        verify(cardRepository, never()).delete(any(Card.class));
    }

    // --- CREATE & BALANCE ---

    @Test
    @DisplayName("Создание карты: Повторные попытки при коллизии номера карты")
    void createCard_RetriesOnCollision() {
        CardRequest request = CardRequest.builder().cardHolder("Test").expirationDate(LocalDate.now()).build();

        given(userRepository.findByUsername(anyString())).willReturn(Optional.of(user));
        given(encryptionUtil.generateHash(anyString())).willReturn("hash");
        given(cardRepository.existsByCardNumberHash("hash")).willReturn(true, false);
        given(cardRepository.save(any())).willAnswer(i -> i.getArgument(0));

        cardService.createCardForUser("testuser", request);

        verify(cardRepository, times(2)).existsByCardNumberHash("hash");
    }

    @Test
    @DisplayName("Пополнение баланса: Успешное начисление средств")
    void addBalance_Success() {
        BigDecimal amount = new BigDecimal("500.00");
        given(cardRepository.findById(CARD_ID)).willReturn(Optional.of(activeCard));
        given(cardRepository.save(any())).willAnswer(i -> i.getArgument(0));

        CardResponse response = cardService.addBalance(CARD_ID, amount);

        assertThat(response.getBalance()).isEqualByComparingTo(amount);
        verify(cardRepository).save(activeCard);
    }

    // --- USER OPERATIONS ---

    @Test
    @DisplayName("Блокировка пользователем: Успешная смена статуса на BLOCK_REQUESTED")
    void requestCardBlock_Success() {
        given(cardRepository.findById(CARD_ID)).willReturn(Optional.of(activeCard));
        given(cardRepository.save(any())).willAnswer(i -> i.getArgument(0));

        CardResponse response = cardService.requestCardBlock(CARD_ID, USER_ID);

        assertThat(response.getStatus()).isEqualTo(CardStatus.BLOCK_REQUESTED);
    }

    @Test
    @DisplayName("Безопасность: Ошибка при доступе к чужой карте")
    void userOperation_WrongUser_ThrowsException() {
        given(cardRepository.findById(CARD_ID)).willReturn(Optional.of(activeCard));

        assertThatThrownBy(() -> cardService.getCardById(CARD_ID, 999L))
                .isInstanceOf(CardException.class)
                .hasMessageContaining("Card does not belong to the user");
    }

    // --- SYSTEM TASKS ---

    @Test
    @DisplayName("Scheduled: Перевод просроченных карт в статус EXPIRED")
    void checkExpiredCards_Success() {
        Card expiredCard = Card.builder().status(CardStatus.ACTIVE).expirationDate(LocalDate.now().minusDays(1)).build();
        given(cardRepository.findByStatusAndExpirationDateBefore(eq(CardStatus.ACTIVE), any(LocalDate.class)))
                .willReturn(List.of(expiredCard));

        cardService.checkExpiredCards();

        assertThat(expiredCard.getStatus()).isEqualTo(CardStatus.EXPIRED);
        verify(cardRepository).saveAll(anyList());
    }
}