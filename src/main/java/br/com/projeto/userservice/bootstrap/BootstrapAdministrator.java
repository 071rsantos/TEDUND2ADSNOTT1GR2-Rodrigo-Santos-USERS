package br.com.projeto.userservice.bootstrap;

import java.time.Clock;

import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.User;
import br.com.projeto.userservice.user.repository.UserRepository;
import jakarta.validation.Validator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Creates the first administrator only when explicitly enabled and the database is empty. */
@Component
@Profile("!demo")
@ConditionalOnProperty(name = "app.bootstrap.enabled", havingValue = "true")
public class BootstrapAdministrator implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Environment environment;
    private final Validator validator;
    private final Clock clock;

    public BootstrapAdministrator(UserRepository users, PasswordEncoder encoder, Environment environment,
                                  Validator validator, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.environment = environment;
        this.validator = validator;
        this.clock = clock;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;
        var name = property("NAME");
        var email = property("EMAIL");
        var registration = property("REGISTRATION");
        var phone = property("PHONE");
        var password = property("PASSWORD");
        if (isBlank(name) || isBlank(email) || isBlank(registration) || isBlank(phone) || isBlank(password)
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Bootstrap exige todas as credenciais do administrador e senha de até 72 bytes.");
        }
        var user = new User(name, email, registration, phone, encoder.encode(password), AccessProfile.ADMINISTRADOR,
                null, null, clock.instant());
        if (!validator.validate(user).isEmpty()) {
            throw new IllegalStateException("Dados do administrador inicial inválidos.");
        }
        users.saveAndFlush(user);
    }

    private String property(String field) { return environment.getProperty("BOOTSTRAP_ADMIN_" + field); }
    private boolean isBlank(String value) { return value == null || value.isBlank(); }
}
