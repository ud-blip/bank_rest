package com.example.bankcards.util;

import lombok.experimental.UtilityClass;
import java.util.Random;

@UtilityClass
public class CardNumberGenerator {

    private static final String CARD_BIN = "4276";
    private static final Random random = new Random();

    public static String generate() {
        StringBuilder sb = new StringBuilder(CARD_BIN);
        for (int i = 0; i < 12; i++) {
            sb.append(random.nextInt(10));
        }

        String numberWithoutCheckDigit = sb.toString();
        // алгоритм Луна
        int checkDigit = calculateLuhnCheckDigit(numberWithoutCheckDigit);

        return numberWithoutCheckDigit + checkDigit;
    }

    private static int calculateLuhnCheckDigit(String number) {
        int sum = 0;
        boolean alternate = false;

        for (int i = number.length() - 1; i >= 0; i--) {
            int digit = Character.getNumericValue(number.charAt(i));

            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    digit = digit - 9;
                }
            }

            sum += digit;
            alternate = !alternate;
        }

        return (10 - (sum % 10)) % 10;
    }
}