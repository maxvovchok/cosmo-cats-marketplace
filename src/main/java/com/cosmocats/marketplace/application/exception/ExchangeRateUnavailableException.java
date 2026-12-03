package com.cosmocats.marketplace.application.exception;

/** The exchange rate service is down, slow or throttling us: worth retrying later. */
public class ExchangeRateUnavailableException extends RuntimeException {

    public ExchangeRateUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
