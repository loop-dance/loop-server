package org.sopt.loop.global;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.core.authority.AuthorityUtils.createAuthorityList;

import jakarta.servlet.http.Cookie;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.sopt.loop.support.IntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.web.access.WebInvocationPrivilegeEvaluator;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** 모든 API가 함께 지키는 동작. 기능 테스트에서 다시 확인하지 않는다. */
@ExtendWith(OutputCaptureExtension.class)
class CommonApiTest extends IntegrationTest {
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping mappings;

    @Autowired WebInvocationPrivilegeEvaluator privileges;

    @Test
    void 로그인하지_않고_공개하지_않은_주소를_부르면_401을_준다() {
        // when
        MvcTestResult known = mvc.get().uri("/sample/me").exchange();
        MvcTestResult unknown = mvc.get().uri("/nowhere").exchange();

        // then
        assertErrorWithoutFields(known, 401, "UNAUTHENTICATED");
        assertErrorWithoutFields(unknown, 401, "UNAUTHENTICATED");
    }

    @Test
    void 로그인하지_않아도_부를_수_있는_API는_여기_적은_것뿐이다() {
        // when
        List<String> openApis = findApis().keySet().stream().filter(this::isOpenToAnonymous).toList();

        // then
        assertThat(openApis)
                .containsExactlyInAnyOrder(
                        "GET /lessons",
                        "GET /lessons/{lessonId}",
                        "GET /lessons/checked-at",
                        "GET /genres",
                        "GET /banners",
                        "POST /auth/kakao",
                        "POST /auth/signup",
                        "POST /auth/logout");
    }

    @Test
    void 운영자용_Controller의_주소는_모두_admin으로_시작한다() {
        // when
        List<String> adminApis =
                findApis().entrySet().stream()
                        .filter(api -> api.getValue().getBeanType().getSimpleName().startsWith("Admin"))
                        .map(Map.Entry::getKey)
                        .toList();

        // then
        assertThat(adminApis).isNotEmpty().allMatch(api -> api.matches("\\w+ /admin/.*"));
    }

    @Test
    void 위조한_토큰으로_부르면_401을_준다() {
        // given
        Cookie forged = login(1L);
        forged.setValue(forged.getValue().replaceAll("[^.]+$", "forged"));

        // when
        MvcTestResult response = mvc.get().uri("/sample/me").cookie(forged).exchange();

        // then
        assertErrorWithoutFields(response, 401, "UNAUTHENTICATED");
    }

    @Test
    void 운영자_주소는_운영자만_부를_수_있다() {
        // when
        MvcTestResult anonymous = mvc.get().uri("/admin/sample").exchange();
        MvcTestResult member = get("/admin/sample");
        MvcTestResult admin = mvc.get().uri("/admin/sample").cookie(loginAdmin()).exchange();

        // then
        assertErrorWithoutFields(anonymous, 401, "UNAUTHENTICATED");
        assertErrorWithoutFields(member, 403, "FORBIDDEN");
        assertThat(admin).hasStatusOk();
    }

    @Test
    void 운영자에서_빠지면_전에_받은_쿠키로도_바로_403이다() {
        // given
        Cookie admin = loginAdmin();
        jdbc.update("update members set role = 'MEMBER'");

        // when
        MvcTestResult response = mvc.get().uri("/admin/sample").cookie(admin).exchange();

        // then
        assertErrorWithoutFields(response, 403, "FORBIDDEN");
    }

    @Test
    void 없는_주소를_부르면_JSON을_받지_않겠다고_해도_JSON으로_404를_준다() {
        // when
        MvcTestResult response = mvc.get().uri("/nowhere").cookie(login(1L)).accept(MediaType.TEXT_HTML).exchange();

        // then
        assertErrorWithoutFields(response, 404, "NOT_FOUND");
    }

    @Test
    void 허용하지_않은_메서드로_부르면_405를_준다() {
        // when
        MvcTestResult response = mvc.delete().uri("/sample/times").cookie(login(1L)).exchange();

        // then
        assertErrorWithoutFields(response, 405, "INVALID_REQUEST");
        assertThat(response).bodyJson().extractingPath("$.status").isEqualTo(405);
    }

    @Test
    void 본문의_값이_틀리면_필드마다_한국어_이유를_준다() {
        // when
        MvcTestResult response = post("/sample/times", "{\"title\":\" \",\"startsAt\":\"2027-01-16T19:30:00\"}");

        // then
        assertThat(response)
                .hasStatus(400)
                .bodyJson()
                .isEqualTo(
                        """
                        {"status":400,"code":"INVALID_REQUEST","message":"요청 값이 올바르지 않아요.",
                         "errors":[{"field":"title","message":"공백일 수 없습니다"}]}\
                        """);
    }

    @Test
    void 본문의_형식이_틀리면_필드를_알려준다() {
        // when
        MvcTestResult response = post("/sample/times", "{\"title\":\"수업\",\"startsAt\":\"내일\"}");

        // then
        assertFieldError(response, "startsAt");
    }

    @Test
    void 주소에_붙은_값이_틀리거나_빠지면_필드를_알려준다() {
        // when
        MvcTestResult outOfRange = get("/sample/params?date=2027-01-16&size=101");
        MvcTestResult wrongFormat = get("/sample/params?date=16일");
        MvcTestResult missing = get("/sample/params");

        // then
        assertFieldError(outOfRange, "size");
        assertFieldError(wrongFormat, "date");
        assertFieldError(missing, "date");
    }

    @Test
    void 깨진_JSON을_보내면_400을_준다() {
        // when
        MvcTestResult response = post("/sample/times", "{bad");

        // then
        assertErrorWithoutFields(response, 400, "INVALID_REQUEST");
    }

    @Test
    void Security가_거절한_주소를_부르면_같은_모양으로_400을_준다() {
        // when
        MvcTestResult response = mvc.get().uri("/sample/me;a=1").exchange();

        // then
        assertErrorWithoutFields(response, 400, "INVALID_REQUEST");
    }

    @Test
    void 주소에_PostgreSQL이_받지_못하는_글자가_있으면_400을_준다() {
        // when
        MvcTestResult response =
                mvc.post().uri("/sample/items?quantity=1").param("name", "하입\0보이").cookie(login(1L)).exchange();

        // then
        assertErrorWithoutFields(response, 400, "INVALID_REQUEST");
    }

    @Test
    void 예상하지_못한_오류가_나면_이유를_숨기고_500을_준다() {
        // when
        MvcTestResult response = get("/sample/boom");

        // then
        assertErrorWithoutFields(response, 500, "INTERNAL_ERROR");
        assertThat(response).bodyText().doesNotContain("secret", "Exception");
    }

    @Test
    void 저장하다_유니크나_외래_키_제약을_어기면_409를_주고_다른_제약을_어기면_500을_준다() {
        // given
        post("/sample/items?name=곡&quantity=1", "");

        // when
        MvcTestResult duplicated = post("/sample/items?name=곡&quantity=1", "");
        MvcTestResult orphan = post("/sample/items?name=딸린 곡&quantity=1&parentId=999999", "");
        MvcTestResult negative = post("/sample/items?name=다른 곡&quantity=-1", "");

        // then
        assertErrorWithoutFields(duplicated, 409, "CONFLICT");
        assertErrorWithoutFields(orphan, 409, "CONFLICT");
        assertErrorWithoutFields(negative, 500, "INTERNAL_ERROR");
    }

    @Test
    void 지우다_외래_키_제약을_어기면_딸린_데이터를_빠뜨린_버그라_500을_준다() {
        // given
        post("/sample/items?name=곡&quantity=1", "");
        Long id = jdbc.queryForObject("select max(id) from sample_items", Long.class);
        post("/sample/items?name=딸린 곡&quantity=1&parentId=" + id, "");

        // when
        MvcTestResult response = mvc.delete().uri("/sample/items/" + id).cookie(login(1L)).exchange();

        // then
        assertErrorWithoutFields(response, 500, "INTERNAL_ERROR");
    }

    @Test
    void 시각은_한국_시각과_시간대로_보낸다() {
        // when
        MvcTestResult response = get("/sample/times");

        // then
        assertThat(response)
                .hasStatusOk()
                .bodyJson()
                .isEqualTo("{\"status\":200,\"data\":{\"startsAt\":\"2027-01-16T19:30:00+09:00\",\"songTitle\":null}}");
    }

    @Test
    void 글자의_앞뒤_공백은_지우고_풀어_쓴_한글은_모으고_빈칸은_null로_읽는다() {
        // given
        String decomposed = Normalizer.normalize("하입 보이", Normalizer.Form.NFD);

        // when
        MvcTestResult spaced =
                post(
                        "/sample/times",
                        "{\"title\":\"수업\",\"startsAt\":\"2027-01-16T19:30:00\",\"songTitle\":\" \u00a0"
                                + decomposed
                                + "\\u0000 \"}");
        MvcTestResult blank =
                post("/sample/times", "{\"title\":\"수업\",\"startsAt\":\"2027-01-16T19:30:00\",\"songTitle\":\"  \"}");

        // then
        assertThat(spaced).hasStatusOk().bodyJson().extractingPath("$.data.songTitle").isEqualTo("하입 보이");
        assertThat(blank).hasStatusOk().bodyJson().extractingPath("$.data.songTitle").isNull();
    }

    @Test
    void 다른_시간대로_보낸_시각은_한국_시각으로_바꿔_읽는다() {
        // when
        MvcTestResult response = post("/sample/times", "{\"title\":\"수업\",\"startsAt\":\"2027-01-16T10:30:00Z\"}");

        // then
        assertThat(response).bodyJson().extractingPath("$.data.startsAt").isEqualTo("2027-01-16T19:30:00+09:00");
    }

    @Test
    void 요청_번호는_서버가_새로_만들고_브라우저의_웹_코드가_읽을_수_있다() {
        // when
        MvcTestResult response =
                mvc.get()
                        .uri("/nowhere")
                        .header("Origin", "https://web.test")
                        .header("X-Request-Id", "from-client")
                        .exchange();

        // then
        assertThat(response.getResponse().getHeader("X-Request-Id")).hasSize(36);
        assertThat(response).headers().hasValue("Access-Control-Expose-Headers", "X-Request-Id");
    }

    @Test
    void 요청_로그는_한_줄이고_물음표_뒤를_남기지_않는다(CapturedOutput output) {
        // when
        get("/sample/params?date=2027-01-16&keyword=SECRET-KEYWORD");

        // then
        assertThat(output.toString().lines().filter(line -> line.contains("요청 끝")))
                .singleElement()
                .asString()
                .contains("path=/sample/params", "status=200", "queries=0", "memberId=1");
        assertThat(output).doesNotContain("SECRET-KEYWORD");
    }

    @Test
    void 거절하거나_오류가_난_요청의_로그에는_우리_코드의_위치가_있다(CapturedOutput output) {
        // when
        get("/sample/rejected");
        get("/sample/boom");

        // then
        assertThat(output)
                .contains(
                        "code=CONFLICT thrownAt=SampleController.java:",
                        "code=INTERNAL_ERROR thrownAt=SampleController.java:");
    }

    @Test
    void 만료된_로그인으로_거절된_요청의_로그에는_쿠키를_못_썼다는_표시가_있다(CapturedOutput output) {
        // given
        Cookie expired = login(1L);
        moveTo(NOW.plusDays(31));

        // when
        mvc.get().uri("/sample/me").cookie(expired).exchange();

        // then
        assertThat(output).contains("code=UNAUTHENTICATED loginCookie=rejected");
    }

    @Test
    void 제약에_걸린_요청의_로그에는_제약의_이름이_있다(CapturedOutput output) {
        // given
        post("/sample/items?name=곡&quantity=1", "");

        // when
        post("/sample/items?name=곡&quantity=1", "");
        post("/sample/items?name=다른 곡&quantity=-1", "");

        // then
        assertThat(output).contains("constraint=uk_sample_items_name", "constraint=ck_sample_items_quantity");
    }

    @Test
    void 상태_확인_주소만_로그인_없이_연다() {
        // when
        MvcTestResult health = mvc.get().uri("/actuator/health").exchange();
        MvcTestResult env = mvc.get().uri("/actuator/env").exchange();

        // then
        assertThat(health).hasStatusOk().bodyJson().doesNotHavePath("$.components");
        assertThat(env).hasStatus(401);
    }

    /** 기능이 만든 모든 API. "GET /lessons/{lessonId}"처럼 메서드와 주소를 이은 것이 열쇠다. */
    private Map<String, HandlerMethod> findApis() {
        var handlerByApi = new HashMap<String, HandlerMethod>();
        mappings.getHandlerMethods()
                .forEach((mapping, handler) -> {
                    if (handler.getBeanType().getPackageName().startsWith("org.sopt.loop.domain")) {
                        String method = mapping.getMethodsCondition().getMethods().iterator().next().name();
                        handlerByApi.put(method + " " + mapping.getPatternValues().iterator().next(), handler);
                    }
                });
        return handlerByApi;
    }

    /** SecurityConfig의 규칙만 묻는다. API를 모두 부르면 실패했을 때 로그가 천 줄 가까이 나온다. */
    private boolean isOpenToAnonymous(String api) {
        String[] parts = api.split(" ");
        String uri = parts[1].replaceAll("\\{\\w+}", "1");
        var anonymous = new AnonymousAuthenticationToken("test", "anonymous", createAuthorityList("ROLE_ANONYMOUS"));
        return privileges.isAllowed("", uri, parts[0], anonymous);
    }

    private MvcTestResult get(String uri) {
        return mvc.get().uri(uri).cookie(login(1L)).exchange();
    }

    private MvcTestResult post(String uri, String json) {
        return mvc.post().uri(uri).cookie(login(1L)).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private static void assertErrorWithoutFields(MvcTestResult response, int status, String code) {
        assertError(response, status, code);
        assertThat(response).bodyJson().extractingPath("$.errors").isEqualTo(List.of());
    }

    private static void assertFieldError(MvcTestResult response, String field) {
        assertError(response, 400, "INVALID_REQUEST");
        assertThat(response).bodyJson().extractingPath("$.errors[*].field").isEqualTo(List.of(field));
    }
}
