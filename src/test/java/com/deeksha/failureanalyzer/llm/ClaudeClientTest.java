package com.deeksha.failureanalyzer.llm;

import com.deeksha.failureanalyzer.config.AnthropicProperties;
import com.deeksha.failureanalyzer.domain.AnalysisResult;
import com.deeksha.failureanalyzer.domain.FailedTransaction;
import com.deeksha.failureanalyzer.domain.FailureCategory;
import com.deeksha.failureanalyzer.domain.GroupStats;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaudeClientTest {

    private final ClaudeClient client = new ClaudeClient(
            null,
            new AnthropicProperties("test-key", "claude-sonnet-5-5", "http://localhost", 1024, 30, 5),
            new ObjectMapper());

    @Test
    void parsesJsonWrappedInCodeFencesAndNormalizesTheKey() {
        String text = """
                Here is the analysis:
                ```json
                {"category":"NETWORK_TIMEOUT","root_cause_key":"Issuer Timeout!","root_cause":"The issuer bank did not respond in time.","confidence":0.82,"suggested_fix":"Retry with backoff.","retryable":true}
                ```
                """;
        AnalysisResult result = client.parseAndValidate(text);
        assertEquals(FailureCategory.NETWORK_TIMEOUT, result.category());
        assertEquals("issuer_timeout", result.rootCauseKey());
        assertEquals(0.82, result.confidence());
        assertTrue(result.retryable());
    }

    @Test
    void unknownCategoryBecomesUnknown() {
        AnalysisResult result = client.parseAndValidate(
                "{\"category\":\"MADE_UP\",\"root_cause_key\":\"x\",\"root_cause\":\"r\","
                        + "\"confidence\":0.5,\"suggested_fix\":\"f\",\"retryable\":false}");
        assertEquals(FailureCategory.UNKNOWN, result.category());
    }

    @Test
    void rejectsConfidenceOutsideZeroToOne() {
        assertThrows(ClaudeException.class, () -> client.parseAndValidate(
                "{\"category\":\"UNKNOWN\",\"root_cause_key\":\"x\",\"root_cause\":\"r\","
                        + "\"confidence\":1.7,\"suggested_fix\":\"f\",\"retryable\":false}"));
    }

    @Test
    void rejectsMissingRequiredFields() {
        assertThrows(ClaudeException.class, () -> client.parseAndValidate(
                "{\"category\":\"UNKNOWN\",\"root_cause_key\":\"x\",\"confidence\":0.5,\"retryable\":false}"));
    }

    @Test
    void rejectsOutputWithoutJson() {
        assertThrows(ClaudeException.class, () -> client.parseAndValidate("I could not analyze this."));
    }

    @Test
    void promptNeverContainsCardNumbersEmailsOrPhones() {
        FailedTransaction t = new FailedTransaction();
        t.setGateway("RAZORPAY");
        t.setErrorCode("CARD_DECLINED");
        t.setPaymentMethod("CARD");
        t.setAmount(new BigDecimal("499.00"));
        t.setCurrency("INR");
        t.setErrorMessage("Card 4111111111111111 declined for jane@example.com, phone 9876543210");
        GroupStats stats = new GroupStats(3, 2, 1.5, new BigDecimal("1497.00"), Instant.now(), Instant.now());

        String prompt = client.buildUserMessage(t, stats);

        assertFalse(prompt.contains("4111111111111111"));
        assertFalse(prompt.contains("jane@example.com"));
        assertFalse(prompt.contains("9876543210"));
        assertTrue(prompt.contains("[REDACTED_CARD]"));
    }
}
