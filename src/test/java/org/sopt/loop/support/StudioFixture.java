package org.sopt.loop.support;

import org.sopt.loop.domain.region.entity.Region;
import org.sopt.loop.domain.studio.entity.Studio;

public class StudioFixture {
    public static Studio studio(Region region) {
        return Studio.create(region, region.getName() + " 학원", null, null, "https://image.test/logo.webp");
    }
}
