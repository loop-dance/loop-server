package org.sopt.loop.domain.studio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.region.entity.Region;
import org.sopt.loop.global.entity.BaseTimeEntity;

@Entity
@Table(name = "studios")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Studio extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id", nullable = false)
    private Region region;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 200)
    private @Nullable String address;

    @Column(length = 2000)
    private @Nullable String instagramUrl;

    @Column(length = 2000)
    private @Nullable String logoUrl;

    @Column(nullable = false, length = 110, insertable = false, updatable = false)
    private String searchText;

    @Version
    @Column(nullable = false)
    private long version;

    public static Studio create(
            Region region,
            String name,
            @Nullable String address,
            @Nullable String instagramUrl,
            @Nullable String logoUrl) {
        Studio studio = new Studio();
        studio.region = region;
        studio.name = name;
        studio.address = address;
        studio.instagramUrl = instagramUrl;
        studio.logoUrl = logoUrl;
        return studio;
    }

    public void changeDetails(
            Region region,
            String name,
            @Nullable String address,
            @Nullable String instagramUrl,
            @Nullable String logoUrl) {
        this.region = region;
        this.name = name;
        this.address = address;
        this.instagramUrl = instagramUrl;
        this.logoUrl = logoUrl;
    }
}
