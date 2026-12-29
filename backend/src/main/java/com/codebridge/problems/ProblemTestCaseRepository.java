package com.codebridge.problems;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ProblemTestCaseRepository extends JpaRepository<ProblemTestCase, Long> {
    List<ProblemTestCase> findByProblemIdOrderByPosition(Long problemId);

    List<ProblemTestCase> findByProblemIdAndKindOrderByPosition(Long problemId, TestKind kind);

    @Modifying
    @Query("delete from ProblemTestCase t where t.problemId = :problemId")
    void deleteAllOf(Long problemId);
}
