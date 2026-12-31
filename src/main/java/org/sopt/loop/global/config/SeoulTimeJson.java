package org.sopt.loop.global.config;

import static java.time.format.DateTimeFormatter.ISO_DATE_TIME;
import static java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME;
import static java.time.temporal.ChronoUnit.SECONDS;
import static org.sopt.loop.global.config.ClockConfig.SEOUL;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import org.springframework.boot.jackson.JacksonComponent;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;

/** JSON의 시각을 모두 2027-01-16T19:30:00+09:00 모양으로 쓴다. LocalDateTime은 모두 한국 시각이다. */
@JacksonComponent
class SeoulTimeJson {
    static class LocalDateTimeSerializer extends ValueSerializer<LocalDateTime> {
        @Override
        public void serialize(LocalDateTime value, JsonGenerator json, SerializationContext context) {
            json.writeString(ISO_OFFSET_DATE_TIME.format(value.truncatedTo(SECONDS).atZone(SEOUL)));
        }
    }

    /** Jackson 기본값은 "…Z"의 Z를 버려 9시간 틀리고 "+09:00"은 거부하므로, 시간대가 있으면 한국 시각으로 바꿔 읽는다. */
    static class LocalDateTimeDeserializer extends ValueDeserializer<LocalDateTime> {
        @Override
        public LocalDateTime deserialize(JsonParser json, DeserializationContext context) {
            String text = json.getValueAsString();
            try {
                return switch (ISO_DATE_TIME.parseBest(text, OffsetDateTime::from, LocalDateTime::from)) {
                    case OffsetDateTime time -> time.atZoneSameInstant(SEOUL).toLocalDateTime();
                    case Object time -> (LocalDateTime) time;
                };
            } catch (DateTimeException e) {
                return (LocalDateTime) context.handleWeirdStringValue(LocalDateTime.class, text, "시각 형식이 아니에요");
            }
        }
    }
}
