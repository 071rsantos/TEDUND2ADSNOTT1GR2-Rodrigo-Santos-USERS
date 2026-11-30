package br.com.projeto.userservice.security;

import java.time.Duration;
import java.util.Base64;
import java.util.List;

import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import br.com.projeto.userservice.integration.InstitutionalServiceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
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
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class, InstitutionalServiceProperties.class})
public class SecurityConfiguration {
    private static final int BCRYPT_STRENGTH = 12;

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCryptPasswordEncoder.BCryptVersion.$2B, BCRYPT_STRENGTH);
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsServiceImpl service, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(service);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    JwtEncoder jwtEncoder(JwtProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtKey(properties)));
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
    UrlBasedCorsConfigurationSource corsConfigurationSource(CorsProperties properties, JwtProperties jwt) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(properties.origins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-XSRF-TOKEN", "X-Auth-Transport"));
        config.setExposedHeaders(List.of("Location"));
        config.setAllowCredentials(jwt.cookiesEnabled());
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtProperties jwt, UserJwtConverter converter,
                                             BearerTokenResolver bearerTokenResolver) throws Exception {
        http.cors(cors -> { })
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/refresh", "/api/auth/logout",
                                "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/actuator/health").permitAll()
                        .requestMatchers("/api/usuarios/**").hasRole("ADMINISTRADOR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(bearerTokenResolver)
                        .jwt(jwtConfigurer -> jwtConfigurer.jwtAuthenticationConverter(converter)))
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, exception) -> response.sendError(401)));
        if (jwt.cookiesEnabled()) {
            var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
            http.csrf(csrfConfig -> csrfConfig.csrfTokenRepository(csrf)
                    .ignoringRequestMatchers(new AntPathRequestMatcher("/api/auth/login"),
                            new AntPathRequestMatcher("/api/auth/refresh"),
                            new AntPathRequestMatcher("/api/auth/logout")));
        } else {
            http.csrf(csrf -> csrf.disable());
        }
        return http.build();
    }

    private SecretKeySpec jwtKey(JwtProperties properties) {
        return new SecretKeySpec(Base64.getDecoder().decode(properties.secretBase64()), "HmacSHA256");
    }

}
