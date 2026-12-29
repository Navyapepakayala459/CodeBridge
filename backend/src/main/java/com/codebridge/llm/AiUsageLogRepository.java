package com.codebridge.llm;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AiUsageLogRepository extends JpaRepository<AiUsageLog, Long> {

    @Query("""
            select coalesce(sum(coalesce(l.inputTokens, 0) + coalesce(l.outputTokens, 0)), 0)
            from AiUsageLog l where l.userId = :userId and l.createdAt >= :since""")
    long tokensSince(Long userId, Instant since);

    interface OperationUsage {
        String getOperation();
        String getModel();
        long getRequests();
        long getCached();
        long getErrors();
        /** Null when no provider reported tokens. */
        Long getInputTokens();
        Long getOutputTokens();
        BigDecimal getCost();
        Double getAverageLatencyMs();
    }

    /** userId 0 means everyone. Cached answers are not requests, so they are counted separately. */
    @Query("""
            select l.operation as operation, l.model as model,
                   sum(case when l.status <> 'CACHED' then 1 else 0 end) as requests,
                   sum(case when l.status = 'CACHED' then 1 else 0 end) as cached,
                   sum(case when l.status = 'ERROR' then 1 else 0 end) as errors,
                   sum(l.inputTokens) as inputTokens, sum(l.outputTokens) as outputTokens,
                   sum(l.estimatedCost) as cost,
                   avg(case when l.status = 'SUCCESS' then l.latencyMs else null end) as averageLatencyMs
            from AiUsageLog l where (:userId = 0L or l.userId = :userId) and l.createdAt >= :since
            group by l.operation, l.model order by l.operation, l.model""")
    List<OperationUsage> summarize(Long userId, Instant since);
}
