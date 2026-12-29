package com.codebridge.problems;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProblemRepository extends JpaRepository<Problem, Long> {
    Optional<Problem> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Problem> findByOwnerIdIsNullAndPublishedTrue();

    List<Problem> findByOwnerIdIsNullOrderByTitle();

    /** search is a lower case LIKE pattern. status is ALL, SOLVED, UNSOLVED or BOOKMARKED. */
    @Query("""
            select p from Problem p
            where ((:mine = true and p.ownerId = :userId) or (:mine = false and p.ownerId is null and p.published = true))
              and (:topic is null or p.topic = :topic)
              and (:difficulty is null or p.difficulty = :difficulty)
              and (lower(p.title) like :search escape '\\' or lower(p.description) like :search escape '\\')
              and (:status = 'ALL'
                or (:status = 'SOLVED' and exists
                    (select 1 from LearningSession s where s.problemId = p.id and s.userId = :userId and s.solvedAt is not null))
                or (:status = 'UNSOLVED' and not exists
                    (select 1 from LearningSession s where s.problemId = p.id and s.userId = :userId and s.solvedAt is not null))
                or (:status = 'BOOKMARKED' and exists
                    (select 1 from Bookmark b where b.problemId = p.id and b.userId = :userId)))
            """)
    Page<Problem> browse(Long userId, boolean mine, Topic topic, Difficulty difficulty, String search, String status,
                         Pageable pageable);
}
