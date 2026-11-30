package br.com.projeto.userservice.integration;

import java.util.UUID;
import br.com.projeto.userservice.shared.BusinessException;
import br.com.projeto.userservice.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/usuarios")
public class InternalUserContextController {
    private final UserRepository users;
    public InternalUserContextController(UserRepository users) { this.users = users; }
    @GetMapping("/{id}/contexto")
    public InternalUserContextResponse context(@PathVariable UUID id) {
        var user = users.findById(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        return InternalUserContextResponse.from(user);
    }
}
