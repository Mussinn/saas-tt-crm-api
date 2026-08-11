package kz.teethtech.crm.infrastructure.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Base64;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

@Component
public class JwtUtil {

    private final Key key;

    private final long EXPIRATION_MS;

    public JwtUtil(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") long expiration) {
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.EXPIRATION_MS = expiration;
    }

    public String generateToken(UUID userId, UUID organizationId, Set<String> roles) {
        return Jwts.builder()
                .setSubject(userId.toString())
                .claim("organizationId", organizationId.toString())
                .claim("role", roles)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_MS))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public UUID extractUserId(String token) { return UUID.fromString(claims(token).getSubject()); }
    public UUID extractOrganizationId(String token) {
        String organizationId = claims(token).get("organizationId", String.class);
        if (organizationId == null || organizationId.isBlank()) {
            throw new MalformedJwtException("organizationId claim is missing");
        }
        return UUID.fromString(organizationId);
    }

    private Claims claims(String token) {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
    }

    public String extractUsername(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public long getExpirationMs() {
        return EXPIRATION_MS;
    }
}
