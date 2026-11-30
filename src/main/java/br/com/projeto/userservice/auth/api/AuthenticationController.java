package br.com.projeto.userservice.auth.api;

import br.com.projeto.userservice.auth.service.AuthenticationService;
import br.com.projeto.userservice.auth.service.TokenCookieService;
import br.com.projeto.userservice.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {
    private final AuthenticationService authentication;
    private final TokenCookieService cookies;
    private final CurrentUser currentUser;

    public AuthenticationController(AuthenticationService authentication, TokenCookieService cookies, CurrentUser currentUser) {
        this.authentication = authentication;
        this.cookies = cookies;
        this.currentUser = currentUser;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        return cookies.addCookies(authentication.login(request), servletRequest);
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@RequestBody(required = false) RefreshTokenRequest body,
                                                  @CookieValue(name = "refresh_token", required = false) String cookie,
                                                  HttpServletRequest servletRequest) {
        return cookies.addCookies(authentication.refresh(new RefreshTokenRequest(cookies.resolveRefreshToken(body, cookie))), servletRequest);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) { return cookies.clearCookies(request); }

    @GetMapping("/me")
    public AuthenticatedUserResponse me() { return AuthenticatedUserResponse.from(currentUser.principal()); }
}
