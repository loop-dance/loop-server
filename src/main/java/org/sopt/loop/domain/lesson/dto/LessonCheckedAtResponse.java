package org.sopt.loop.domain.lesson.dto;

import java.time.LocalDateTime;
import org.jspecify.annotations.Nullable;

public record LessonCheckedAtResponse(@Nullable LocalDateTime checkedAt) {}
