package com.dtf.bot.printerra.orders.security;
import com.dtf.bot.printerra.orders.enums.UserRole;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.exception.InvalidTokenException;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import java.security.KeyPairGenerator;
import java.security.interfaces.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class JwtVerifierAdapterTest {
    @Test void verifiesAuthorizationCompatibleToken()throws Exception{
        var generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);var pair=generator.generateKeyPair();
        var pub=(RSAPublicKey)pair.getPublic();var prv=(RSAPrivateKey)pair.getPrivate();
        var encoder=NimbusJwtEncoder.withKeyPair(pub,prv).build();
        Instant now=Instant.parse("2026-12-28T10:00:00Z");String issuer="https://printerra.internal/authorization";
        UUID id=UUID.randomUUID();
        var claims=JwtClaimsSet.builder().issuer(issuer).subject(id.toString()).audience(List.of("printerra-api"))
                .issuedAt(now).notBefore(now).expiresAt(now.plusSeconds(900)).claim("telegram_id","101").claim("role","USER").build();
        var token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).type("JWT").build(),claims)).getTokenValue();
        var verifier=new JwtVerifierAdapter(pub,issuer,"printerra-api",Clock.fixed(now,ZoneOffset.UTC));
        assertEquals(new Actor(id,101L,UserRole.USER),verifier.verify(token));
        assertThrows(InvalidTokenException.class,()->new JwtVerifierAdapter(pub,issuer,"wrong",Clock.fixed(now,ZoneOffset.UTC)).verify(token));
        assertThrows(InvalidTokenException.class,()->new JwtVerifierAdapter(pub,issuer,"printerra-api",Clock.fixed(now.plusSeconds(901),ZoneOffset.UTC)).verify(token));
        String[] parts=token.split("[.]");parts[2]=(parts[2].startsWith("A")?"B":"A")+parts[2].substring(1);
        assertThrows(InvalidTokenException.class,()->verifier.verify(String.join(".",parts)));
    }
}
