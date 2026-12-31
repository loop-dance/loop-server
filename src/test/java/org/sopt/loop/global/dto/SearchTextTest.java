package org.sopt.loop.global.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.text.Normalizer;
import org.junit.jupiter.api.Test;

class SearchTextTest {
    @Test
    void 검색어의_띄어쓰기를_지우고_소문자로_바꾼다() {
        // when
        String keyword = SearchText.normalize(" New\u00a0Jeans\u3000하입 보이\t");

        // then
        assertThat(keyword).isEqualTo("newjeans하입보이");
    }

    @Test
    void 풀어_쓴_한글_검색어를_모아_쓴다() {
        // when
        String keyword = SearchText.normalize(Normalizer.normalize("하입보이", Normalizer.Form.NFD));

        // then
        assertThat(keyword).isEqualTo("하입보이");
    }
}
