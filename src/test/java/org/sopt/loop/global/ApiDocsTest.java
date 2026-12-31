package org.sopt.loop.global;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Modifier;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sopt.loop.support.IntegrationTest;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.util.ClassUtils;
import tools.jackson.databind.JsonNode;

/** 웹은 Swagger에서 타입과 함수를 만든다. 이름이 겹치면 타입이 조용히 합쳐지거나 함수 이름에 번호가 붙는다. */
class ApiDocsTest extends IntegrationTest {

    @Test
    void record와_enum의_이름은_서버_전체에서_겹치지_않는다() {
        // given
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(Record.class));
        scanner.addIncludeFilter(new AssignableTypeFilter(Enum.class));

        // when
        List<Class<?>> types =
                scanner.findCandidateComponents("org.sopt.loop").stream()
                        .<Class<?>>map(bean -> ClassUtils.resolveClassName(bean.getBeanClassName(), null))
                        .filter(type -> !Modifier.isPrivate(type.getModifiers())) // Client 안의 응답처럼 Swagger에 나오지 않는다
                        .toList();

        // then
        assertThat(types).extracting(Class::getSimpleName).isNotEmpty().doesNotHaveDuplicates();
    }

    @Test
    void Swagger_화면은_로그인_없이_열린다() {
        // when
        MvcTestResult response = mvc.get().uri("/swagger-ui/index.html").exchange();

        // then
        assertThat(response).hasStatusOk();
    }

    @Test
    void Controller_메서드_이름은_서버_전체에서_겹치지_않는다() throws Exception {
        // when
        List<String> names = readDocs().findValuesAsString("operationId");

        // then
        assertThat(names).isNotEmpty().noneMatch(name -> name.matches(".*_\\d+"));
    }

    @Test
    void 요청은_막아_둔_값만_필수고_응답은_모두_필수다() throws Exception {
        // when
        JsonNode schemas = readDocs().at("/components/schemas");

        // then
        assertThat(requiredFieldsOf(schemas.path("CreateStudioRequest"))).containsExactlyInAnyOrder("regionId", "name");
        assertThat(requiredFieldsOf(schemas.path("UpdateLessonRequest")))
                .containsExactlyInAnyOrder(
                        "genreIds", "dancerIds", "startsAt", "endsAt", "closed", "canceled", "version");
        assertThat(requiredFieldsOf(schemas.path("LessonSummaryResponse")))
                .containsExactlyInAnyOrderElementsOf(schemas.at("/LessonSummaryResponse/properties").propertyNames());
    }

    @Test
    void 응답_타입도_status와_data로_감싼다() throws Exception {
        // when
        JsonNode responses = readDocs().at("/paths/~1admin~1lessons/post/responses");

        // then
        JsonNode created = responses.at("/201/content/application~1json/schema");
        assertThat(requiredFieldsOf(created)).containsExactlyInAnyOrder("status", "data");
        assertThat(created.at("/properties/data/$ref").asString()).endsWith("/CreateLessonResponse");
        assertThat(responses.at("/default/content/application~1json/schema/$ref").asString())
                .endsWith("/ErrorResponse");
    }

    @Test
    void Nullable이_붙은_값만_타입에_null이_있다() throws Exception {
        // when
        JsonNode lesson = readDocs().at("/components/schemas/LessonSummaryResponse/properties");

        // then
        assertThat(lesson.at("/price/type").toString()).isEqualTo("[\"integer\",\"null\"]");
        assertThat(lesson.at("/id/type").toString()).isEqualTo("\"integer\"");
    }

    @Test
    void 쓰지_않는_타입이_없고_enum_타입에_null이_없다() throws Exception {
        // when
        JsonNode schemas = readDocs().at("/components/schemas");

        // then
        assertThat(schemas.has("HttpStatus")).isFalse();
        assertThat(schemas.at("/LessonTimeSlot/type").toString()).isEqualTo("\"string\"");
    }

    private static List<String> requiredFieldsOf(JsonNode schema) {
        return schema.path("required").valueStream().map(JsonNode::asString).toList();
    }

    private JsonNode readDocs() throws Exception {
        return json.readTree(mvc.get().uri("/v3/api-docs").exchange().getResponse().getContentAsString());
    }
}
