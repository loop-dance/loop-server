package org.sopt.loop.domain.dancer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.entity.BaseTimeEntity;

@Entity
@Table(name = "dancers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Dancer extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100)
    private @Nullable String nameKo;

    @Column(length = 100)
    private @Nullable String nameEn;

    @Column(length = 2000)
    private @Nullable String instagramUrl;

    @Column(nullable = false, length = 210, insertable = false, updatable = false)
    private String searchText;

    @Version
    @Column(nullable = false)
    private long version;

    public static Dancer create(@Nullable String nameKo, @Nullable String nameEn, @Nullable String instagramUrl) {
        Dancer dancer = new Dancer();
        dancer.nameKo = nameKo;
        dancer.nameEn = nameEn;
        dancer.instagramUrl = instagramUrl;
        return dancer;
    }

    /** 이름 하나만 적을 때 쓴다. 둘 중 하나는 항상 있다(ck_dancers_name). */
    public String getDisplayName() {
        return nameKo != null ? nameKo : Objects.requireNonNull(nameEn);
    }
}
