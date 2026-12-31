package org.sopt.loop.support;

import org.sopt.loop.domain.region.entity.Region;

public class RegionFixture {
    public static Region region(String name) {
        return Region.create(null, name, 0);
    }

    public static Region region(String name, Region parent) {
        return Region.create(parent, name, 0);
    }
}
