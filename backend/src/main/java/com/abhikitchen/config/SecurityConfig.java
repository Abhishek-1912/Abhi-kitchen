package com.abhikitchen.config;

import com.abhikitchen.auth.service.TokenService;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** Deny by default. Role checks follow the API catalogue; ownership checks live in the services. */
@Configuration
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String KITCHEN = "KITCHEN_STAFF";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, TokenService tokens, UserAccounts accounts,
            @Value("${app.api-docs-public}") boolean apiDocsPublic) throws Exception {
        AuthenticationEntryPoint unauthorized =
                (request, response, e) -> write(response, 401, "UNAUTHORIZED", "Please sign in");
        AccessDeniedHandler forbidden =
                (request, response, e) -> write(response, 403, "FORBIDDEN", "You do not have access to this");
        return http
                // Requests authenticate with a bearer header. The only cookie is SameSite=Strict and auth-only.
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
                    if (apiDocsPublic) {
                        auth.requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll();
                    }
                    auth.requestMatchers(HttpMethod.POST, "/api/v1/auth/send-otp", "/api/v1/auth/verify-otp",
                            "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh",
                            "/api/v1/auth/logout").permitAll();
                    auth.requestMatchers(HttpMethod.GET, "/uploads/**").permitAll();
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/settings/public", "/api/v1/categories",
                            "/api/v1/food-items", "/api/v1/food-items/*", "/api/v1/banners").permitAll();
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/admin/orders", "/api/v1/admin/orders/*",
                            "/api/v1/admin/kitchen/orders").hasAnyRole(ADMIN, KITCHEN);
                    auth.requestMatchers(HttpMethod.PUT, "/api/v1/admin/orders/*/status").hasAnyRole(ADMIN, KITCHEN);
                    auth.requestMatchers(HttpMethod.PATCH, "/api/v1/admin/food-items/*/availability")
                            .hasAnyRole(ADMIN, KITCHEN);
                    auth.requestMatchers("/api/v1/admin/**").hasRole(ADMIN);
                    auth.requestMatchers(HttpMethod.POST, "/api/v1/delivery/webhooks/*").permitAll();
                    auth.requestMatchers("/api/v1/delivery/**").hasRole("DELIVERY_PARTNER");
                    // The socket is authenticated by the token in its STOMP CONNECT frame.
                    auth.requestMatchers("/ws").permitAll();
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/orders/*/tracking")
                            .hasAnyRole(ADMIN, "CUSTOMER", "DELIVERY_PARTNER");
                    // Online payment is not connected; a webhook would be authenticated by its signature.
                    auth.requestMatchers(HttpMethod.POST, "/api/v1/payments/webhooks/*").permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/api/v1/payments/create-order", "/api/v1/payments/verify")
                            .hasRole("CUSTOMER");
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/payments/*").hasAnyRole(ADMIN, "CUSTOMER");
                    auth.requestMatchers("/api/v1/payments/**").hasRole(ADMIN);
                    auth.requestMatchers("/api/v1/customers/**", "/api/v1/cart/**", "/api/v1/coupons/**",
                            "/api/v1/orders", "/api/v1/orders/**", "/api/v1/reviews/**",
                            "/api/v1/notifications/consent").hasRole("CUSTOMER");
                    auth.anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.decoder(tokens.accessTokenDecoder())
                                .jwtAuthenticationConverter(currentAccount(accounts)))
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
                .build();
    }

    /** Role and status are read on every request, so deactivation and deletion take effect at once. */
    private static Converter<Jwt, AbstractAuthenticationToken> currentAccount(UserAccounts accounts) {
        return jwt -> {
            UserAccount account = accounts.findById(UUID.fromString(jwt.getSubject()))
                    .filter(UserAccount::active)
                    .orElseThrow(() -> new BadCredentialsException("Account is not active"));
            return new UsernamePasswordAuthenticationToken(account.id(), null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + account.role().name())));
        };
    }

    private static void write(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\",\"fieldErrors\":{}}");
    }

    /** Replaces Spring Boot's generated default user. */
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("Not used");
        };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(allowedOrigins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
        cors.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    FilterRegistrationBean<AuthRateLimitFilter> authRateLimit(
            @Value("${app.rate-limit.auth-per-minute}") int perMinute) {
        var registration = new FilterRegistrationBean<>(new AuthRateLimitFilter(perMinute));
        registration.addUrlPatterns("/api/v1/auth/*", "/api/v1/customers/profile/contact/*");
        // After the security filter, so CORS headers are already on a refused response.
        registration.setOrder(0);
        return registration;
    }
}
