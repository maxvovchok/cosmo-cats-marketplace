package com.cosmocats.marketplace.infrastructure.exchangerate;

import com.cosmocats.marketplace.application.exception.ExchangeRateInvalidResponseException;
import com.cosmocats.marketplace.application.exception.ExchangeRateUnavailableException;
import com.cosmocats.marketplace.application.exception.UnsupportedCurrencyException;
import com.cosmocats.marketplace.application.pricing.ExchangeRateClient;
import java.math.BigDecimal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Calls the Galactic Exchange service: {@code GET /api/v1/rates/{base}/{target}}.
 * 404 means an unknown currency, 5xx/429/timeouts mean "try later", a broken body means "will not help to retry".
 */
@Slf4j
@Component
public class RestExchangeRateClient implements ExchangeRateClient {

    private final RestClient restClient;

    public RestExchangeRateClient(@Qualifier("exchangeRateRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public BigDecimal getRate(String base, String target) {
        ExchangeRateResponse response;
        try {
            response = restClient.get()
                    .uri("/api/v1/rates/{base}/{target}", base, target)
                    .retrieve()
                    .body(ExchangeRateResponse.class);
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                throw new UnsupportedCurrencyException(target);
            }
            if (e.getStatusCode().is5xxServerError() || e.getStatusCode().isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS)) {
                log.warn("Exchange rate service answered {}", e.getStatusCode());
                throw new ExchangeRateUnavailableException("Exchange rate service answered " + e.getStatusCode(), e);
            }
            log.warn("Unexpected answer {} from exchange rate service", e.getStatusCode());
            throw new ExchangeRateInvalidResponseException("Unexpected answer " + e.getStatusCode());
        } catch (ResourceAccessException e) {
            log.warn("Exchange rate service is not reachable: {}", e.getMessage());
            throw new ExchangeRateUnavailableException("Exchange rate service is not reachable", e);
        } catch (RestClientException e) {
            log.warn("Exchange rate service sent a body we cannot read: {}", e.getMessage());
            throw new ExchangeRateInvalidResponseException("Unreadable exchange rate response");
        }
        if (response == null || response.rate() == null || response.rate().signum() <= 0) {
            throw new ExchangeRateInvalidResponseException("Exchange rate response has no positive rate");
        }
        return response.rate();
    }
}
