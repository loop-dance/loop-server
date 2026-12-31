package org.sopt.loop.domain.auth.dto;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.security.oauth2.jwt.Jwt;

public record KakaoProfile(Long kakaoId, String nickname, @Nullable String profileImageUrl) {
    private static final String NICKNAME = "nickname";
    private static final String IMAGE = "image";

    public static KakaoProfile from(Jwt signupToken) {
        return new KakaoProfile(
                Long.valueOf(signupToken.getSubject()),
                Objects.requireNonNull(signupToken.getClaimAsString(NICKNAME)), // toClaims가 항상 담는다
                signupToken.getClaimAsString(IMAGE));
    }

    /** 가입용 토큰에 담을 값. from이 다시 읽는다. */
    public Map<String, Object> toClaims() {
        var claims = new HashMap<String, Object>();
        claims.put(NICKNAME, nickname);
        if (profileImageUrl != null) {
            claims.put(IMAGE, profileImageUrl);
        }
        return claims;
    }
}
