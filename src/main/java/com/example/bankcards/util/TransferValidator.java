package com.example.bankcards.util;

import com.example.bankcards.entity.Card;
import com.example.bankcards.exception.TransferException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@Slf4j
public class TransferValidator {

    public void validateTransfer(Card fromCard, Card toCard, BigDecimal amount) {
        if (fromCard.getId().equals(toCard.getId())) {
            throw new TransferException("Cannot transfer to the same card");
        }

        if (!fromCard.isActive()) {
            throw new TransferException("Sender card is not active");
        }

        if (!toCard.isActive()) {
            throw new TransferException("Recipient card is not active");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new TransferException("Amount must be positive");
        }

        if (fromCard.getBalance().compareTo(amount) < 0) {
            throw new TransferException("Insufficient funds");
        }

        if (fromCard.isExpired() || toCard.isExpired()) {
            throw new TransferException("Cannot transfer from/to expired card");
        }
    }
}
