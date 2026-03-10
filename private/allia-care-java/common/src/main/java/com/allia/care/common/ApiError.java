package com.allia.care.common;

import java.time.Instant;
import java.util.List;

public record ApiError(
    int status,
    String error,
    List<String> message,
    String path,
    Instant timestamp
) {}
