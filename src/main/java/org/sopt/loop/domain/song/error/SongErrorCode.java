package org.sopt.loop.domain.song.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum SongErrorCode implements ErrorCode {
    SONG_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 곡이에요.");

    private final HttpStatus status;
    private final String message;
}
