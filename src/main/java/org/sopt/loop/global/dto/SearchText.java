package org.sopt.loop.global.dto;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** 검색어를 테이블의 search_text와 같은 모양으로 바꾼다. */
public final class SearchText {
    // 웹에서 복사한 글자에는 스페이스바와 다른 띄어쓰기가 섞여 있어 유니코드 띄어쓰기까지 지운다
    private static final Pattern SPACES = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);

    private SearchText() {}

    /** 띄어쓰기를 지우고, 풀어 쓴 한글을 모아 쓰고, 소문자로 바꾼다. 남은 글자가 없으면 null이다. */
    public static @Nullable String normalize(@Nullable String keyword) {
        if (keyword == null) {
            return null;
        }
        String normalized =
                Normalizer.normalize(SPACES.matcher(keyword).replaceAll(""), Normalizer.Form.NFC)
                        .toLowerCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }
}
