package org.sopt.loop.domain.genre.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.sopt.loop.support.GenreFixture.genre;
import static org.sopt.loop.support.LessonFixture.lesson;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.LessonFixture;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class GenreApiTest extends IntegrationTest {
    private Studio studio;

    @BeforeEach
    void saveStudio() {
        studio = save(StudioFixture.studio(save(RegionFixture.region("마포구"))));
    }

    @Test
    void 비회원이_장르_목록을_부르면_세부_장르까지_정한_순서로_준다() {
        // given
        Genre street = save(genre("스트릿", null, 2));
        Genre kpop = save(genre("K-POP", null, 1));
        Genre popping = save(genre("팝핑", street, 2));
        Genre waacking = save(genre("왁킹", street, 1));
        for (Genre genre : List.of(kpop, popping, waacking)) {
            saveLesson(lesson(studio), genre);
        }

        // when
        MvcTestResult response = mvc.get().uri("/genres").exchange();

        // then
        assertData(
                response,
                200,
                """
                {"genres":[
                  {"id":%d,"name":"K-POP","children":[]},
                  {"id":%d,"name":"스트릿","children":[{"id":%d,"name":"왁킹"},{"id":%d,"name":"팝핑"}]}]}
                """
                        .formatted(kpop.getId(), street.getId(), waacking.getId(), popping.getId()));
    }

    @Test
    void 끝난_수업만_있는_장르는_빼고_휴강과_마감은_있는_것으로_본다() {
        // given
        saveLesson(lesson(studio).canceled(), save(genre("왁킹")));
        saveLesson(lesson(studio).closed(), save(genre("팝핑")));
        saveLesson(lesson(studio).startsAt(NOW), save(genre("락킹")));
        save(genre("수업 없는 장르"));

        // when
        MvcTestResult response = mvc.get().uri("/genres").exchange();

        // then
        assertThat(response).bodyJson().extractingPath("$.data.genres[*].name").isEqualTo(List.of("왁킹", "팝핑"));
    }

    private void saveLesson(LessonFixture lesson, Genre genre) {
        save(LessonGenre.create(save(lesson.create()), genre));
    }
}
