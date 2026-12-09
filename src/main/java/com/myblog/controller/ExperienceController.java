package com.myblog.controller;

import com.myblog.dto.ExperienceRequest;
import com.myblog.dto.Result;
import com.myblog.model.Experience;
import com.myblog.service.ExperienceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/experiences")
public class ExperienceController {
    private final ExperienceService experiences;

    public ExperienceController(ExperienceService experiences) {
        this.experiences = experiences;
    }

    @GetMapping
    public Result<List<Experience>> list() {
        return Result.ok(experiences.list());
    }

    @GetMapping("/{id}")
    public Result<Experience> getOne(@PathVariable("id") long id) {
        return Result.ok(experiences.getById(id));
    }

    @PostMapping
    public Result<Experience> create(@Valid @RequestBody ExperienceRequest request) {
        return Result.ok(experiences.create(request));
    }

    @PutMapping("/{id}")
    public Result<Experience> update(@PathVariable("id") long id,
            @Valid @RequestBody ExperienceRequest request) {
        return Result.ok(experiences.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") long id) {
        experiences.delete(id);
        return Result.ok(null);
    }
}
