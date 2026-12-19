package com.deeksha.failureanalyzer.service;

import com.deeksha.failureanalyzer.domain.FailedTransaction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SignatureServiceTest {

    private final SignatureService service = new SignatureService();

    private static FailedTransaction tx(String gateway, String code, String method, String message) {
        FailedTransaction t = new FailedTransaction();
        t.setGateway(gateway);
        t.setErrorCode(code);
        t.setPaymentMethod(method);
        t.setErrorMessage(message);
        return t;
    }

    @Test
    void numbersAndIdsInTheMessageDoNotChangeTheSignature() {
        String a = service.compute(tx("RAZORPAY", "GATEWAY_TIMEOUT", "UPI",
                "Issuer timed out after 30s for order_ab12cd34ef56"));
        String b = service.compute(tx("razorpay", "gateway_timeout", "upi",
                "Issuer timed out after 45s for order_99ff88aa77bb"));
        assertEquals(a, b);
    }

    @Test
    void differentGatewayOrErrorCodeGivesDifferentSignature() {
        String base = service.compute(tx("RAZORPAY", "GATEWAY_TIMEOUT", "UPI", "Issuer timed out"));
        assertNotEquals(base, service.compute(tx("PAYU", "GATEWAY_TIMEOUT", "UPI", "Issuer timed out")));
        assertNotEquals(base, service.compute(tx("RAZORPAY", "BAD_REQUEST_ERROR", "UPI", "Issuer timed out")));
        assertNotEquals(base, service.compute(tx("RAZORPAY", "GATEWAY_TIMEOUT", "CARD", "Issuer timed out")));
    }

    @Test
    void signatureIsA64CharHexString() {
        String signature = service.compute(tx("RAZORPAY", "X", null, null));
        assertEquals(64, signature.length());
    }
}
