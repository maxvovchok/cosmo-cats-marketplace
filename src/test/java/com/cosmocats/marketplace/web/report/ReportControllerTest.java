package com.cosmocats.marketplace.web.report;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.application.report.PopularProduct;
import com.cosmocats.marketplace.application.report.ProductReportService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.cosmocats.marketplace.support.WebSecurityTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReportController.class)
@Import(WebSecurityTestConfig.class)
class ReportControllerTest {

    private static final String REPORT = "/api/v1/reports/popular-products";

    private static final String API_KEY = "dev-committee-key";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductReportService reportService;

    @Test
    void defaultsToWholeHistoryAndTen() throws Exception {
        when(reportService.getPopularProducts(Instant.EPOCH, 10))
                .thenReturn(List.of(new PopularProduct(UUID.randomUUID(), "Star Yarn", 7, 3)));

        mockMvc.perform(get(REPORT).header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Star Yarn"))
                .andExpect(jsonPath("$[0].totalQuantity").value(7))
                .andExpect(jsonPath("$[0].orderCount").value(3));
    }

    @Test
    void passesSinceAndLimit() throws Exception {
        when(reportService.getPopularProducts(Instant.parse("2026-11-01T00:00:00Z"), 3)).thenReturn(List.of());

        mockMvc.perform(get(REPORT).header("X-API-Key", API_KEY).param("since", "2026-11-01T00:00:00Z").param("limit", "3")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"limit=0", "limit=101", "since=yesterday"})
    void rejectsInvalidParameters(String query) throws Exception {
        String[] pair = query.split("=");
        mockMvc.perform(get(REPORT).header("X-API-Key", API_KEY).param(pair[0], pair[1]))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(pair[0]));
        verifyNoInteractions(reportService);
    }
}
