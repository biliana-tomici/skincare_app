package com.skincareai.forum;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ForumCommentRepository extends JpaRepository<ForumComment, Long> {

    @EntityGraph(attributePaths = "author")
    @Query("""
            select c from ForumComment c
            where c.post.id = :postId
              and (c.status = com.skincareai.forum.ContentStatus.VISIBLE or c.author.id = :viewerId)
            """)
    Page<ForumComment> findForViewer(@Param("postId") Long postId, @Param("viewerId") Long viewerId,
                                     Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<ForumComment> findByPostId(Long postId, Pageable pageable);

    @EntityGraph(attributePaths = {"author", "post"})
    Page<ForumComment> findByStatus(ContentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"author", "post"})
    @Query("select c from ForumComment c")
    Page<ForumComment> findAllWithAuthor(Pageable pageable);
}
