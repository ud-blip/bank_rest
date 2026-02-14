package com.example.bankcards.service;

import com.example.bankcards.dto.transfer.TransferRequest;
import com.example.bankcards.dto.transfer.TransferResponse;
import com.example.bankcards.entity.*;
import com.example.bankcards.exception.TransferException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.TransactionRepository;
import com.example.bankcards.util.TransferValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock private CardRepository cardRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private TransferValidator transferValidator;

    @InjectMocks private TransferService transferService;

    @Captor private ArgumentCaptor<Transaction> transactionCaptor;

    private User user;
    private Card card1;
    private Card card2;
    private final Long USER_ID = 100L;

    @BeforeEach
    void setUp() {
        user = User.builder().id(USER_ID).build();

        card1 = Card.builder()
                .id(1L).user(user).balance(new BigDecimal("10000.00"))
                .maskedNumber("4111 **** 1111").status(CardStatus.ACTIVE)
                .build();

        card2 = Card.builder()
                .id(2L).user(user).balance(new BigDecimal("5000.00"))
                .maskedNumber("5200 **** 2222").status(CardStatus.ACTIVE)
                .build();
    }

    // --- TRANSFER LOGIC ---

    @Test
    @DisplayName("Перевод: Успешное выполнение между своими картами")
    void transfer_Success() {
        // Given
        BigDecimal amount = new BigDecimal("3000.00");
        TransferRequest request = TransferRequest.builder()
                .fromCardId(1L).toCardId(2L).amount(amount)
                .currency("RUB").description("Coffee").build();

        given(cardRepository.findByIdWithLock(1L)).willReturn(Optional.of(card1));
        given(cardRepository.findByIdWithLock(2L)).willReturn(Optional.of(card2));
        given(transactionRepository.save(any(Transaction.class))).willAnswer(i -> i.getArgument(0));

        TransferResponse response = transferService.transferBetweenOwnCards(USER_ID, request);

        assertThat(response.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(card1.getBalance()).isEqualByComparingTo("7000.00");
        assertThat(card2.getBalance()).isEqualByComparingTo("8000.00");

        verify(transferValidator).validateTransfer(card1, card2, amount);
        verify(transactionRepository).save(transactionCaptor.capture());

        Transaction savedTx = transactionCaptor.getValue();
        assertThat(savedTx.getAmount()).isEqualByComparingTo(amount);
        assertThat(savedTx.getFromCard()).isEqualTo(card1);
    }

    @Test
    @DisplayName("Перевод: Ошибка при попытке перевода на ту же самую карту")
    void transfer_SameCard_ThrowsException() {
        TransferRequest request = TransferRequest.builder().fromCardId(1L).toCardId(1L).amount(BigDecimal.TEN).build();

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(USER_ID, request))
                .isInstanceOf(TransferException.class)
                .hasMessageContaining("Нельзя перевести средства на ту же самую карту");

        verifyNoInteractions(cardRepository, transactionRepository);
    }

    @Test
    @DisplayName("Перевод: Ошибка доступа, если одна из карт чужая")
    void transfer_ForeignCard_ThrowsAccessDenied() {
        Card foreignCard = Card.builder().id(2L).user(User.builder().id(999L).build()).build();
        given(cardRepository.findByIdWithLock(1L)).willReturn(Optional.of(card1));
        given(cardRepository.findByIdWithLock(2L)).willReturn(Optional.of(foreignCard));

        TransferRequest request = TransferRequest.builder().fromCardId(1L).toCardId(2L).amount(BigDecimal.TEN).build();

        assertThatThrownBy(() -> transferService.transferBetweenOwnCards(USER_ID, request))
                .isInstanceOf(AccessDeniedException.class);
    }

    // --- HISTORY & FETCHING ---

    @Test
    @DisplayName("История: Возврат пустого списка, если у пользователя нет карт")
    void getUserTransactions_NoCards_ReturnsEmptyPage() {
        given(cardRepository.findByUserId(USER_ID)).willReturn(List.of());

        Page<TransferResponse> result = transferService.getUserTransactions(USER_ID, PageRequest.of(0, 10));

        assertThat(result).isEmpty();
        verifyNoInteractions(transactionRepository);
    }

    @Test
    @DisplayName("Детали: Получение транзакции по ID (успех)")
    void getTransactionById_Success() {
        UUID txId = UUID.randomUUID();
        Transaction tx = Transaction.builder().transactionId(txId).fromCard(card1).toCard(card2).amount(BigDecimal.TEN).build();
        given(transactionRepository.findByTransactionId(txId)).willReturn(Optional.of(tx));

        TransferResponse response = transferService.getTransactionById(txId, USER_ID);

        assertThat(response.getTransactionId()).isEqualTo(txId);
    }
}