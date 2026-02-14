package com.example.bankcards.controller;

import com.example.bankcards.dto.card.CardRequest;
import com.example.bankcards.dto.card.CardResponse;
import com.example.bankcards.dto.card.CardUpdateRequest;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.exception.BusinessException;
import com.example.bankcards.security.JwtAuthenticationFilter;
import com.example.bankcards.service.CardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardService cardService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private ObjectMapper objectMapper;

    private CardResponse activeCardResponse;
    private final Long CARD_ID = 1L;

    @BeforeEach
    void setUp() {
        activeCardResponse = CardResponse.builder()
                .id(CARD_ID)
                .cardHolder("TEST USER")
                .status(CardStatus.ACTIVE)
                .expirationDate(LocalDate.now().plusYears(2))
                .balance(new BigDecimal("1000.00"))
                .build();
    }

    // --- POST: Создание карты ---

    @Test
    @DisplayName("POST /api/admin/cards - Успешное создание")
    void createCard_ShouldReturnCreated() throws Exception {
        CardRequest request = new CardRequest();
        request.setCardHolder("IVAN IVANOV");
        request.setExpirationDate(LocalDate.now().plusYears(1));

        when(cardService.createCardForUser(eq("user1"), any(CardRequest.class)))
                .thenReturn(activeCardResponse);

        mockMvc.perform(post("/api/admin/cards")
                        .param("username", "user1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(CARD_ID));

        verify(cardService).createCardForUser(eq("user1"), any(CardRequest.class));
    }

    @Test
    @DisplayName("POST /api/admin/cards - Ошибка 400 при отсутствии username")
    void createCard_MissingParam_ShouldReturnBadRequest() throws Exception {
        CardRequest request = new CardRequest();

        mockMvc.perform(post("/api/admin/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("username")));

        verifyNoInteractions(cardService);
    }

    // --- PUT: Статус ---

    @Test
    @DisplayName("PUT /api/admin/cards/{id}/status - Успешное обновление")
    void updateStatus_ShouldReturnOk() throws Exception {
        CardUpdateRequest updateRequest = new CardUpdateRequest();
        updateRequest.setStatus(CardStatus.BLOCKED);

        CardResponse blockedResponse = CardResponse.builder()
                .id(CARD_ID).status(CardStatus.BLOCKED).build();

        when(cardService.adminUpdateCardStatus(eq(CARD_ID), any())).thenReturn(blockedResponse);

        mockMvc.perform(put("/api/admin/cards/{id}/status", CARD_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));
    }

    // --- GET: Запросы на блокировку ---

    @Test
    @DisplayName("GET /api/admin/cards/pending-blocks - Получение списка")
    void getPendingBlockRequests_ShouldReturnPage() throws Exception {
        Page<CardResponse> page = new PageImpl<>(List.of(activeCardResponse));

        when(cardService.getAllCards(eq(CardStatus.BLOCK_REQUESTED), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/admin/cards/pending-blocks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(CARD_ID));
    }

    // --- POST: Баланс ---

    @Test
    @DisplayName("POST /api/admin/cards/{id}/balance - Успешное пополнение")
    void addBalance_ShouldReturnOk() throws Exception {
        BigDecimal amount = new BigDecimal("500");
        when(cardService.addBalance(eq(CARD_ID), eq(amount))).thenReturn(activeCardResponse);

        mockMvc.perform(post("/api/admin/cards/{id}/balance", CARD_ID)
                        .param("amount", "500"))
                .andExpect(status().isOk());

        verify(cardService).addBalance(CARD_ID, amount);
    }

    @Test
    @DisplayName("POST /api/admin/cards/{id}/balance - Ошибка: сумма меньше нуля")
    void addBalance_NegativeAmount_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/cards/{id}/balance", CARD_ID)
                        .param("amount", "-100"))
                .andExpect(status().isBadRequest());
    }

    // --- DELETE: Удаление ---

    @Test
    @DisplayName("DELETE /api/admin/cards/{id} - Успешное удаление (204)")
    void deleteCard_ShouldReturnNoContent() throws Exception {
        doNothing().when(cardService).deleteCard(CARD_ID);

        mockMvc.perform(delete("/api/admin/cards/{id}", CARD_ID))
                .andExpect(status().isNoContent());

        verify(cardService).deleteCard(CARD_ID);
    }

    @Test
    @DisplayName("DELETE /api/admin/cards/{id} - Карта не найдена (404)")
    void deleteCard_NotFound_ShouldReturn404() throws Exception {
        doThrow(new BusinessException("Card not found", HttpStatus.NOT_FOUND))
                .when(cardService).deleteCard(999L);

        mockMvc.perform(delete("/api/admin/cards/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Card not found"));
    }
}