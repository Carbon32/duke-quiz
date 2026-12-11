package com.carbon.quiz.security;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.carbon.quiz.security.response.GoUserResponse;

@Service
public class TokenVerifier {
    private static final Logger log = LoggerFactory.getLogger(TokenVerifier.class);
    private static final int MAX_ATTEMPTS = 5;
    private static final long INITIAL_RETRY_DELAY_MS = 250;

    private final RestClient goAuthClient;

    public TokenVerifier(RestClient goAuthClient) {
        this.goAuthClient = goAuthClient;
    }

    public Long verifyAndGetUserId(String token) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                GoUserResponse user = goAuthClient.get()
                        .uri("/api/v1/user/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .retrieve()
                        .body(GoUserResponse.class);

                if (user == null || user.getId() == null || user.getId() <= 0) {
                    throw new AuthenticationServiceException(
                            "The Go authentication API returned no valid user id");
                }

                return user.getId();
            } catch (HttpClientErrorException.Unauthorized
                     | HttpClientErrorException.Forbidden exception) {
                throw new BadCredentialsException(
                        "The access token is invalid or expired", exception);
            } catch (RestClientException exception) {
                if (!isTransient(exception) || attempt == MAX_ATTEMPTS) {
                    throw unavailable(exception);
                }

                long delay = INITIAL_RETRY_DELAY_MS << (attempt - 1);
                log.warn("Auth API temporarily unavailable; retrying verification ({}/{})",
                        attempt + 1, MAX_ATTEMPTS);
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw unavailable(interrupted);
                }
            }
        }

        throw new AuthenticationServiceException(
                "Could not verify the access token with the Go authentication API");
    }

    private static boolean isTransient(RestClientException exception) {
        if (exception instanceof ResourceAccessException) {
            return true;
        }
        return exception instanceof HttpStatusCodeException statusException
                && statusException.getStatusCode().is5xxServerError();
    }

    private static AuthenticationServiceException unavailable(Throwable cause) {
        return new AuthenticationServiceException(
                "Could not verify the access token with the Go authentication API",
                cause);
    }
}
