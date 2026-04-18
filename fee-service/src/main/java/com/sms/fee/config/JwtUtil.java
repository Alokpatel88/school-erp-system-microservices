package com.sms.fee.config;
import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Component;
import javax.crypto.SecretKey; import java.nio.charset.StandardCharsets;
@Component
public class JwtUtil {
    @Value("${jwt.secret}") private String secret;
    private SecretKey key(){return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));}
    public Claims claims(String t){return Jwts.parser().verifyWith(key()).build().parseSignedClaims(t).getPayload();}
    public String username(String t){return claims(t).getSubject();}
    public String role(String t){return (String)claims(t).get("role");}
    public boolean valid(String t){try{claims(t);return true;}catch(Exception e){return false;}}
}
