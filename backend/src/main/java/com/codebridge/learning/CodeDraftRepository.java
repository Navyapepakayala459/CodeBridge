package com.codebridge.learning;

import com.codebridge.execution.Language;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodeDraftRepository extends JpaRepository<CodeDraft, Long> {
    List<CodeDraft> findBySessionId(Long sessionId);

    Optional<CodeDraft> findBySessionIdAndLanguage(Long sessionId, Language language);
}
