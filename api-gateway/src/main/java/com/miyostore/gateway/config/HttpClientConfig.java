package com.miyostore.gateway.config;

import io.netty.channel.ChannelOption;
import org.springframework.cloud.gateway.config.HttpClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;

/**
 * Reactor Netty HttpClient connection-pool tuning.
 *
 * Root cause of "Connection reset by peer" on Render:
 *   The gateway reuses keep-alive connections from its pool, but Render's
 *   edge proxy silently closes idle connections after ~30 s.  The gateway
 *   doesn't know the connection is dead until it tries to send a request,
 *   at which point the TCP write succeeds but the read fails → 500.
 *
 * Fix:
 *   - maxIdleTime(20 s)       → evict a pooled connection before Render kills it
 *   - evictInBackground(30 s) → background sweep to remove stale connections
 *   - connectTimeout(10 s)    → fast-fail on unreachable upstream
 *   - responseTimeout(60 s)   → guard against slow/hung upstream
 */
@Configuration
public class HttpClientConfig {

    @Bean
    public HttpClientCustomizer connectionPoolCustomizer() {
        ConnectionProvider provider = ConnectionProvider.builder("gateway-pool")
                // Evict idle connections after 20 s — shorter than Render's ~30 s idle timeout
                .maxIdleTime(Duration.ofSeconds(20))
                // Background thread checks every 30 s and removes stale connections
                .evictInBackground(Duration.ofSeconds(30))
                // Maximum lifetime of any connection regardless of activity
                .maxLifeTime(Duration.ofMinutes(5))
                // Pending acquire timeout
                .pendingAcquireTimeout(Duration.ofSeconds(45))
                .build();

        // HttpClient.create(provider) creates a new client bound to the custom pool.
        // Additional options (connect timeout, SO_KEEPALIVE, response timeout)
        // are chained on top.
        return httpClient -> HttpClient.create(provider)
                // TCP connect timeout
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10_000)
                // Gracefully handle half-closed connections
                .option(ChannelOption.SO_KEEPALIVE, true)
                // End-to-end response timeout (overridable per-route in yml)
                .responseTimeout(Duration.ofSeconds(60));
    }
}


