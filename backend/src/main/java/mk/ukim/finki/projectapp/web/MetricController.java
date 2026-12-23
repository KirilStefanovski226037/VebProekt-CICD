package mk.ukim.finki.projectapp.web;

import mk.ukim.finki.projectapp.dto.MetricDTO;
import mk.ukim.finki.projectapp.dto.MetricRequest;
import mk.ukim.finki.projectapp.model.Metric;
import mk.ukim.finki.projectapp.model.MetricType;
import jakarta.validation.Valid;
import mk.ukim.finki.projectapp.model.exceptions.ForbiddenOperationException;
import mk.ukim.finki.projectapp.service.MetricService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/metric")
public class MetricController {

    private final MetricService metricService;

    public MetricController(MetricService metricService) {
        this.metricService = metricService;
    }

    @GetMapping
    public List<MetricDTO> getMetrics() {
        return metricService.listAll().stream().map(x->new MetricDTO(x.getId(), x.getName(), x.getType().toString())).toList();
    }

    @PostMapping
    public ResponseEntity<MetricDTO> createMetric(@Valid @RequestBody MetricRequest request) {
        String name = request.getName().trim();
        Metric newMetric = metricService.create(name, MetricType.Custom);
        return ResponseEntity.ok(new MetricDTO(newMetric.getId(), newMetric.getName(), newMetric.getType().toString()));
    }

    @PostMapping("/delete/{id}")
    public ResponseEntity<Void> deleteMetric(@PathVariable Long id) {
        // Built-in (Default) metrics are referenced by the predefined configurations
        // and must not be deletable through the public API.
        Metric metric = metricService.findMetricById(id);
        if (metric.getType() != MetricType.Custom) {
            throw new ForbiddenOperationException("Default metrics cannot be deleted");
        }
        metricService.deleteById(id);
        return ResponseEntity.ok().build();
    }
}
