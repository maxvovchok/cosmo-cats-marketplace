package com.cosmocats.marketplace.infrastructure.exchangerate;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.marketplace.application.exception.ExchangeRateInvalidResponseException;
import com.cosmocats.marketplace.application.exception.ExchangeRateUnavailableException;
import com.cosmocats.marketplace.application.exception.UnsupportedCurrencyException;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.client.RestClient;

/** The exchange rate client against a WireMock stub of the Galactic Exchange service. */
class RestExchangeRateClientTest {

    private static final String RATE_URL = "/api/v1/rates/USD/EUR";

    @RegisterExtension
    static WireMockExtension exchange = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    private RestExchangeRateClient client;

    @BeforeEach
    void setUp() {
        ExchangeRateProperties properties = new ExchangeRateProperties(
                exchange.baseUrl(), Duration.ofMillis(500), Duration.ofMillis(300));
        RestClient restClient = new ExchangeRateClientConfig().exchangeRateRestClient(RestClient.builder(), properties);
        client = new RestExchangeRateClient(restClient);
        // warm the stub so the first real call does not pay for the cold server
        exchange.stubFor(get("/warmup").willReturn(okJson("{}")));
        RestClient.create(exchange.baseUrl()).get().uri("/warmup").retrieve().toBodilessEntity();
    }

    @Test
    void returnsRateFromService() {
        exchange.stubFor(get(urlEqualTo(RATE_URL)).willReturn(okJson("{\"base\":\"USD\",\"target\":\"EUR\",\"rate\":0.92}")));

        assertThat(client.getRate("USD", "EUR")).isEqualByComparingTo("0.92");
    }

    @Test
    void unknownCurrencyIsUnsupported() {
        exchange.stubFor(get(urlEqualTo("/api/v1/rates/USD/XYZ")).willReturn(aResponse().withStatus(404)));

        assertThatThrownBy(() -> client.getRate("USD", "XYZ")).isInstanceOf(UnsupportedCurrencyException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 502, 503, 429})
    void serverErrorsAndThrottlingAreWorthRetrying(int status) {
        exchange.stubFor(get(urlEqualTo(RATE_URL)).willReturn(aResponse().withStatus(status)));

        assertThatThrownBy(() -> client.getRate("USD", "EUR")).isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void otherClientErrorsMeanUnusableAnswer() {
        exchange.stubFor(get(urlEqualTo(RATE_URL)).willReturn(aResponse().withStatus(401)));

        assertThatThrownBy(() -> client.getRate("USD", "EUR")).isInstanceOf(ExchangeRateInvalidResponseException.class);
    }

    @Test
    void slowServiceTimesOut() {
        exchange.stubFor(get(urlEqualTo(RATE_URL))
                .willReturn(okJson("{\"rate\":0.92}").withFixedDelay(1_000)));

        assertThatThrownBy(() -> client.getRate("USD", "EUR")).isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void droppedConnectionIsUnavailable() {
        exchange.stubFor(get(urlEqualTo(RATE_URL)).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        assertThatThrownBy(() -> client.getRate("USD", "EUR")).isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void htmlInsteadOfJsonIsInvalidResponse() {
        exchange.stubFor(get(urlEqualTo(RATE_URL)).willReturn(aResponse()
                .withStatus(200).withHeader("Content-Type", "application/json").withBody("<html>oops</html>")));

        assertThatThrownBy(() -> client.getRate("USD", "EUR")).isInstanceOf(ExchangeRateInvalidResponseException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"base\":\"USD\"}", "{\"rate\":0}", "{\"rate\":-1.5}", "null"})
    void missingOrNonPositiveRateIsInvalidResponse(String body) {
        exchange.stubFor(get(urlEqualTo(RATE_URL)).willReturn(okJson(body)));

        assertThatThrownBy(() -> client.getRate("USD", "EUR")).isInstanceOf(ExchangeRateInvalidResponseException.class);
    }
}
