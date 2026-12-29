package com.example.boilerplate.security.config;

import com.example.boilerplate.config.properties.SecurityProperties;
import com.example.boilerplate.security.handler.RestAccessDeniedHandler;
import com.example.boilerplate.security.handler.RestAuthenticationEntryPoint;
import com.example.boilerplate.security.handler.SecurityErrorWriter;
import com.example.boilerplate.security.jwt.DatabaseJwtAuthenticationConverter;
import com.example.boilerplate.security.ratelimit.RateLimitFilter;
import com.example.boilerplate.security.ratelimit.RateLimiter;
import jakarta.servlet.DispatcherType;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.DelegatingRequestMatcherHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String CSP_HEADER = "Content-Security-Policy";

    private final SecurityProperties properties;
    private final RestAuthenticationEntryPoint entryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DatabaseJwtAuthenticationConverter converter,
            RateLimiter rateLimiter,
            SecurityErrorWriter errorWriter) throws Exception {
        RequestMatcher publicEndpoints = anyOf(properties.publicEndpoints());
        RequestMatcher docs = PathPatternRequestMatcher.pathPattern("/swagger-ui/**");
        SecurityProperties.Headers headers = properties.headers();

        http
                // Credentials travel only in the Authorization header, never in cookies.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(headers.hstsMaxAge().toSeconds()))
                        .permissionsPolicyHeader(policy -> policy.policy(headers.permissionsPolicy()))
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(docs,
                                new StaticHeadersWriter(CSP_HEADER, headers.docsContentSecurityPolicy())))
                        .addHeaderWriter(new DelegatingRequestMatcherHeaderWriter(new NegatedRequestMatcher(docs),
                                new StaticHeadersWriter(CSP_HEADER, headers.contentSecurityPolicy()))))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(publicEndpoints).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(bearerTokenResolver(publicEndpoints))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));

        if (properties.rateLimit().enabled()) {
            http.addFilterAfter(
                    new RateLimitFilter(rateLimiter, errorWriter, properties.rateLimit().paths()), CorsFilter.class);
        }
        return http.build();
    }

    /** Ignores stale bearer tokens on public endpoints so clients can still log in or refresh. */
    private static BearerTokenResolver bearerTokenResolver(RequestMatcher publicEndpoints) {
        DefaultBearerTokenResolver delegate = new DefaultBearerTokenResolver();
        return request -> publicEndpoints.matches(request) ? null : delegate.resolve(request);
    }

    private CorsConfigurationSource corsConfigurationSource() {
        SecurityProperties.Cors cors = properties.cors();
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(cors.allowedOrigins());
        configuration.setAllowedMethods(cors.allowedMethods());
        configuration.setAllowedHeaders(cors.allowedHeaders());
        configuration.setExposedHeaders(cors.exposedHeaders());
        configuration.setAllowCredentials(cors.allowCredentials());
        configuration.setMaxAge(cors.maxAge());
        configuration.validateAllowCredentials();
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static RequestMatcher anyOf(List<String> paths) {
        if (paths.isEmpty()) {
            return request -> false;
        }
        return new OrRequestMatcher(paths.stream()
                .<RequestMatcher>map(PathPatternRequestMatcher::pathPattern)
                .toList());
    }
}
