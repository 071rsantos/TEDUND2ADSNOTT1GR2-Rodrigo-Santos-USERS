package br.com.projeto.userservice.security;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

import br.com.projeto.userservice.user.domain.AccessProfile;
import br.com.projeto.userservice.user.domain.AcademicType;
import br.com.projeto.userservice.user.domain.User;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public final class UserPrincipal implements UserDetails, CredentialsContainer {
    private final UUID id;
    private final String email;
    private final String registration;
    private final AccessProfile primaryProfile;
    private final Set<AccessProfile> profiles;
    private final String fullName;
    private final AcademicType academicType;
    private final boolean active;
    private String passwordHash;

    public UserPrincipal(User user, boolean includePassword) {
        id = user.getId();
        email = user.getInstitutionalEmail();
        registration = user.getRegistration();
        primaryProfile = user.getPrimaryProfile();
        profiles = Set.copyOf(user.profiles());
        fullName = user.getFullName();
        academicType = user.getAcademicType();
        active = user.isActive();
        passwordHash = includePassword ? user.getPasswordHash() : null;
    }

    public UUID id() { return id; }
    public String email() { return email; }
    public String registration() { return registration; }
    public AccessProfile primaryProfile() { return primaryProfile; }
    public Set<AccessProfile> profiles() { return profiles; }
    public String fullName() { return fullName; }
    public AcademicType academicType() { return academicType; }
    @Override public String getUsername() { return registration; }
    @Override public String getPassword() { return passwordHash; }
    @Override public boolean isEnabled() { return active; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return profiles.stream().map(p -> new SimpleGrantedAuthority("ROLE_" + p.name())).toList();
    }
    @Override public void eraseCredentials() { passwordHash = null; }
    @Override public String toString() { return "UserPrincipal[id=" + id + ", profiles=" + profiles + "]"; }
}
