package org.sopt.loop.support;

import org.sopt.loop.domain.dancer.entity.Dancer;

public class DancerFixture {
    public static Dancer dancer(String nameKo) {
        return Dancer.create(nameKo, null, null);
    }

    public static Dancer dancer(String nameKo, String nameEn) {
        return Dancer.create(nameKo, nameEn, null);
    }
}
