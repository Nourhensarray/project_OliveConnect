package tn.isims.oliveconnect.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import tn.isims.oliveconnect.entity.User;

public class CustomUserDetails implements UserDetails {

    private final User user;
    private final List<String> droits;
    private final List<GrantedAuthority> authorities;

    public CustomUserDetails(User user, List<String> droits) {
        this.user = user;
        this.droits = droits != null ? List.copyOf(droits) : List.of();
        List<GrantedAuthority> auths = new ArrayList<>();
        auths.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        for (String droit : this.droits) {
            auths.add(new SimpleGrantedAuthority(droit));
        }
        this.authorities = List.copyOf(auths);
    }

    public User getUser() {
        return user;
    }

    public List<String> getDroits() {
        return droits;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return user.isActif();
    }
}
