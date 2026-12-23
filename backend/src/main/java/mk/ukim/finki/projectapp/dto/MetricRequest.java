package mk.ukim.finki.projectapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class MetricRequest {

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "^[\\p{L}\\p{N} _\\-]+$", message = "Only letters, digits, spaces, '_' and '-' are allowed")
    private String name;

    public MetricRequest() {
    }

    public MetricRequest(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
