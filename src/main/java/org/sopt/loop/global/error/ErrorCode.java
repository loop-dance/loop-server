package org.sopt.loop.global.error;

import org.springframework.http.HttpStatus;

/** 도메인마다 enum으로 구현한다. 코드 이름은 서버 전체에서 겹치지 않아야 한다. */
public interface ErrorCode {
    String name();

    HttpStatus getStatus();

    String getMessage();
}
