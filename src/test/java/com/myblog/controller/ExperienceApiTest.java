package com.myblog.controller;

import com.myblog.dto.ExperienceRequest;
import com.myblog.error.ApiExceptionHandler;
import com.myblog.model.Experience;
import com.myblog.service.ExperienceService;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExperienceController.class)
@Import(ApiExceptionHandler.class)
class ExperienceApiTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private ExperienceService experiences;

    @Test
    void experienceRoutesShareTheResultContract() throws Exception {
        var saved = new Experience();
        saved.setId(18L);
        saved.setYear(2026);
        saved.setTitle("课程项目");
        saved.setCategory("项目");
        saved.setDescription("制作年度经历时间轴。");
        String payload = """
                {"year":2026,"title":"课程项目","category":"项目","description":"制作年度经历时间轴。"}
                """;
        when(experiences.list()).thenReturn(List.of(saved));
        when(experiences.getById(18L)).thenReturn(saved);
        when(experiences.create(any(ExperienceRequest.class))).thenReturn(saved);
        when(experiences.update(eq(18L), any(ExperienceRequest.class))).thenReturn(saved);

        mvc.perform(get("/experiences")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].year").value(2026));
        mvc.perform(get("/experiences/18")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("课程项目"));
        mvc.perform(post("/experiences").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(18));
        mvc.perform(put("/experiences/18").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mvc.perform(delete("/experiences/18")).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        verify(experiences).delete(18L);
    }

    @Test
    void rejectsFractionalYearAndReportsMissingExperience() throws Exception {
        mvc.perform(post("/experiences").contentType(MediaType.APPLICATION_JSON).content("""
                {"year":2026.5,"title":"课程项目","category":"项目","description":"制作年度经历时间轴。"}
                """)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));

        when(experiences.getById(999L)).thenThrow(new NoSuchElementException("经历不存在"));
        mvc.perform(get("/experiences/999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("经历不存在"));
    }
}
