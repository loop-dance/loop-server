package org.sopt.loop.global.config;

import java.text.Normalizer;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.StringDeserializer;
import tools.jackson.databind.deser.std.StdScalarDeserializer;

/**
 * JSON의 글자에서 앞뒤 공백과 PostgreSQL이 저장하지 못하는 \0을 지우고, 남은 것이 없으면 null로 읽는다. 화면에서 비운 칸이 어디서나 '값 없음'이 된다. 맥에서 복사한 풀어 쓴 한글은 모아
 * 쓴다. 그대로 두면 눈에는 같은 이름이 검색되지 않고 두 번 저장된다. 웹에서 복사한 글자에 섞이는 공백(U+00A0)은 strip이 지우지 않아 보통 공백으로 바꾼다.
 */
@JacksonComponent
class TrimmedTextJson {
    static class TextDeserializer extends StdScalarDeserializer<String> {
        TextDeserializer() {
            super(String.class);
        }

        @Override
        public @Nullable String deserialize(JsonParser json, DeserializationContext context) {
            String text = StringDeserializer.instance.deserialize(json, context);
            if (text == null) {
                return null;
            }
            String trimmed =
                    Normalizer.normalize(text.replace("\0", "").replace('\u00a0', ' '), Normalizer.Form.NFC).strip();
            return trimmed.isEmpty() ? null : trimmed;
        }
    }
}
