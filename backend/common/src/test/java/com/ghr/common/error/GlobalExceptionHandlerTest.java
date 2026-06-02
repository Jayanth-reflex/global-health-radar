package com.ghr.common.error;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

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
}
