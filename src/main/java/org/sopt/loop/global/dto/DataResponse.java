package org.sopt.loop.global.dto;

/** 성공한 응답의 겉모양. Controller는 data만 돌려주고 DataResponseAdvice가 감싼다. */
public record DataResponse(int status, Object data) {}
