package org.blsys.zyzstp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SyndromeScore {
    private String syndromeName;
    private double score;
    private boolean diagnosed;
}
