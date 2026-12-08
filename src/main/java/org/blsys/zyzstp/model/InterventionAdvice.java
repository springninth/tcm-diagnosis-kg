package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InterventionAdvice {
    private String syndromeName;
    private String dietAdvice;
    private String lifestyleAdvice;
    private String exerciseAdvice;
    private String acupointAdvice;
    private List<String> recommendedFoods;
    private List<String> avoidFoods;
}
