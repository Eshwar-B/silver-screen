package com.bookmyshow.security;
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

    private final Key signingKey;
    private final long jwtExpirationMs;
    /** Reads the key once at startup, so a broken or short key stops the app instead of the first login. */
    public jwtService(@Value("${security.jwt.secret}") String jwtSecret,
                      @Value("${security.jwt.expiration-ms}") long jwtExpirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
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
    private boolean isTokenExpired(String t) { return extractClaim(t,Claims::getExpiration).before(new Date()); }
    private <T> T extractClaim(String t, Function<Claims,T> r) { return r.apply(extractAllClaims(t)); }
    private Claims extractAllClaims(String t) {
        return Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(t).getBody();
    }
}
