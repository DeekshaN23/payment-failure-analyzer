package com.deeksha.failureanalyzer.web;

import com.deeksha.failureanalyzer.dto.FailureRequest;
import com.deeksha.failureanalyzer.dto.Responses.FailureResponse;
import com.deeksha.failureanalyzer.service.FailureIngestionService;
import com.deeksha.failureanalyzer.service.QueryService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/failures")
@RequiredArgsConstructor
public class FailureController {

    private static final int MAX_BATCH_SIZE = 500;

    private final FailureIngestionService ingestion;
    private final QueryService queries;
    private final Validator validator;

    /** Ingests one failed transaction and returns its group and the (cached or fresh) analysis. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FailureResponse ingest(@Valid @RequestBody FailureRequest request) {
        return ingestion.ingest(request);
    }

    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public List<FailureResponse> ingestBatch(@RequestBody List<FailureRequest> requests) {
        if (requests == null || requests.isEmpty() || requests.size() > MAX_BATCH_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Batch must contain between 1 and " + MAX_BATCH_SIZE + " failures");
        }
        Set<ConstraintViolation<FailureRequest>> violations = new HashSet<>();
        requests.forEach(r -> violations.addAll(validator.validate(r)));
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return ingestion.ingestBatch(requests);
    }

    @GetMapping("/{id}")
    public FailureResponse get(@PathVariable Long id) {
        return queries.getFailure(id);
    }
}
