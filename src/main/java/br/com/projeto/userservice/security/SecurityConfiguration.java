package br.com.projeto.userservice.security;

import java.time.Duration;
import java.util.Base64;
import java.util.List;

import javax.crypto.spec.SecretKeySpec;

import br.com.projeto.userservice.integration.InstitutionalServiceProperties;
import br.com.projeto.userservice.integration.SecurityServiceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class, GatewaySecretProperties.class,
        InternalKeyProperties.class, InstitutionalServiceProperties.class, SecurityServiceProperties.class})
public class SecurityConfiguration {
    private static final int BCRYPT_STRENGTH = 12;

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCryptPasswordEncoder.BCryptVersion.$2B, BCRYPT_STRENGTH);
    }

    @Bean
    GatewaySecretFilter gatewaySecretFilter(GatewaySecretProperties properties) {
        return new GatewaySecretFilter(properties);
    }

    @Bean
    InternalKeyFilter internalKeyFilter(InternalKeyProperties properties) {
        return new InternalKeyFilter(properties);
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties properties, java.time.Clock clock) {
        var decoder = NimbusJwtDecoder.withSecretKey(jwtKey(properties)).macAlgorithm(MacAlgorithm.HS256).build();
        var timestamp = new JwtTimestampValidator(Duration.ZERO);
        timestamp.setClock(clock);
        OAuth2TokenValidator<Jwt> requiredClaims = jwt -> {
            if (jwt.getIssuedAt() == null || jwt.getExpiresAt() == null || jwt.getSubject() == null
                    || !jwt.getExpiresAt().isAfter(jwt.getIssuedAt())) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            }
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timestamp,
                new JwtIssuerValidator(properties.issuer()), requiredClaims));
        return decoder;
    }

    @Bean
    BearerTokenResolver bearerTokenResolver() {
        var resolver = new DefaultBearerTokenResolver();
        return request -> {
            var headerToken = resolver.resolve(request);
            if (headerToken != null) return headerToken;
            if (request.getCookies() != null) {
                for (var cookie : request.getCookies()) {
                    if ("access_token".equals(cookie.getName()) && cookie.getValue() != null
                            && !cookie.getValue().isBlank()) return cookie.getValue();
                }
            }
            return null;
        };
    }

    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(properties.origins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-XSRF-TOKEN", "X-Auth-Transport",
                "X-Gateway-Secret", "X-Internal-Key"));
        config.setExposedHeaders(List.of("Location"));
        config.setAllowCredentials(false);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UserJwtConverter converter,
                                             BearerTokenResolver bearerTokenResolver,
                                             GatewaySecretFilter gatewaySecretFilter, InternalKeyFilter internalKeyFilter,
                                             CorsProperties corsProperties) throws Exception {
        if (corsProperties.origins().isEmpty()) http.cors(cors -> cors.disable());
        else http.cors(cors -> { });
        http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/internal/**", "/interno/**").permitAll()
                        .requestMatchers("/api/usuarios/**").hasRole("ADMINISTRADOR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(bearerTokenResolver)
                        .jwt(jwtConfigurer -> jwtConfigurer.jwtAuthenticationConverter(converter)))
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, exception) -> response.sendError(401)))
                .addFilterBefore(gatewaySecretFilter, BearerTokenAuthenticationFilter.class)
                .addFilterBefore(internalKeyFilter, BearerTokenAuthenticationFilter.class)
                .csrf(csrf -> csrf.disable());
        return http.build();
    }

    private SecretKeySpec jwtKey(JwtProperties properties) {
        return new SecretKeySpec(Base64.getDecoder().decode(properties.secretBase64()), "HmacSHA256");
    }

}
