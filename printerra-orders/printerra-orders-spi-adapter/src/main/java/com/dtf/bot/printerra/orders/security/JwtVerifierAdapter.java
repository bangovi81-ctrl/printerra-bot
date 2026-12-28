package com.dtf.bot.printerra.orders.security;
import com.dtf.bot.printerra.orders.enums.UserRole;
import com.dtf.bot.printerra.orders.exception.InvalidTokenException;
import com.dtf.bot.printerra.orders.model.Actor;
import com.dtf.bot.printerra.orders.spi.TokenVerifierPort;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import java.security.interfaces.RSAPublicKey;
import java.time.*;
import java.util.UUID;
public class JwtVerifierAdapter implements TokenVerifierPort {
    private final JwtDecoder decoder;
    private final String audience;
    private final Clock clock;
    public JwtVerifierAdapter(RSAPublicKey key,String issuer,String audience,Clock clock){
        if(issuer==null||issuer.isBlank()||audience==null||audience.isBlank())throw new IllegalArgumentException("JWT issuer and audience required");
        this.audience=audience;this.clock=clock;
        var nimbus=NimbusJwtDecoder.withPublicKey(key).signatureAlgorithm(SignatureAlgorithm.RS256).build();
        var time=new JwtTimestampValidator(Duration.ZERO);
        time.setClock(clock);
        nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(time,new JwtIssuerValidator(issuer)));
        decoder=nimbus;
    }
    @Override public Actor verify(String token){
        if(token==null||token.length()>4096||!token.matches("[A-Za-z0-9_-]+[.][A-Za-z0-9_-]+[.][A-Za-z0-9_-]+"))throw invalid();
        try{
            Jwt jwt=decoder.decode(token);
            Instant now=clock.instant();
            if(jwt.getAudience()==null||!jwt.getAudience().contains(audience)
                    ||!"JWT".equals(jwt.getHeaders().get("typ"))
                    ||jwt.getIssuedAt()==null||jwt.getExpiresAt()==null||jwt.getNotBefore()==null
                    ||!now.isBefore(jwt.getExpiresAt())||jwt.getIssuedAt().isAfter(now.plusSeconds(30))
                    ||!jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
                    ||jwt.getExpiresAt().isAfter(jwt.getIssuedAt().plus(Duration.ofHours(1))))throw invalid();
            String telegram=jwt.getClaimAsString("telegram_id"),role=jwt.getClaimAsString("role");
            if(telegram==null||role==null||jwt.getSubject()==null)throw invalid();
            long id=Long.parseLong(telegram);if(id<=0)throw invalid();
            return new Actor(UUID.fromString(jwt.getSubject()),id,UserRole.valueOf(role));
        }catch(JwtException|IllegalArgumentException|ClassCastException ex){throw invalid();}
    }
    private InvalidTokenException invalid(){return new InvalidTokenException("Недействительный или просроченный токен");}
}
