package mk.ukim.finki.projectapp.web;

import mk.ukim.finki.projectapp.dto.ConfigurationDTO;
import mk.ukim.finki.projectapp.dto.MetricAndRange;
import mk.ukim.finki.projectapp.dto.MetricDTO;
import mk.ukim.finki.projectapp.model.Configur;
import mk.ukim.finki.projectapp.model.Metric;
import mk.ukim.finki.projectapp.service.ConfigurationMetricService;
import mk.ukim.finki.projectapp.service.ConfigurationService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/configuration")
public class ConfigurationController {

    private final ConfigurationService configurationService;
    private final ConfigurationMetricService configurationMetricService;

    public ConfigurationController(ConfigurationService configurationService, ConfigurationMetricService configurationMetricService) {
        this.configurationService = configurationService;
        this.configurationMetricService = configurationMetricService;
    }

    @GetMapping
    public List<ConfigurationDTO> getConfigurations() {
        return configurationService.listAll().stream().map(x->new ConfigurationDTO(x.getId(), x.getName())).toList();
    }

    @PostMapping
    public ConfigurationDTO createConfiguration(@RequestParam @NotBlank @Size(max = 100) String name) {
        Configur created = configurationService.create(name.trim());
        return new ConfigurationDTO(created.getId(), created.getName());
    }

    @GetMapping("/metric/{id}")
    public List<MetricAndRange> getMetricsByConfiguration(@PathVariable Long id) {
        return configurationMetricService.getMetricsByConfiguration(configurationService.findById(id)).stream().map(x->new MetricAndRange(x.getMetric().getId(), x.getRange())).toList();
    }
}
