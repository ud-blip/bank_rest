package com.example.bankcards.controller;

import com.example.bankcards.dto.transfer.TransferRequest;
import com.example.bankcards.dto.transfer.TransferResponse;
import com.example.bankcards.entity.TransactionStatus;
import com.example.bankcards.exception.BusinessException;
import com.example.bankcards.security.JwtAuthenticationFilter;
import com.example.bankcards.security.UserPrincipal;
import com.example.bankcards.service.TransferService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransferController.class)
@AutoConfigureMockMvc(addFilters = false)
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransferService transferService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private ObjectMapper objectMapper;

    private TransferResponse successResponse;
    private UUID txId;
    private final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        txId = UUID.randomUUID();
        successResponse = TransferResponse.builder()
                .transactionId(txId)
                .status(TransactionStatus.COMPLETED)
                .build();
    }

    // --- Сценарии перевода (POST) ---

    @Test
    @DisplayName("POST /api/transfers - Успешный перевод между своими картами")
    void makeTransfer_ShouldReturnCreated() throws Exception {
        TransferRequest request = createValidRequest();

        when(transferService.transferBetweenOwnCards(eq(USER_ID), any(TransferRequest.class)))
                .thenReturn(successResponse);

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.transactionId").value(txId.toString()));

        verify(transferService).transferBetweenOwnCards(eq(USER_ID), any(TransferRequest.class));
    }

    @Test
    @DisplayName("POST /api/transfers - Ошибка: недостаточно средств (400)")
    void makeTransfer_InsufficientFunds_ShouldReturnBadRequest() throws Exception {
        TransferRequest request = createValidRequest();

        when(transferService.transferBetweenOwnCards(eq(USER_ID), any()))
                .thenThrow(new BusinessException("Недостаточно средств", HttpStatus.BAD_REQUEST));

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Недостаточно средств"));

        verify(transferService).transferBetweenOwnCards(eq(USER_ID), any());
    }

    @Test
    @DisplayName("POST /api/transfers - Ошибка: карта не принадлежит пользователю (403)")
    void makeTransfer_ForeignCard_ShouldReturnForbidden() throws Exception {
        TransferRequest request = createValidRequest();

        when(transferService.transferBetweenOwnCards(eq(USER_ID), any()))
                .thenThrow(new AccessDeniedException("Одна из карт не принадлежит пользователю"));

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        verify(transferService).transferBetweenOwnCards(eq(USER_ID), any());
    }

    @Test
    @DisplayName("POST /api/transfers - Ошибка валидации данных (400)")
    void makeTransfer_InvalidRequest_ShouldReturnValidationErrors() throws Exception {
        TransferRequest emptyRequest = new TransferRequest();

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details").exists());

        verifyNoInteractions(transferService);
    }

    // --- Сценарии истории (GET) ---

    @Test
    @DisplayName("GET /api/transfers - Получение истории транзакций")
    void getHistory_ShouldReturnOk() throws Exception {
        Page<TransferResponse> page = new PageImpl<>(List.of(successResponse));

        when(transferService.getUserTransactions(eq(USER_ID), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/transfers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].transactionId").value(txId.toString()))
                .andExpect(jsonPath("$.content[0].status").value("COMPLETED"));

        verify(transferService).getUserTransactions(eq(USER_ID), any(Pageable.class));
    }

    // --- Вспомогательные методы ---

    private TransferRequest createValidRequest() {
        TransferRequest request = new TransferRequest();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100.00"));
        return request;
    }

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
                    return new UserPrincipal(1L, "user", "user@mail.com", "pass",
                            List.of(new SimpleGrantedAuthority("ROLE_USER")), true);
                }
            });
        }
    }
}