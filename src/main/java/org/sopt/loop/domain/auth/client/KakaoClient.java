package org.sopt.loop.domain.auth.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.auth.dto.KakaoProfile;
import org.sopt.loop.domain.auth.error.AuthErrorCode;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** 카카오 토큰은 프로필을 읽을 때만 쓰고 저장하지 않는다. */
@Component
public class KakaoClient {
    /** 이미 쓴 인가 코드이거나 만료된 인가 코드. */
    private static final String CODE_EXPIRED = "KOE320";

    /** 카카오에서 이미 연결을 끊은 회원. */
    private static final String NOT_CONNECTED = "-101";

    private final KakaoProperties properties;
    private final RestClient client;

    KakaoClient(KakaoProperties properties, RestClient.Builder builder) {
        this.properties = properties;
        this.client = builder.build();
    }

    public KakaoProfile getProfile(String code, String redirectUri) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        form.add("redirect_uri", redirectUri);
        form.add("code", code);
        try {
            Token token =
                    client.post()
                            .uri("https://kauth.kakao.com/oauth/token")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED) // 없으면 multipart로 나간다
                            .body(form)
                            .retrieve()
                            .requiredBody(Token.class);
            User user =
                    client.get()
                            .uri("https://kapi.kakao.com/v2/user/me?secure_resource=true")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token.accessToken())
                            .retrieve()
                            .requiredBody(User.class);
            Profile profile = user.account() == null ? null : user.account().profile();
            if (profile == null || profile.nickname() == null) {
                throw new BusinessException(
                        CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE, "kakao 닉네임 없음. 동의항목 설정을 본다", null);
            }
            return new KakaoProfile(user.id(), profile.nickname(), profile.imageUrl());
        } catch (RestClientException e) {
            throw toBusinessException(
                    e,
                    CODE_EXPIRED.equals(toKakaoCode(e))
                            ? AuthErrorCode.AUTH_CODE_EXPIRED
                            : CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE);
        }
    }

    public void unlink(Long kakaoId) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("target_id_type", "user_id");
        form.add("target_id", kakaoId.toString());
        try {
            client.post()
                    .uri("https://kapi.kakao.com/v1/user/unlink")
                    .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + properties.adminKey())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            if (!NOT_CONNECTED.equals(toKakaoCode(e))) {
                throw toBusinessException(e, CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE);
            }
        }
    }

    private static BusinessException toBusinessException(RestClientException e, ErrorCode errorCode) {
        String status = e instanceof RestClientResponseException r ? r.getStatusCode().value() + " " : "";
        return new BusinessException(errorCode, "kakao " + status + toKakaoCode(e), e);
    }

    /** 로그인 API는 error_code(KOE320), 나머지 API는 code(-101)로 준다. */
    private static String toKakaoCode(RestClientException e) {
        if (!(e instanceof RestClientResponseException response)) {
            return "응답 없음";
        }
        try {
            Error error = response.getResponseBodyAs(Error.class);
            if (error == null) {
                return "본문 없음";
            }
            return error.loginCode() != null ? error.loginCode() : String.valueOf(error.code());
        } catch (RuntimeException notJson) {
            return "본문을 읽지 못함";
        }
    }

    private record Token(@JsonProperty("access_token") String accessToken) {}

    private record User(Long id, @JsonProperty("kakao_account") @Nullable Account account) {}

    private record Account(@Nullable Profile profile) {}

    private record Profile(@Nullable String nickname, @JsonProperty("profile_image_url") @Nullable String imageUrl) {}

    private record Error(@JsonProperty("error_code") @Nullable String loginCode, @Nullable Integer code) {}
}
