package com.loanorigination.bff.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

/**
 * Extracts the 'role' claim from a JWT and converts it to a Spring Security
 * {@link GrantedAuthority} so that {@code @PreAuthorize("hasRole('ADMIN')")}
 * works on reactive controller methods.
 *
 * Convention: the 'role' claim holds a single string such as "CUSTOMER" or
 * "ADMIN". It is mapped to "ROLE_CUSTOMER" / "ROLE_ADMIN" respectively to
 * satisfy Spring Security's default role prefix.
 */
@Component
public class JwtAuthenticationConverter implements Converter<Jwt, Mono<AbstractAuthenticationToken>> {

    private static final String ROLE_CLAIM = "role";
    private static final String ROLE_PREFIX = "ROLE_";

    @Override
    public Mono<AbstractAuthenticationToken> convert(Jwt jwt) {
        List<GrantedAuthority> authorities = extractAuthorities(jwt);
        return Mono.just(new JwtAuthenticationToken(jwt, authorities));
    }

    private List<GrantedAuthority> extractAuthorities(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        // Single-role claim (e.g. "CUSTOMER", "ADMIN")
        String role = jwt.getClaimAsString(ROLE_CLAIM);
        if (role != null && !role.isBlank()) {
            String roleName = role.startsWith(ROLE_PREFIX) ? role : ROLE_PREFIX + role;
            authorities.add(new SimpleGrantedAuthority(roleName));
        }

        return authorities;
    }
}
