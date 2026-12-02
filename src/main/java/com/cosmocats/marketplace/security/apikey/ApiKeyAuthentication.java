package com.cosmocats.marketplace.security.apikey;

import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** An API client authenticated by its key. The key itself is not kept. */
public class ApiKeyAuthentication extends AbstractAuthenticationToken {

    public static final String ROLE = "ROLE_REPORTS";

    private final String clientName;

    public ApiKeyAuthentication(String clientName) {
        super(List.of(new SimpleGrantedAuthority(ROLE)));
        this.clientName = clientName;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return null;
    }

    @Override
    public Object getPrincipal() {
        return clientName;
    }
}
