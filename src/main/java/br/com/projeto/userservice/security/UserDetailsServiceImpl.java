package br.com.projeto.userservice.security;

import java.util.Locale;

import br.com.projeto.userservice.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    private final UserRepository repository;
    public UserDetailsServiceImpl(UserRepository repository) { this.repository = repository; }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        if (identifier == null || identifier.isBlank()) throw notFound();
        var users = repository.findByIdentifier(identifier.toLowerCase(Locale.ROOT), identifier);
        if (users.size() != 1) throw notFound();
        return new UserPrincipal(users.getFirst(), true);
    }

    private UsernameNotFoundException notFound() {
        return new UsernameNotFoundException("Usuário não encontrado.");
    }
}
