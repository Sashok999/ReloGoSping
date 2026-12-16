package ru.mirea.relogo.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
  private final SecretKey key;
  private final JwtParser parser;

  public JwtService(@Value("${JWT_SECRET}") String secret) {
    byte[] bytes = HexFormat.of().parseHex(secret);
    if (bytes.length != 32) throw new IllegalArgumentException("JWT_SECRET must be 64 hex digits");
    key = Keys.hmacShaKeyFor(bytes);
    parser = Jwts.parser().verifyWith(key).requireIssuer("relogo").build();
  }

  public String issue(UUID userId, UUID sessionId, Instant expires) {
    return Jwts.builder().issuer("relogo").subject(userId.toString())
        .claim("sid", sessionId.toString()).id(UUID.randomUUID().toString())
        .issuedAt(new Date()).expiration(Date.from(expires))
        .signWith(key, Jwts.SIG.HS256).compact();
  }

  public Claims verify(String token) {
    var signed = parser.parseSignedClaims(token);
    Claims claims = signed.getPayload();
    if (!"HS256".equals(signed.getHeader().getAlgorithm()) || claims.getExpiration() == null
        || claims.getSubject() == null || claims.get("sid") == null)
      throw new JwtException("Invalid access token");
    return claims;
  }
}
