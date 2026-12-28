package com.gestaoescalas.schedule.service;

import com.gestaoescalas.schedule.client.ServiceAuthenticationClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceTokenProviderTest {

    @Mock
    private ServiceAuthenticationClient authenticationClient;

    private ServiceTokenProvider tokenProvider;
    private MutableClock clock;

    @BeforeEach
    void setUp() {

        clock = new MutableClock(
                Instant.parse("2026-12-28T12:00:00Z"),
                ZoneOffset.UTC
        );

        tokenProvider = new ServiceTokenProvider(authenticationClient, clock);
    }

    @Test
    void shouldRequestTokenOnFirstCall() {

        when(authenticationClient.requestAccessToken())
                .thenReturn("jwt-token");

        String token = tokenProvider.getAccessToken();

        assertEquals("jwt-token", token);

        verify(authenticationClient, times(1)).requestAccessToken();
    }

    @Test
    void shouldReuseTokenWhileItIsValid() {

        when(authenticationClient.requestAccessToken())
                .thenReturn("jwt-token");

        String firstToken = tokenProvider.getAccessToken();
        String secondToken = tokenProvider.getAccessToken();

        assertEquals(firstToken, secondToken);

        verify(authenticationClient, times(1)).requestAccessToken();
    }

    @Test
    void shouldRefreshTokenAfter270Seconds() {

        when(authenticationClient.requestAccessToken())
                .thenReturn("jwt-token-1", "jwt-token-2");

        String firstToken = tokenProvider.getAccessToken();

        clock.advance(Duration.ofSeconds(269));

        String secondToken = tokenProvider.getAccessToken();

        assertEquals(firstToken, secondToken);

        clock.advance(Duration.ofSeconds(1));

        String thirdToken = tokenProvider.getAccessToken();

        assertEquals("jwt-token-2", thirdToken);

        verify(authenticationClient, times(2)).requestAccessToken();
    }

    @Test
    void shouldRequestOnlyOneTokenWhenMultipleThreadsCallSimultaneously()
            throws Exception {

        when(authenticationClient.requestAccessToken())
                .thenReturn("jwt-token");

        int numberOfThreads = 10;

        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);

        CountDownLatch ready = new CountDownLatch(numberOfThreads);
        CountDownLatch start = new CountDownLatch(1);

        try {

            List<Future<String>> results = new ArrayList<>();

            for (int i = 0; i < numberOfThreads; i++) {

                Future<String> result = executor.submit(() -> {

                    ready.countDown();

                    start.await();

                    return tokenProvider.getAccessToken();
                });

                results.add(result);
            }

            ready.await();

            start.countDown();

            for (Future<String> result : results) {
                assertEquals("jwt-token", result.get());
            }

            verify(authenticationClient, times(1)).requestAccessToken();

        } finally {
            executor.shutdownNow();
        }
    }

    private static class MutableClock extends Clock {

        private Instant currentInstant;

        private final ZoneId zone;

        MutableClock(Instant currentInstant, ZoneId zone) {

            this.currentInstant = currentInstant;
            this.zone = zone;
        }

        void advance(Duration duration) {

            currentInstant = currentInstant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(currentInstant, zone);
        }

        @Override
        public Instant instant() {
            return currentInstant;
        }
    }
}