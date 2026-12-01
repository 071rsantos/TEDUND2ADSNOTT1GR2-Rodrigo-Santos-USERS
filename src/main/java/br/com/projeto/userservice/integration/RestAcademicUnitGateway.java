package br.com.projeto.userservice.integration;

import java.util.UUID;

import br.com.projeto.userservice.shared.BusinessException;
import br.com.projeto.userservice.security.InternalKeyProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

/**
 * Anti-corruption layer: only the external identifier crosses the service boundary.
 * The institutional service must expose the status contract used below.
 */
@Component
public class RestAcademicUnitGateway implements AcademicUnitGateway {
    private final InstitutionalServiceProperties properties;
    private final InternalKeyProperties internalKey;
    private final org.springframework.web.client.RestTemplate restTemplate;

    public RestAcademicUnitGateway(InstitutionalServiceProperties properties, InternalKeyProperties internalKey,
                                   RestTemplateBuilder builder) {
        this.properties = properties;
        this.internalKey = internalKey;
        this.restTemplate = builder.build();
    }

    @Override
    public void requireActive(UUID academicCenterId) {
        if (academicCenterId == null) return;
        if (properties.baseUrl() == null || properties.baseUrl().isBlank()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "A integração institucional não está configurada para validar o centro acadêmico.");
        }
        try {
            var headers = new HttpHeaders();
            if (internalKey.key() != null && !internalKey.key().isBlank()) headers.set("X-Internal-Key", internalKey.key());
            var status = restTemplate.exchange(properties.baseUrl().replaceAll("/$", "")
                    + "/interno/centros-academicos/" + academicCenterId + "/status", HttpMethod.GET,
                    new HttpEntity<>(headers), AcademicCenterStatus.class).getBody();
            if (status == null || !status.ativo() || !status.instituicaoAtiva()) {
                throw new BusinessException(HttpStatus.CONFLICT,
                        "O centro acadêmico ou a instituição está inativo.");
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY,
                    "Não foi possível validar o centro acadêmico no serviço institucional.");
        }
    }

    private record AcademicCenterStatus(UUID id, boolean ativo, boolean instituicaoAtiva) { }
}
