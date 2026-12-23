package mk.ukim.finki.projectapp.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public class WorkspacePayload {

    @NotBlank
    @Size(max = 100)
    private String workspaceName;

    @NotNull
    @Size(max = 100)
    private List<@NotNull Long> ids;

    @NotNull
    @Size(max = 100)
    private List<@NotNull @Pattern(regexp = "^(0_1|1_5)$") String> types;

    @NotNull
    @Size(max = 100)
    private List<@NotNull @Min(0) @Max(1000) Integer> positions;

    public WorkspacePayload() {
    }

    public WorkspacePayload(String workspaceName, List<Long> ids, List<String> types, List<Integer> positions) {
        this.workspaceName = workspaceName;
        this.ids = ids;
        this.types = types;
        this.positions = positions;
    }

    @AssertTrue(message = "ids, types and positions must have the same length")
    public boolean isConsistent() {
        return ids == null || types == null || positions == null
                || (ids.size() == types.size() && ids.size() == positions.size());
    }

    public String getWorkspaceName() { return workspaceName; }
    public void setWorkspaceName(String workspaceName) { this.workspaceName = workspaceName; }
    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }
    public List<String> getTypes() { return types; }
    public void setTypes(List<String> types) { this.types = types; }
    public List<Integer> getPositions() { return positions; }
    public void setPositions(List<Integer> positions) { this.positions = positions; }
}
