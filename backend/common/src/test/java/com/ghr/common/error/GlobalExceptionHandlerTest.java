package com.ghr.common.error;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFoundMapsToProblemDetail404() {
        ProblemDetail pd = handler.handleNotFound(new ResourceNotFoundException("disease 'xyz' not found"));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(pd.getDetail()).isEqualTo("disease 'xyz' not found");
        assertThat(pd.getTitle()).isEqualTo("Resource not found");
    }

    @Test
    void badRequestMapsToProblemDetail400() {
        ProblemDetail pd = handler.handleBadRequest(new BadRequestException("'from' must be on or before 'to'"));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail()).isEqualTo("'from' must be on or before 'to'");
        assertThat(pd.getTitle()).isEqualTo("Bad request");
    }

    @Test
    void missingParameterMapsToProblemDetail400() {
        ProblemDetail pd = handler.handleInvalidParameter(
                new MissingServletRequestParameterException("disease", "String"));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail()).isEqualTo("Missing required parameter 'disease'");
        assertThat(pd.getTitle()).isEqualTo("Invalid request parameter");
    }
}
