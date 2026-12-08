package org.blsys.zyzstp.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 辨证诊断请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisQueryDTO {
    
    @NotEmpty(message = "症状列表不能为空")
    private List<String> symptoms;
}
