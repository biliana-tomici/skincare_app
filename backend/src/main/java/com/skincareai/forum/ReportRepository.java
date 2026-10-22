package com.skincareai.forum;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsByReporterIdAndTargetTypeAndTargetIdAndStatus(Long reporterId, Report.TargetType targetType,
                                                                Long targetId, Report.Status status);

    @EntityGraph(attributePaths = {"reporter", "resolvedBy"})
    Page<Report> findByStatus(Report.Status status, Pageable pageable);

    @EntityGraph(attributePaths = {"reporter", "resolvedBy"})
    @Query("select r from Report r")
    Page<Report> findAllWithUsers(Pageable pageable);

    List<Report> findByTargetTypeAndTargetIdAndStatus(Report.TargetType targetType, Long targetId,
                                                      Report.Status status);

    long countByStatus(Report.Status status);

    @Modifying
    @Query("delete from Report r where r.targetType = :type and r.targetId = :targetId")
    void deleteByTarget(@Param("type") Report.TargetType type, @Param("targetId") Long targetId);

    @Modifying
    @Query("""
            delete from Report r
            where r.targetType = com.skincareai.forum.Report.TargetType.COMMENT
              and r.targetId in (select c.id from ForumComment c where c.post.id = :postId)
            """)
    void deleteCommentReportsOfPost(@Param("postId") Long postId);

    /** Removes reports whose target post/comment no longer exists (e.g. after a user and their content is deleted). */
    @Modifying
    @Query("""
            delete from Report r
            where (r.targetType = com.skincareai.forum.Report.TargetType.POST
                   and not exists (select 1 from ForumPost p where p.id = r.targetId))
               or (r.targetType = com.skincareai.forum.Report.TargetType.COMMENT
                   and not exists (select 1 from ForumComment c where c.id = r.targetId))
            """)
    void deleteOrphaned();
}
