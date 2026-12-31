package org.sopt.loop.global.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

/** 로그인용과 가입용 JWT를 만들고 읽는다. 용도(aud)가 다르면 읽지 않아 가입용으로 로그인할 수 없다. */
@Component
public class LoginTokens {
    private static final String ROLE = "role";

    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final Clock clock;

    LoginTokens(LoginProperties properties, Clock clock) {
        SecretKey key = new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.decoder = NimbusJwtDecoder.withSecretKey(key).build();
        this.clock = clock;
        var timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
        decoder.setJwtValidator(timestamps);
    }

    String issueLogin(Long memberId, LoginRole role) {
        return issue(Purpose.LOGIN, memberId.toString(), Map.of(ROLE, role.name()));
    }

    Optional<Authentication> readLogin(String token) {
        return read(Purpose.LOGIN, token)
                .map(jwt ->
                        UsernamePasswordAuthenticationToken.authenticated(
                                new LoginMember(Long.valueOf(jwt.getSubject())),
                                null,
                                AuthorityUtils.createAuthorityList("ROLE_" + jwt.getClaimAsString(ROLE))));
    }

    String issueSignup(Long kakaoId, Map<String, Object> profile) {
        return issue(Purpose.SIGNUP, kakaoId.toString(), profile);
    }

    public Optional<Jwt> readSignup(String token) {
        return read(Purpose.SIGNUP, token);
    }

    private String issue(Purpose purpose, String subject, Map<String, Object> claims) {
        Instant now = Instant.now(clock);
        JwtClaimsSet body =
                JwtClaimsSet.builder()
                        .audience(List.of(purpose.name()))
                        .subject(subject)
                        .issuedAt(now)
                        .expiresAt(now.plus(purpose.lifetime))
                        .claims(c -> c.putAll(claims))
                        .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), body))
                .getTokenValue();
    }

    private Optional<Jwt> read(Purpose purpose, String token) {
        try {
            return Optional.of(decoder.decode(token)).filter(jwt -> List.of(purpose.name()).equals(jwt.getAudience()));
        } catch (JwtException e) {
            return Optional.empty(); // 틀리거나 만료됐으면 로그인하지 않은 것과 같다
        }
    }

    @RequiredArgsConstructor
    enum Purpose {
        LOGIN(Duration.ofDays(30)),
        SIGNUP(Duration.ofMinutes(10));

        final Duration lifetime;
    }
}
