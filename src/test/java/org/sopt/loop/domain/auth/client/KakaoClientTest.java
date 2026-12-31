package org.sopt.loop.domain.auth.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.auth.dto.KakaoProfile;
import org.sopt.loop.domain.auth.error.AuthErrorCode;
import org.sopt.loop.global.error.CommonErrorCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.DefaultResponseCreator;
import org.springframework.web.client.RestClient;

class KakaoClientTest {
    private static final String TOKEN = "https://kauth.kakao.com/oauth/token";
    private static final String UNLINK = "https://kapi.kakao.com/v1/user/unlink";

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final KakaoClient client = new KakaoClient(new KakaoProperties("id", "secret", "admin"), builder);

    @Test
    void 인가_코드로_회원번호와_프로필을_받는다() {
        // given
        server.expect(requestTo(TOKEN))
                .andExpect(content().formDataContains(Map.of("code", "abc", "client_secret", "secret")))
                .andRespond(
                        withSuccess("{\"token_type\":\"bearer\",\"access_token\":\"T\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://kapi.kakao.com/v2/user/me?secure_resource=true"))
                .andExpect(header("Authorization", "Bearer T"))
                .andRespond(
                        withSuccess(
                                """
                                {"id":123456789,"kakao_account":{"profile_nickname_needs_agreement":false,
                                 "profile":{"nickname":"홍길동","profile_image_url":"https://k.kakaocdn.net/a.jpg"}}}
                                """,
                                MediaType.APPLICATION_JSON));

        // when
        KakaoProfile profile = client.getProfile("abc", "https://web.test/login/kakao");

        // then
        assertThat(profile).isEqualTo(new KakaoProfile(123456789L, "홍길동", "https://k.kakaocdn.net/a.jpg"));
    }

    @Test
    void 이미_쓴_인가_코드면_다시_로그인하게_한다() {
        // given
        server.expect(requestTo(TOKEN))
                .andRespond(kakaoError("{\"error\":\"invalid_grant\",\"error_code\":\"KOE320\"}"));

        // when & then
        assertThatThrownBy(() -> client.getProfile("abc", "x"))
                .hasFieldOrPropertyWithValue("errorCode", AuthErrorCode.AUTH_CODE_EXPIRED);
    }

    @Test
    void 우리_설정이_틀리면_503이고_상태와_카카오_오류_코드를_담는다() {
        // given
        server.expect(requestTo(TOKEN))
                .andRespond(kakaoError("{\"error\":\"invalid_grant\",\"error_code\":\"KOE303\"}"));

        // when & then
        assertThatThrownBy(() -> client.getProfile("abc", "x"))
                .hasFieldOrPropertyWithValue("errorCode", CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE)
                .hasMessageEndingWith("kakao 400 KOE303");
    }

    @Test
    void 닉네임을_주지_않으면_가입_전에_503으로_멈춘다() {
        // given
        server.expect(requestTo(TOKEN)).andRespond(withSuccess("{\"access_token\":\"T\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://kapi.kakao.com/v2/user/me?secure_resource=true"))
                .andRespond(withSuccess("{\"id\":1}", MediaType.APPLICATION_JSON));

        // when & then
        assertThatThrownBy(() -> client.getProfile("abc", "x"))
                .hasFieldOrPropertyWithValue("errorCode", CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE);
    }

    @Test
    void 이미_끊긴_연결은_끊은_것으로_본다() {
        // given
        server.expect(requestTo(UNLINK))
                .andExpect(header("Authorization", "KakaoAK admin"))
                .andRespond(kakaoError("{\"msg\":\"NotRegisteredUserException\",\"code\":-101}"));

        // when
        client.unlink(1L);

        // then
        server.verify();
    }

    @Test
    void 연결을_끊지_못하면_503이다() {
        // given
        server.expect(requestTo(UNLINK)).andRespond(withServerError());

        // when & then
        assertThatThrownBy(() -> client.unlink(1L))
                .hasFieldOrPropertyWithValue("errorCode", CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE);
    }

    private static DefaultResponseCreator kakaoError(String json) {
        return withBadRequest().body(json).contentType(MediaType.APPLICATION_JSON);
    }
}
