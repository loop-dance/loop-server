package org.sopt.loop.support;

import org.sopt.loop.domain.song.entity.Song;

public class SongFixture {
    public static Song song() {
        return Song.create("하입 보이", "Hype Boy", "뉴진스", "NewJeans");
    }

    public static Song song(String titleKo) {
        return Song.create(titleKo, null, "가수", null);
    }
}
