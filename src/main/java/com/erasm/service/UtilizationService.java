package com.erasm.service;

import com.erasm.dto.response.UtilizationResponse;
import java.util.List;

public interface UtilizationService {

    UtilizationResponse getUtilizationForEmployee(Long employeeId);

    List<UtilizationResponse> getUtilizationForAllEmployees();
}
