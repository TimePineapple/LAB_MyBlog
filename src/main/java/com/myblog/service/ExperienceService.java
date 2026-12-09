package com.myblog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.myblog.dto.ExperienceRequest;
import com.myblog.mapper.ExperienceMapper;
import com.myblog.model.Experience;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExperienceService {
    private final ExperienceMapper mapper;

    public ExperienceService(ExperienceMapper mapper) {
        this.mapper = mapper;
    }

    public List<Experience> list() {
        return mapper.selectList(new LambdaQueryWrapper<Experience>()
                .orderByDesc(Experience::getYear)
                .orderByDesc(Experience::getId));
    }

    public Experience getById(long id) {
        return Optional.ofNullable(mapper.selectById(id))
                .orElseThrow(() -> new NoSuchElementException("经历不存在"));
    }

    public Experience create(ExperienceRequest request) {
        Experience experience = fromRequest(request);
        mapper.insert(experience);
        return experience;
    }

    @Transactional
    public Experience update(long id, ExperienceRequest request) {
        Experience experience = fromRequest(request);
        experience.setId(id);
        mapper.updateById(experience);
        // 回读可以区分已删除的记录和提交原值的合法编辑。
        return getById(id);
    }

    public void delete(long id) {
        if (mapper.deleteById(id) == 0) {
            throw new NoSuchElementException("经历不存在");
        }
    }

    private static Experience fromRequest(ExperienceRequest request) {
        Experience experience = new Experience();
        experience.setYear(request.year().intValueExact());
        experience.setTitle(request.title().strip());
        experience.setCategory(request.category().strip());
        experience.setDescription(request.description().strip());
        return experience;
    }
}
