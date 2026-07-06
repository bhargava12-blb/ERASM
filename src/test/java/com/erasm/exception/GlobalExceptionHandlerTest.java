package com.erasm.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

/**
 * Plain unit test (no Spring context needed) for the exception -> HTTP status
 * mapping in GlobalExceptionHandler. Each handler method is called directly
 * with a mocked HttpServletRequest, the same way Spring would invoke it.
 */
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/employees/99");
    }

    @Test
    void notFoundExceptions_mapTo404() {
        ResponseEntity<ErrorResponse> response =
                handler.handleNotFound(new UserNotFoundException("No user found with id 99"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getMessage()).isEqualTo("No user found with id 99");
        assertThat(response.getBody().getPath()).isEqualTo("/employees/99");
        assertThat(response.getBody().getStatus()).isEqualTo(404);
    }

    @Test
    void allocationException_mapsTo400() {
        ResponseEntity<ErrorResponse> response =
                handler.handleAllocationException(new AllocationException("Employee already 100% allocated"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).isEqualTo("Employee already 100% allocated");
    }

    @Test
    void duplicateResourceException_mapsTo409() {
        ResponseEntity<ErrorResponse> response =
                handler.handleDuplicate(new DuplicateResourceException("An account with this email already exists"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void resourceInUseException_mapsTo409() {
        ResponseEntity<ErrorResponse> response =
                handler.handleResourceInUse(new ResourceInUseException("Employee profile is linked to allocations"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void invalidRequestStateException_mapsTo400() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidState(
                new InvalidRequestStateException("Request cannot be approved because it is currently in DRAFT status"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void badCredentialsException_mapsTo401_andNeverLeaksInternalMessage() {
        ResponseEntity<ErrorResponse> response =
                handler.handleBadCredentials(new BadCredentialsException("Bad credentials"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        // must return the generic client-facing message, not the raw Spring Security exception text
        assertThat(response.getBody().getMessage()).isEqualTo("Invalid email or password");
    }

    @Test
    void accessDeniedException_mapsTo403() {
        ResponseEntity<ErrorResponse> response =
                handler.handleAccessDenied(new AccessDeniedException("Access is denied"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().getMessage()).isEqualTo("You do not have permission to perform this action");
    }

    @Test
    void dataIntegrityViolationException_mapsTo409() {
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrity(
                new DataIntegrityViolationException("constraint violation"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void illegalArgumentException_mapsTo400() {
        // e.g. the invalid-role case: RoleName.fromValue(...) throws this directly
        ResponseEntity<ErrorResponse> response = handler.handleIllegalArgument(
                new IllegalArgumentException("Invalid role 'MANAGERR'. Valid roles are: ADMIN, ..."), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void httpMessageNotReadable_wrappingIllegalArgument_unwrapsTheRealMessage() {
        // Mirrors what actually happens when Jackson fails to deserialize an invalid
        // "role" value: it wraps our IllegalArgumentException from RoleName.fromValue().
        IllegalArgumentException cause = new IllegalArgumentException("Invalid role 'Manager'. Valid roles are: ADMIN, ...");
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("JSON parse error", cause, null);

        ResponseEntity<ErrorResponse> response = handler.handleNotReadable(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).isEqualTo("Invalid role 'Manager'. Valid roles are: ADMIN, ...");
    }

    @Test
    void httpMessageNotReadable_withoutAnIllegalArgumentCause_returnsGenericMessage() {
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("Unexpected end of input", (org.springframework.http.HttpInputMessage) null);

        ResponseEntity<ErrorResponse> response = handler.handleNotReadable(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).isEqualTo("Malformed JSON request body");
    }

    @Test
    void validationException_returns400WithFieldLevelErrors() {
        MethodParameter parameter = mock(MethodParameter.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("registerRequest", "email", "must be a well-formed email address");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getValidationErrors())
                .containsExactly("email: must be a well-formed email address");
    }

    @Test
    void genericException_mapsTo500_withoutLeakingInternalDetails() {
        ResponseEntity<ErrorResponse> response =
                handler.handleGenericException(new RuntimeException("Connection refused: nested SQL driver detail"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        // client should get a safe generic message, never the raw internal exception text
        assertThat(response.getBody().getMessage()).isEqualTo("An unexpected error occurred. Please try again later.");
    }
}
