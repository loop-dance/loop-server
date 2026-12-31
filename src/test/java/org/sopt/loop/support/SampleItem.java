package org.sopt.loop.support;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.entity.BaseTimeEntity;

/** JPA로 저장하다 난 제약 위반이 어떤 응답이 되는지 보는 엔티티. */
@Entity
@Table(name = "sample_items")
class SampleItem extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "parent_id")
    private @Nullable Long parentId;

    protected SampleItem() {}

    static SampleItem create(String name, int quantity, @Nullable Long parentId) {
        SampleItem item = new SampleItem();
        item.name = name;
        item.quantity = quantity;
        item.parentId = parentId;
        return item;
    }
}
