package com.skincareai.analysis;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;

public interface SkinAnalysisRepository extends JpaRepository<SkinAnalysis, Long> {

    Page<SkinAnalysis> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Optional<SkinAnalysis> findByIdAndUserId(Long id, Long userId);

    Optional<SkinAnalysis> findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    List<SkinAnalysis> findByUserId(Long userId);

    @Query("select a.skinType as skinType, count(a) as total from SkinAnalysis a group by a.skinType")
    List<SkinTypeCount> countBySkinType();

    @Query("""
            select c.condition as condition, count(c) as total
            from SkinAnalysis a join a.conditions c
            group by c.condition
            """)
    List<ConditionCount> countByCondition();

    interface SkinTypeCount {
        SkinType getSkinType();

        long getTotal();
    }

    interface ConditionCount {
        SkinConcern getCondition();

        long getTotal();
    }
}
