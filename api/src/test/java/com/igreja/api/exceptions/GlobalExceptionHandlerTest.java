package com.igreja.api.exceptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void malformedJsonReturnsBadRequestWithoutInternalDetails() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/users");

        var response = handler.handleMalformedRequest(
                new HttpMessageNotReadableException("private parser detail", null),
                request);

        assertEquals(400, response.getStatusCode().value());
        assertFalse(response.getBody().message().contains("private parser detail"));
    }

    @Test
    void dataIntegrityViolationReturnsConflictWithoutDatabaseDetails() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/users");

        var response = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("private database detail"),
                request);

        assertEquals(409, response.getStatusCode().value());
        assertFalse(response.getBody().message().contains("private database detail"));
    }

    @Test
    void badRequestDoesNotExposeIllegalArgumentMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/users");

        var response = handler.handleBadRequest(
                new IllegalArgumentException("private implementation detail"),
                request);

        assertEquals(400, response.getStatusCode().value());
        assertFalse(response.getBody().message().contains("private implementation detail"));
    }

    @Test
    void serverStatusDoesNotExposeUpstreamReason() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/integration");

        var response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "private upstream detail"),
                request);

        assertEquals(503, response.getStatusCode().value());
        assertFalse(response.getBody().message().contains("private upstream detail"));
    }
}
