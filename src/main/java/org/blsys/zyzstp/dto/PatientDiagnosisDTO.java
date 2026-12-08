package org.blsys.zyzstp.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 接诊诊断请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientDiagnosisDTO {
    
    @NotNull(message = "患者姓名不能为空")
    private String patientName;
    
    private String patientIdCard;
    
    private String patientPhone;
    
    @NotEmpty(message = "症状列表不能为空")
    private List<String> symptoms;
}
