package com.skincareai.analysis;

import com.skincareai.skin.SkinConcern;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DetectedCondition {

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_name", nullable = false, length = 30)
    private SkinConcern condition;

    @Column(nullable = false)
    private double confidence;
}
