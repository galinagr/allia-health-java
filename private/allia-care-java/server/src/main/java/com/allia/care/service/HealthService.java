package com.allia.care.service;

import java.util.Map;
import org.springframework.http.ResponseEntity;

public interface HealthService {

    ResponseEntity<Map<String, Object>> getHealthStatus();
}
