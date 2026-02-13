package com.example.bankcards.exception;

import org.springframework.http.HttpStatus;

public class CardException extends BusinessException {
    public CardException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }

    public static CardException notFound() {
        return new CardException("Card not found");
    }

    public static CardException insufficientBalance() {
        return new CardException("Insufficient balance");
    }

    public static CardException notActive() {
        return new CardException("Card is not active");
    }

    public static CardException expired() {
        return new CardException("Card has expired");
    }

    public static CardException alreadyBlocked() {
        return new CardException("Card is already blocked");
    }

    public static CardException notBlocked() {
        return new CardException("Card is not blocked");
    }

    public static CardException sameCard() {
        return new CardException("Cannot transfer to the same card");
    }

    public static CardException notOwnedByUser() {
        return new CardException("Card does not belong to the user");
    }
}
