package org.sopt.loop.domain.song.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.entity.BaseTimeEntity;

@Entity
@Table(name = "songs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Song extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 200)
    private @Nullable String titleKo;

    @Column(length = 200)
    private @Nullable String titleEn;

    @Column(length = 200)
    private @Nullable String artistKo;

    @Column(length = 200)
    private @Nullable String artistEn;

    @Column(nullable = false, length = 810, insertable = false, updatable = false)
    private String searchText;

    @Version
    @Column(nullable = false)
    private long version;

    public static Song create(
            @Nullable String titleKo, @Nullable String titleEn, @Nullable String artistKo, @Nullable String artistEn) {
        Song song = new Song();
        song.titleKo = titleKo;
        song.titleEn = titleEn;
        song.artistKo = artistKo;
        song.artistEn = artistEn;
        return song;
    }
}
