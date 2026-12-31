package org.sopt.loop.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.net.HttpCookie;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.MDC;
import org.sopt.loop.domain.auth.client.KakaoClient;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonDancer;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.global.logging.RequestLogFilter;
import org.sopt.loop.global.security.LoginCookies;
import org.sopt.loop.global.security.LoginRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Spring과 PostgreSQL을 띄우는 테스트의 부모. API 테스트와 Job 테스트가 상속한다. @Transactional과 @MockitoBean은 자식에 붙이지 않는다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestConfig.class)
public abstract class IntegrationTest {
    /** 테스트를 시작할 때 서버의 현재 시각. moveTo로 바꾼다. */
    protected static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 20, 12, 0);

    static LocalDateTime now;

    @Autowired protected MockMvcTester mvc;
    @Autowired protected EntityManager em;
    @Autowired protected TransactionTemplate tx;
    @Autowired protected LoginCookies loginCookies;
    @Autowired protected JsonMapper json;
    @MockitoBean protected KakaoClient kakao;
    @Autowired protected JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        moveTo(NOW);
        String tables =
                jdbc.queryForObject(
                        """
                        select string_agg(tablename, ', ') from pg_tables
                        where schemaname = current_schema() and tablename <> 'flyway_schema_history'
                        """,
                        String.class);
        jdbc.execute("truncate table " + tables);
    }

    /** 서버의 현재 시각을 바꾼다. */
    protected void moveTo(LocalDateTime time) {
        now = time;
    }

    /** 예제 데이터를 저장한다. 이때 실행한 SQL은 요청 번호 자리에 given이 찍히고, 실패한 테스트의 화면에서 빠진다 (build.gradle). */
    protected <T> T save(T entity) {
        try (MDC.MDCCloseable _ = MDC.putCloseable("requestId", "given")) {
            tx.executeWithoutResult(s -> em.persist(entity));
        }
        return entity;
    }

    /** 요청에 넣을 로그인 쿠키. */
    protected Cookie login(Long memberId) {
        return cookieOf(loginCookies.login(memberId, LoginRole.MEMBER));
    }

    protected Cookie loginAdmin() {
        return loginAdmin(999L);
    }

    protected Cookie loginAdmin(Long memberId) {
        jdbc.update(
                "insert into members (id, kakao_id, nickname, role, terms_agreed_at) values (?, -?, '운영자', 'ADMIN',"
                        + " now() at time zone 'Asia/Seoul') on conflict do nothing",
                memberId,
                memberId);
        return cookieOf(loginCookies.login(memberId, LoginRole.ADMIN));
    }

    /** 본문이 있는 요청. */
    protected MvcTestResult sendJson(HttpMethod method, String uri, Object body, Cookie cookie) {
        return mvc.method(method)
                .uri(uri)
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body))
                .exchange();
    }

    /** 웹이 열릴 때 부르는 요청. */
    protected MvcTestResult getMe(Cookie cookie) {
        return mvc.get().uri("/members/me").cookie(cookie).exchange();
    }

    /** 곡, 쿠폰, 댄서, 장르가 모두 있는 수업. 학원도 새로 만든다. */
    protected Lesson saveLessonWithEverything(String name) {
        Studio studio = save(StudioFixture.studio(save(RegionFixture.region(name + "구"))));
        Lesson lesson =
                save(
                        LessonFixture.lesson(studio)
                                .song(save(SongFixture.song(name)))
                                .coupon(save(CouponFixture.coupon(studio)))
                                .create());
        save(LessonDancer.create(lesson, save(DancerFixture.dancer(name))));
        save(LessonGenre.create(lesson, save(GenreFixture.genre(name))));
        return lesson;
    }

    /** 요청을 한꺼번에 보내고 상태 코드를 모은다. 한 번만 되어야 하는 일에 쓴다. */
    protected static List<Integer> sendTogether(int count, IntFunction<MvcTestResult> request) {
        return IntStream.range(0, count).parallel().mapToObj(request).map(r -> r.getResponse().getStatus()).toList();
    }

    /** 이 요청이 실행한 SQL의 수. 요청 로그의 queries와 같다. */
    protected static int queriesOf(MvcTestResult response) {
        return (int) response.getRequest().getAttribute(RequestLogFilter.QUERIES);
    }

    /** 목록에 든 번호를 순서대로 읽는다. 응답의 이름을 글자로 받아야 이름이 바뀐 것을 안다. */
    protected static List<Long> idsOf(MvcTestResult response, String listName) {
        assertThat(response).hasStatusOk();
        String body = new String(response.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        List<Number> ids = JsonPath.read(body, "$.data." + listName + "[*].id");
        return ids.stream().map(Number::longValue).toList();
    }

    /** 수정 화면이 받는 값. 웹처럼 고칠 것만 바꿔 PUT으로 다시 보낼 때 쓴다. */
    protected Map<String, Object> readData(MvcTestResult response) {
        byte[] body = response.getResponse().getContentAsByteArray();
        return json.convertValue(json.readTree(body).path("data"), new TypeReference<>() {});
    }

    /** 성공한 응답 전체를 비교한다. 기대값에는 data 안쪽만 적는다. */
    protected static void assertData(MvcTestResult response, int status, String data) {
        assertThat(response)
                .hasStatus(status)
                .bodyJson()
                .isStrictlyEqualTo("{\"status\":%d,\"data\":%s}".formatted(status, data));
    }

    protected static void assertError(MvcTestResult response, int status, String code) {
        assertThat(response).hasStatus(status).bodyJson().extractingPath("$.code").isEqualTo(code);
    }

    private static Cookie cookieOf(String setCookie) {
        HttpCookie cookie = HttpCookie.parse(setCookie).getFirst();
        return new Cookie(cookie.getName(), cookie.getValue());
    }
}
