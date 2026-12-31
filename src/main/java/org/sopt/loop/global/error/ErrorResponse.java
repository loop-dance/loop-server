package org.sopt.loop.global.error;

import java.util.List;

public record ErrorResponse(int status, ErrorCode code, String message, List<FieldError> errors) {}
