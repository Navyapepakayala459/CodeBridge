package com.codebridge.analytics;

import com.codebridge.evaluation.MistakeCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MistakeHistoryRepository extends JpaRepository<MistakeHistory, Long> {
    Optional<MistakeHistory> findByUserIdAndCategory(Long userId, MistakeCategory category);

    List<MistakeHistory> findByUserIdOrderByOccurrencesDescLastSeenAtDesc(Long userId);
}
