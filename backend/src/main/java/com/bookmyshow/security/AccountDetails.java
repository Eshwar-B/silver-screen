package com.bookmyshow.security;

import com.bookmyshow.entity.userEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

/** A user as Spring Security sees it, with the number that a login must carry. */
public class AccountDetails extends User {

    private final int tokenVersion;

    public AccountDetails(userEntity user) {
        super(user.getEmail(), user.getPassword(), user.getIsActive(), true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
        this.tokenVersion = user.getTokenVersion();
    }

    public int getTokenVersion() {
        return tokenVersion;
    }
}
