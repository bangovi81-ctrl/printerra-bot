package dto;
import java.util.List;
public record AccessDirectoryResponse(String defaultExecutorId,List<AccessUserResponse> users) {}
