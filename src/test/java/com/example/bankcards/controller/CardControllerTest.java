package com.example.bankcards.controller;

import com.example.bankcards.dto.card.CardResponse;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.exception.BusinessException;
import com.example.bankcards.security.JwtAuthenticationFilter;
import com.example.bankcards.security.UserPrincipal;
import com.example.bankcards.service.CardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.core.MethodParameter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CardController.class)
@AutoConfigureMockMvc(addFilters = false)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardService cardService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private CardResponse cardResponse;
    private final Long USER_ID = 1L;
    private final Long CARD_ID = 100L;

    @BeforeEach
    void setUp() {
        cardResponse = CardResponse.builder()
                .id(CARD_ID)
                .cardHolder("USER TEST")
                .status(CardStatus.ACTIVE)
                .balance(BigDecimal.valueOf(1000))
                .expirationDate(LocalDate.now().plusYears(2))
                .build();
    }

    // --- POST: Запрос на блокировку ---

    @Test
    @DisplayName("POST /api/cards/{id}/block-request - Успешный запрос")
    void requestCardBlock_ShouldReturnOk() throws Exception {
        when(cardService.requestCardBlock(eq(CARD_ID), eq(USER_ID))).thenReturn(cardResponse);

        mockMvc.perform(post("/api/cards/{id}/block-request", CARD_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(CARD_ID));

        verify(cardService).requestCardBlock(CARD_ID, USER_ID);
    }

    @Test
    @DisplayName("POST /api/cards/{id}/block-request - Ошибка: чужая карта (403)")
    void requestCardBlock_ForeignCard_ShouldReturnForbidden() throws Exception {
        when(cardService.requestCardBlock(eq(CARD_ID), eq(USER_ID)))
                .thenThrow(new AccessDeniedException("Access denied"));

        mockMvc.perform(post("/api/cards/{id}/block-request", CARD_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    // --- GET: Список моих карт ---

    @Test
    @DisplayName("GET /api/cards - Список без фильтров")
    void getMyCards_ShouldReturnPage() throws Exception {
        Page<CardResponse> page = new PageImpl<>(List.of(cardResponse));
        when(cardService.getUserCards(eq(USER_ID), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(CARD_ID));
    }

    @Test
    @DisplayName("GET /api/cards - Фильтрация по статусу")
    void getMyCards_WithStatus_ShouldReturnFilteredPage() throws Exception {
        Page<CardResponse> page = new PageImpl<>(List.of(cardResponse));

        when(cardService.getUserCards(
                eq(USER_ID),
                eq(CardStatus.ACTIVE),
                isNull(),
                any(Pageable.class)
        )).thenReturn(page);

        mockMvc.perform(get("/api/cards").param("status", "ACTIVE"))
                .andExpect(status().isOk());

        verify(cardService).getUserCards(
                eq(USER_ID),
                eq(CardStatus.ACTIVE),
                isNull(),
                any(Pageable.class)
        );
    }

    // --- GET: Детали карты ---

    @Test
    @DisplayName("GET /api/cards/{id} - Успешное получение")
    void getCard_ShouldReturnCard() throws Exception {
        when(cardService.getCardById(eq(CARD_ID), eq(USER_ID))).thenReturn(cardResponse);

        mockMvc.perform(get("/api/cards/{id}", CARD_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardHolder").value("USER TEST"));
    }

    @Test
    @DisplayName("GET /api/cards/{id} - Карта не найдена (404)")
    void getCard_NotFound_ShouldReturn404() throws Exception {
        when(cardService.getCardById(eq(999L), eq(USER_ID)))
                .thenThrow(new BusinessException("Card not found", HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/api/cards/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Card not found"));
    }

    // --- Мок авторизации ---

    @TestConfiguration
    static class TestConfig implements WebMvcConfigurer {
        @Override
        public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
            resolvers.add(new HandlerMethodArgumentResolver() {
                @Override
                public boolean supportsParameter(MethodParameter parameter) {
                    return parameter.getParameterType().equals(UserPrincipal.class);
                }

                @Override
                public Object resolveArgument(MethodParameter parameter,
                                              ModelAndViewContainer mavContainer,
                                              NativeWebRequest webRequest,
                                              WebDataBinderFactory binderFactory) {
                    return new UserPrincipal(1L, "user", "user@example.com", "pass",
                            List.of(new SimpleGrantedAuthority("ROLE_USER")), true);
                }
            });
        }
    }
}