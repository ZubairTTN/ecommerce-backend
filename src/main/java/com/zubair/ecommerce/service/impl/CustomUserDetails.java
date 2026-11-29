package com.zubair.ecommerce.service.impl;
import com.zubair.ecommerce.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class CustomUserDetails implements UserDetails {

    private final User user;
    private final List<SimpleGrantedAuthority> authorities;

    public CustomUserDetails(User user)
    {
        this.user = user;

        this.authorities = user.getUserRoles()
                .stream()
                .map(assignment -> new SimpleGrantedAuthority(
                        assignment.getRole().getAuthority().name()
                ))
                .toList();
    }

    public UUID getUserId()
    {
        return user.getId();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public String getPassword()
    {
        return user.getHashedPassword();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities()
    {
        return authorities;
    }

    @Override
    public boolean isAccountNonExpired()
    {
        return !user.isExpired();
    }

    @Override
    public boolean isAccountNonLocked()
    {
        return !user.isLocked();
    }

    @Override
    public boolean isCredentialsNonExpired()
    {
        return true;
    }

    @Override
    public boolean isEnabled()
    {
        return user.isActive() && !user.isDeleted();
    }

}
