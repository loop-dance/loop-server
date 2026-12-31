package org.sopt.loop.global.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Job의 @Scheduled를 켠다. 테스트에서는 정해진 때에 저절로 돌지 않게 끄고 Job을 직접 부른다. */
@Configuration
@ConditionalOnBooleanProperty(name = "loop.scheduling", matchIfMissing = true)
@EnableScheduling
class SchedulingConfig {}
