package com.deeksha.failureanalyzer.web;

import com.deeksha.failureanalyzer.dto.Mappers;
import com.deeksha.failureanalyzer.dto.Responses.AnalysisDto;
import com.deeksha.failureanalyzer.dto.Responses.GroupDetailResponse;
import com.deeksha.failureanalyzer.dto.Responses.GroupResponse;
import com.deeksha.failureanalyzer.dto.RootCauseSummary;
import com.deeksha.failureanalyzer.service.FailureAnalysisService;
import com.deeksha.failureanalyzer.service.QueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GroupController {

    private final QueryService queries;
    private final FailureAnalysisService analysisService;

    /** Failure groups, largest first. */
    @GetMapping("/groups")
    public List<GroupResponse> listGroups(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return queries.listGroups(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }

    @GetMapping("/groups/{id}")
    public GroupDetailResponse getGroup(@PathVariable Long id) {
        return queries.getGroup(id);
    }

    /** Forces a fresh Claude analysis for the group. */
    @PostMapping("/groups/{id}/reanalyze")
    public AnalysisDto reanalyze(@PathVariable Long id) {
        return Mappers.toDto(analysisService.reanalyze(id));
    }

    /** Rolls groups up by root cause: how many failures, across how many groups, per underlying cause. */
    @GetMapping("/root-causes")
    public List<RootCauseSummary> rootCauses() {
        return queries.rootCauseSummary();
    }
}
