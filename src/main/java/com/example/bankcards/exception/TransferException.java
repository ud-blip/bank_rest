package com.example.bankcards.exception;


import org.springframework.http.HttpStatus;

public class TransferException extends BusinessException {

    public TransferException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }

    public TransferException(String message, Throwable cause) {
        super(message, cause, HttpStatus.BAD_REQUEST);
    }

    public static TransferException notFound() {
        return new TransferException("Transaction not found");
    }

    public static TransferException insufficientFunds() {
        return new TransferException("Insufficient funds");
    }

    public static TransferException invalidAmount() {
        return new TransferException("Amount must be positive");
    }

    public static TransferException sameCard() {
        return new TransferException("Cannot transfer to the same card");
    }

    public static TransferException cardNotActive() {
        return new TransferException("Card is not active");
    }
}
