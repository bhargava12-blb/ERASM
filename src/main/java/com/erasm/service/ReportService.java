package com.erasm.service;

import com.erasm.dto.response.ProjectAllocationReportResponse;
import com.erasm.dto.response.SkillReportResponse;
import com.erasm.dto.response.UtilizationResponse;
import java.util.List;

public interface ReportService {

    List<SkillReportResponse> getSkillReport();

    List<UtilizationResponse> getUtilizationReport();

    ProjectAllocationReportResponse getProjectAllocationReport(Long projectId);
}
