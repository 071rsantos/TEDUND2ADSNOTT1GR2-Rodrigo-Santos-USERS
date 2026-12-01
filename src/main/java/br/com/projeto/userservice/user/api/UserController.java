package br.com.projeto.userservice.user.api;

import java.net.URI;
import java.util.UUID;

import br.com.projeto.userservice.shared.PageResponse;
import br.com.projeto.userservice.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
public class UserController {
    private final UserService service;
    public UserController(UserService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
        var response = service.create(request);
        return ResponseEntity.created(URI.create("/api/usuarios/" + response.id())).body(response);
    }

    @GetMapping
    public PageResponse<UserResponse> list(@RequestParam(name = "pagina", defaultValue = "0") int pagina,
                                           @RequestParam(name = "tamanho", defaultValue = "20") int tamanho) {
        return service.list(pagina, tamanho);
    }

    @GetMapping("/{id}")
    public UserResponse find(@PathVariable UUID id) { return service.find(id); }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserUpdateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/inativacao")
    public UserResponse inactivate(@PathVariable UUID id, @Valid @RequestBody InactivateUserRequest request) {
        return service.inactivate(id, request);
    }

    @GetMapping("/{id}/inativacoes")
    public PageResponse<InactivationHistoryResponse> history(@PathVariable UUID id,
                                                              @RequestParam(name = "pagina", defaultValue = "0") int pagina,
                                                              @RequestParam(name = "tamanho", defaultValue = "20") int tamanho) {
        return service.history(id, pagina, tamanho);
    }
}
