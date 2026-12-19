package com.deeksha.failureanalyzer;

import com.deeksha.failureanalyzer.domain.AnalysisResult;
import com.deeksha.failureanalyzer.domain.FailureCategory;
import com.deeksha.failureanalyzer.dto.FailureRequest;
import com.deeksha.failureanalyzer.dto.Responses.FailureResponse;
import com.deeksha.failureanalyzer.dto.RootCauseSummary;
import com.deeksha.failureanalyzer.llm.ClaudeClient;
import com.deeksha.failureanalyzer.llm.ClaudeException;
import com.deeksha.failureanalyzer.repository.FailedTransactionRepository;
import com.deeksha.failureanalyzer.repository.FailureAnalysisRepository;
import com.deeksha.failureanalyzer.repository.FailureGroupRepository;
import com.deeksha.failureanalyzer.service.FailureIngestionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:analyzer;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@AutoConfigureMockMvc
class FailureIngestionIntegrationTest {

    @Autowired FailureIngestionService ingestion;
    @Autowired FailedTransactionRepository transactions;
    @Autowired FailureAnalysisRepository analyses;
    @Autowired FailureGroupRepository groups;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @MockBean ClaudeClient claude;

    @BeforeEach
    void clean() {
        transactions.deleteAll();
        analyses.deleteAll();
        groups.deleteAll();
    }

    private static FailureRequest request(String ref, String gateway, String code, String method, String message) {
        return new FailureRequest(null, ref, "m_1", "u_1", new BigDecimal("499.00"), "INR", method,
                gateway, code, message, null, 1, Instant.now());
    }

    private static AnalysisResult result(String key) {
        return new AnalysisResult(FailureCategory.NETWORK_TIMEOUT, key, "The issuer did not respond.",
                0.8, "Retry with backoff.", true);
    }

    @Test
    void failuresWithTheSameSignatureShareOneGroupAndOneClaudeCall() {
        when(claude.analyze(any(), any())).thenReturn(result("issuer_timeout"));

        ingestion.ingest(request("t1", "RAZORPAY", "GATEWAY_TIMEOUT", "UPI", "Issuer timed out after 30s"));
        ingestion.ingest(request("t2", "RAZORPAY", "GATEWAY_TIMEOUT", "UPI", "Issuer timed out after 45s"));
        FailureResponse third = ingestion.ingest(
                request("t3", "RAZORPAY", "GATEWAY_TIMEOUT", "UPI", "Issuer timed out after 12s"));

        assertEquals(1, groups.count());
        assertEquals(3, transactions.count());
        assertEquals(3, third.groupOccurrences());
        verify(claude, times(1)).analyze(any(), any());
    }

    @Test
    void differentSignaturesGetTheirOwnGroupsButRollUpByRootCause() {
        when(claude.analyze(any(), any())).thenReturn(result("issuer_timeout"));

        ingestion.ingest(request("t1", "RAZORPAY", "GATEWAY_TIMEOUT", "UPI", "Issuer timed out"));
        ingestion.ingest(request("t2", "RAZORPAY", "GATEWAY_TIMEOUT", "UPI", "Issuer timed out"));
        ingestion.ingest(request("t3", "PAYU", "ISSUER_UNAVAILABLE", "UPI", "Issuer system unavailable"));

        assertEquals(2, groups.count());
        verify(claude, times(2)).analyze(any(), any());

        List<RootCauseSummary> summary = analyses.summarizeRootCauses();
        assertEquals(1, summary.size());
        assertEquals("issuer_timeout", summary.get(0).rootCauseKey());
        assertEquals(2, summary.get(0).groupCount());
        assertEquals(3, summary.get(0).failureCount());
    }

    @Test
    void fallsBackToRulesWhenClaudeFailsAndDoesNotHammerTheApi() {
        when(claude.isConfigured()).thenReturn(true);
        when(claude.analyze(any(), any())).thenThrow(new ClaudeException("API down", true));

        FailureResponse first = ingestion.ingest(
                request("t1", "RAZORPAY", "INSUFFICIENT_FUNDS", "CARD", "Insufficient funds in account"));
        ingestion.ingest(request("t2", "RAZORPAY", "INSUFFICIENT_FUNDS", "CARD", "Insufficient funds in account"));

        assertEquals("FALLBACK", first.analysis().source());
        assertEquals(FailureCategory.INSUFFICIENT_FUNDS, first.analysis().category());
        // The second failure is inside the fallback cooldown, so Claude is not called again.
        verify(claude, times(1)).analyze(any(), any());
    }

    @Test
    void apiRejectsInvalidRequestsAndReturnsTheAnalysisForValidOnes() throws Exception {
        when(claude.analyze(any(), any())).thenReturn(result("issuer_timeout"));

        mvc.perform(post("/api/failures").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        String body = mapper.writeValueAsString(Map.of(
                "transactionRef", "txn_1",
                "amount", "250.00",
                "gateway", "RAZORPAY",
                "errorCode", "GATEWAY_TIMEOUT",
                "paymentMethod", "UPI",
                "errorMessage", "Issuer timed out"));
        mvc.perform(post("/api/failures").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.analysis.category").value("NETWORK_TIMEOUT"))
                .andExpect(jsonPath("$.groupOccurrences").value(1));

        mvc.perform(get("/api/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].occurrenceCount").value(1))
                .andExpect(jsonPath("$[0].analysis.rootCauseKey").value("issuer_timeout"));

        mvc.perform(get("/api/root-causes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].failureCount").value(1));
    }
}
