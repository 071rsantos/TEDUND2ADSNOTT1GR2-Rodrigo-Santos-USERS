package br.com.projeto.userservice.integration;

import java.util.Set;
import java.util.UUID;

import br.com.projeto.userservice.security.InternalKeyProperties;
import br.com.projeto.userservice.shared.BusinessException;
import br.com.projeto.userservice.user.domain.InactivationReason;
import br.com.projeto.userservice.user.domain.User;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class RestSecurityAccountGateway implements SecurityAccountGateway {
    private final SecurityServiceProperties properties;
    private final InternalKeyProperties internalKey;
    private final RestTemplate client;

    public RestSecurityAccountGateway(SecurityServiceProperties properties, InternalKeyProperties internalKey,
                                      RestTemplateBuilder builder) {
        this.properties = properties;
        this.internalKey = internalKey;
        this.client = builder.build();
    }

    @Override
    public void synchronize(User user) {
        exchange(HttpMethod.PUT, "/internal/contas/" + user.getId(),
                new SecurityAccountSyncRequest(user.getInstitutionalEmail(), user.getRegistration(),
                        user.getPasswordHash(), user.isActive(), user.profiles()));
    }

    @Override
    public void inactivate(UUID userId, InactivationReason reason, UUID authorId) {
        exchange(HttpMethod.PATCH, "/internal/contas/" + userId + "/inativacao",
                new SecurityAccountInactivationRequest(reason, authorId));
    }

    private void exchange(HttpMethod method, String path, Object body) {
        if (properties.baseUrl() == null || properties.baseUrl().isBlank()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "SECURITY_SERVICE_BASE_URL não está configurada.");
        }
        try {
            client.exchange(properties.baseUrl().replaceAll("/$", "") + path, method,
                    new HttpEntity<>(body, headers()), Void.class);
        } catch (RestClientException exception) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY,
                    "Não foi possível sincronizar a conta no serviço de segurança.");
        }
    }

    private HttpHeaders headers() {
        var headers = new HttpHeaders();
        headers.set("X-Internal-Key", internalKey.key());
        return headers;
    }

    private record SecurityAccountSyncRequest(String email, String registration, String passwordHash,
                                             boolean active, Set<?> profiles) { }
    private record SecurityAccountInactivationRequest(InactivationReason reason, UUID authorId) { }
}
