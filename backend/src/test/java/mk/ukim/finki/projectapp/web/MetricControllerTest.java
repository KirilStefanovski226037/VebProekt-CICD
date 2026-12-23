package mk.ukim.finki.projectapp.web;

import mk.ukim.finki.projectapp.model.Metric;
import mk.ukim.finki.projectapp.model.MetricType;
import mk.ukim.finki.projectapp.service.MetricService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web-layer tests (no database needed) covering the input validation and
 * authorization rules added as security fixes.
 */
@WebMvcTest(MetricController.class)
class MetricControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MetricService metricService;

    @Test
    void createsCustomMetric() throws Exception {
        when(metricService.create(eq("helpfulness"), eq(MetricType.Custom)))
                .thenReturn(new Metric("helpfulness", MetricType.Custom));

        mvc.perform(post("/metric").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"helpfulness\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("helpfulness"))
                .andExpect(jsonPath("$.type").value("Custom"));
    }

    @Test
    void rejectsHtmlInMetricName() throws Exception {
        mvc.perform(post("/metric").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"<script>alert(1)</script>\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid request"));
        verifyNoInteractions(metricService);
    }

    @Test
    void rejectsBlankMetricName() throws Exception {
        mvc.perform(post("/metric").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void forbidsDeletingDefaultMetric() throws Exception {
        when(metricService.findMetricById(1L)).thenReturn(new Metric("accuracy", MetricType.Default));

        mvc.perform(post("/metric/delete/1"))
                .andExpect(status().isForbidden());
        verify(metricService, never()).deleteById(any());
    }

    @Test
    void deletesCustomMetric() throws Exception {
        when(metricService.findMetricById(11L)).thenReturn(new Metric("helpfulness", MetricType.Custom));

        mvc.perform(post("/metric/delete/11"))
                .andExpect(status().isOk());
        verify(metricService).deleteById(11L);
    }

    @Test
    void unknownMetricIs404() throws Exception {
        when(metricService.findMetricById(999L))
                .thenThrow(new mk.ukim.finki.projectapp.model.exceptions.InvalidMetricIdException());

        mvc.perform(post("/metric/delete/999"))
                .andExpect(status().isNotFound());
    }
}
