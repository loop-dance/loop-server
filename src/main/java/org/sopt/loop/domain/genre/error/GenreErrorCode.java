package org.sopt.loop.domain.genre.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum GenreErrorCode implements ErrorCode {
    GENRE_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 장르예요.");

    private final HttpStatus status;
    private final String message;
}
