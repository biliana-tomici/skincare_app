package com.skincareai.forum;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ForumPostRepository extends JpaRepository<ForumPost, Long> {

    /** Posts matching {@code search} (empty string matches all) that are visible, or authored by the viewer. */
    @EntityGraph(attributePaths = "author")
    @Query("""
            select p from ForumPost p
            where (p.status = com.skincareai.forum.ContentStatus.VISIBLE or p.author.id = :viewerId)
              and (lower(p.title) like lower(concat('%', :search, '%'))
                   or lower(p.content) like lower(concat('%', :search, '%')))
            """)
    Page<ForumPost> searchForViewer(@Param("search") String search, @Param("viewerId") Long viewerId,
                                    Pageable pageable);

    @EntityGraph(attributePaths = "author")
    @Query("""
            select p from ForumPost p
            where (lower(p.title) like lower(concat('%', :search, '%'))
                   or lower(p.content) like lower(concat('%', :search, '%')))
            """)
    Page<ForumPost> searchAll(@Param("search") String search, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    @Query("""
            select p from ForumPost p
            where p.status = :status
              and (lower(p.title) like lower(concat('%', :search, '%'))
                   or lower(p.content) like lower(concat('%', :search, '%')))
            """)
    Page<ForumPost> searchByStatus(@Param("search") String search, @Param("status") ContentStatus status,
                                   Pageable pageable);

    long countByStatus(ContentStatus status);

    @Modifying(flushAutomatically = true)
    @Query("update ForumPost p set p.likeCount = p.likeCount + :delta where p.id = :id")
    void adjustLikeCount(@Param("id") Long id, @Param("delta") int delta);

    @Modifying(flushAutomatically = true)
    @Query("update ForumPost p set p.commentCount = p.commentCount + :delta where p.id = :id")
    void adjustCommentCount(@Param("id") Long id, @Param("delta") int delta);

    @Query("select p.likeCount from ForumPost p where p.id = :id")
    int findLikeCount(@Param("id") Long id);

    /** Recomputes the denormalized counters from scratch, e.g. after a user's likes/comments were cascade-deleted. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            update forum_posts set
              like_count = (select count(*) from post_likes l where l.post_id = forum_posts.id),
              comment_count = (select count(*) from forum_comments c
                               where c.post_id = forum_posts.id and c.status = 'VISIBLE')
            """)
    void recomputeCounters();
}
