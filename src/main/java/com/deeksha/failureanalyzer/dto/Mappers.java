package com.deeksha.failureanalyzer.dto;

import com.deeksha.failureanalyzer.domain.FailedTransaction;
import com.deeksha.failureanalyzer.domain.FailureAnalysis;
import com.deeksha.failureanalyzer.domain.FailureGroup;
import com.deeksha.failureanalyzer.dto.Responses.AnalysisDto;
import com.deeksha.failureanalyzer.dto.Responses.FailureItem;
import com.deeksha.failureanalyzer.dto.Responses.FailureResponse;
import com.deeksha.failureanalyzer.dto.Responses.GroupResponse;

public final class Mappers {

    private Mappers() {
    }

    public static AnalysisDto toDto(FailureAnalysis a) {
        if (a == null) {
            return null;
        }
        return new AnalysisDto(a.getCategory(), a.getRootCauseKey(), a.getRootCause(), a.getConfidence(),
                a.getSuggestedFix(), a.isRetryable(), a.getSource(), a.getModel());
    }

    public static GroupResponse toGroupResponse(FailureGroup g, FailureAnalysis a) {
        return new GroupResponse(g.getId(), g.getSignature(), g.getGateway(), g.getErrorCode(), g.getPaymentMethod(),
                g.getOccurrenceCount(), g.getTotalAmount(), g.getFirstSeenAt(), g.getLastSeenAt(), toDto(a));
    }

    public static FailureResponse toFailureResponse(Long failureId, String transactionRef, FailureGroup g,
                                                    FailureAnalysis a) {
        return new FailureResponse(failureId, transactionRef, g.getId(), g.getSignature(),
                g.getOccurrenceCount(), toDto(a));
    }

    public static FailureItem toItem(FailedTransaction t) {
        return new FailureItem(t.getId(), t.getTransactionRef(), t.getMerchantId(), t.getAmount(),
                t.getErrorMessage(), t.getRetryCount(), t.getFailedAt());
    }
}
