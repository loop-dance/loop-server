package org.sopt.loop.domain.song.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.song.entity.Song;

/** 제목과 가수는 한글과 영문 중 하나가 항상 있다. */
public record SongResponse(
        Long id,
        @Nullable String titleKo,
        @Nullable String titleEn,
        @Nullable String artistKo,
        @Nullable String artistEn) {
    public static SongResponse from(Song song) {
        return new SongResponse(
                song.getId(), song.getTitleKo(), song.getTitleEn(), song.getArtistKo(), song.getArtistEn());
    }
}
