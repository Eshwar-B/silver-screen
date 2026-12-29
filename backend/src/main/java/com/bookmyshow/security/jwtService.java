package com.bookmyshow.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import java.security.Key;
import java.util.*;
import java.util.function.Function;
@Service
public class jwtService {
    private final Key signingKey;
    private final long jwtExpirationMs;
    /** Reads the key once at startup, so a broken or short key stops the app instead of the first login. */
    public jwtService(@Value("${security.jwt.secret}") String jwtSecret,
                      @Value("${security.jwt.expiration-ms}") long jwtExpirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        this.jwtExpirationMs = jwtExpirationMs;
    }
    public String extractUsername(String token) { return extractClaim(token, Claims::getSubject); }
    public String generateToken(UserDetails userDetails, Map<String,Object> extra) {
        return Jwts.builder().setClaims(extra).setSubject(userDetails.getUsername())
                .setIssuedAt(new Date()).setExpiration(new Date(System.currentTimeMillis()+jwtExpirationMs))
                .signWith(signingKey, SignatureAlgorithm.HS256).compact();
    }
    public String generateToken(UserDetails ud) { return generateToken(ud, new HashMap<>()); }
    public boolean isTokenValid(String token, UserDetails ud) {
        return extractUsername(token).equals(ud.getUsername()) && !isTokenExpired(token);
    }
    private boolean isTokenExpired(String t) { return extractClaim(t,Claims::getExpiration).before(new Date()); }
    private <T> T extractClaim(String t, Function<Claims,T> r) { return r.apply(extractAllClaims(t)); }
    private Claims extractAllClaims(String t) {
        return Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(t).getBody();
    }
}
