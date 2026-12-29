package com.bookmyshow.security;
import javax.crypto.Mac;
import java.util.Optional;
import java.time.Instant;
import java.security.GeneralSecurityException;
import java.nio.charset.StandardCharsets;
import com.bookmyshow.entity.userEntity;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.security.Key;
import java.util.*;
import java.util.function.Function;
@Service
public class jwtService {
    private static final String VERSION = "version";
    private static final String KIND = "kind";

    private final Key signingKey;
    /** Links in emails have a key of their own, so a link can never be used as a login, or the other way round. */
    private final Key linkKey;
    private final long jwtExpirationMs;
    /** Reads the key once at startup, so a broken or short key stops the app instead of the first login. */
    public jwtService(@Value("${security.jwt.secret}") String jwtSecret,
                      @Value("${security.jwt.expiration-ms}") long jwtExpirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        this.linkKey = Keys.hmacShaKeyFor(derive("links in emails"));
        this.jwtExpirationMs = jwtExpirationMs;
    }
    public String extractUsername(String token) { return extractClaim(token, Claims::getSubject); }
    public String generateToken(userEntity user) {
        return Jwts.builder()
                .setClaims(Map.of("role", user.getRole().name(), "userId", user.getId(), VERSION, user.getTokenVersion()))
                .setSubject(user.getEmail())
                .setIssuedAt(new Date()).setExpiration(new Date(System.currentTimeMillis()+jwtExpirationMs))
                .signWith(signingKey, SignatureAlgorithm.HS256).compact();
    }
    /** False once the user signed out everywhere, changed the password or was switched off. */
    public boolean isTokenValid(String token, AccountDetails account) {
        Integer version = extractClaim(token, claims -> claims.get(VERSION, Integer.class));
        return extractUsername(token).equals(account.getUsername()) && !isTokenExpired(token) && account.isEnabled()
                && (version == null ? 0 : version) == account.getTokenVersion();
    }
    /** The secret part of a link in an email. It stops working when all logins of the user end, as after a new password. */
    public String generateLink(userEntity user, EmailLink kind) {
        return Jwts.builder()
                .setClaims(Map.of(KIND, kind.name(), VERSION, user.getTokenVersion()))
                .setSubject(user.getId().toString())
                .setExpiration(Date.from(Instant.now().plus(kind.validFor)))
                .signWith(linkKey, SignatureAlgorithm.HS256).compact();
    }
    /** The user this link was sent to; empty when it is too old, was used, was made for something else or is not ours. */
    public Optional<userEntity> readLink(String link, EmailLink kind, Function<Long, Optional<userEntity>> findUser) {
        try {
            Claims claims = Jwts.parserBuilder().setSigningKey(linkKey).build().parseClaimsJws(link).getBody();
            if (!kind.name().equals(claims.get(KIND))) return Optional.empty();
            return findUser.apply(Long.valueOf(claims.getSubject()))
                    .filter(user -> user.getIsActive() && claims.get(VERSION, Integer.class) == user.getTokenVersion());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
    private byte[] derive(String purpose) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(signingKey);
            return mac.doFinal(purpose.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
    private boolean isTokenExpired(String t) { return extractClaim(t,Claims::getExpiration).before(new Date()); }
    private <T> T extractClaim(String t, Function<Claims,T> r) { return r.apply(extractAllClaims(t)); }
    private Claims extractAllClaims(String t) {
        return Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(t).getBody();
    }
}
