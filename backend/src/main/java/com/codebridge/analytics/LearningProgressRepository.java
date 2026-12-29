package com.codebridge.analytics;

import com.codebridge.problems.Topic;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningProgressRepository extends JpaRepository<LearningProgress, Long> {
    Optional<LearningProgress> findByUserIdAndTopic(Long userId, Topic topic);

    List<LearningProgress> findByUserIdOrderByTopic(Long userId);
}
