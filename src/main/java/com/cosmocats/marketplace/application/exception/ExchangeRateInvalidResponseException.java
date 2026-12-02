package com.cosmocats.marketplace.application.exception;

/** The exchange rate service answered with something we cannot use: retrying will not help. */
public class ExchangeRateInvalidResponseException extends RuntimeException {

    public ExchangeRateInvalidResponseException(String message) {
        super(message);
    }
}
