package com.myblog.integration;

import com.myblog.dto.ExperienceRequest;
import com.myblog.model.Experience;
import com.myblog.service.ExperienceService;
import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class ExperiencePersistenceIT {
    @Autowired private ExperienceService experiences;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void createsUpdatesOrdersAndDeletesDatabaseRows() {
        var earlier = experiences.create(experience(2024, "早期记录"));
        var latest = experiences.create(experience(2026, "近期记录"));
        Set<Long> ids = Set.of(earlier.getId(), latest.getId());
        assertThat(experiences.list().stream().filter(row -> ids.contains(row.getId())))
                .extracting(Experience::getYear).containsExactly(2026, 2024);
        assertThat(jdbc.queryForObject("SELECT title FROM experience WHERE id = ?", String.class, latest.getId()))
                .isEqualTo("近期记录");

        var moved = experience(2023, "调整年份");
        experiences.update(latest.getId(), moved);
        assertThat(experiences.update(latest.getId(), moved).getYear()).isEqualTo(2023);
        assertThat(jdbc.queryForObject("SELECT experience_year FROM experience WHERE id = ?", Integer.class, latest.getId()))
                .isEqualTo(2023);

        experiences.delete(latest.getId());
        assertThatThrownBy(() -> experiences.getById(latest.getId())).isInstanceOf(NoSuchElementException.class);
        assertThat(experiences.getById(earlier.getId()).getTitle()).isEqualTo("早期记录");
    }

    private static ExperienceRequest experience(int year, String title) {
        return new ExperienceRequest(BigDecimal.valueOf(year), title, "项目", "课程时间轴测试。");
    }
}
