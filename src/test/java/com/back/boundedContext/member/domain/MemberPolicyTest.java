package com.back.boundedContext.member.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MemberPolicyTest {
    private final MemberPolicy memberPolicy = new MemberPolicy();

    // 스프링 없이 만든 객체라 yml 값이 들어오지 않는다. 직접 넣어 준다.
    @BeforeEach
    void setUp() {
        memberPolicy.setPasswordChangeDays(90);
    }

    @Test
    @DisplayName("비밀번호 변경 주기는 90일이다")
    void t1() {
        assertThat(memberPolicy.getNeedToChangePasswordDays()).isEqualTo(90);
        assertThat(memberPolicy.getNeedToChangePasswordPeriod()).isEqualTo(Duration.ofDays(90));
    }

    @Test
    @DisplayName("마지막 변경 시각이 없으면 변경이 필요하다")
    void t2() {
        assertThat(memberPolicy.isNeedToChangePassword(null)).isTrue();
    }

    @Test
    @DisplayName("하루 전에 변경했으면 변경이 필요하지 않다")
    void t3() {
        assertThat(memberPolicy.isNeedToChangePassword(LocalDateTime.now().minusDays(1))).isFalse();
    }

    @Test
    @DisplayName("91일 전에 변경했으면 변경이 필요하다")
    void t4() {
        assertThat(memberPolicy.isNeedToChangePassword(LocalDateTime.now().minusDays(91))).isTrue();
    }
}
