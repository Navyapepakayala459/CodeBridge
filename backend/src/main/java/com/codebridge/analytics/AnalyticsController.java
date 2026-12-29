package com.codebridge.analytics;

import com.codebridge.agent.RecommendationEngine;
import com.codebridge.agent.RecommendationEngine.Recommendation;
import com.codebridge.analytics.AnalyticsDtos.*;
import com.codebridge.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Learning analytics")
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService analytics;
    private final ReportService reports;
    private final RecommendationEngine recommendations;

    @Operation(summary = "Everything on the dashboard", description = "timeZone decides where a day starts, for example Asia/Kolkata.")
    @GetMapping("/dashboard")
    Dashboard dashboard(@AuthenticationPrincipal CurrentUser user, @RequestParam(defaultValue = "UTC") String timeZone) {
        return analytics.dashboard(user.id(), zone(timeZone));
    }

    @Operation(summary = "Detailed history and scores")
    @GetMapping
    Analytics all(@AuthenticationPrincipal CurrentUser user, @RequestParam(defaultValue = "UTC") String timeZone) {
        return analytics.analytics(user.id(), zone(timeZone));
    }

    @Operation(summary = "Recurring logical mistakes with revision tips")
    @GetMapping("/mistakes")
    List<MistakeView> mistakes(@AuthenticationPrincipal CurrentUser user) {
        return analytics.mistakes(user.id());
    }

    @Operation(summary = "Next problems, chosen with fixed rules")
    @GetMapping("/recommendations")
    List<Recommendation> recommendations(@AuthenticationPrincipal CurrentUser user,
                                         @RequestParam(defaultValue = "5") @Min(1) @Max(20) int count) {
        return recommendations.recommend(user.id(), count);
    }

    @Operation(summary = "AI requests, tokens and estimated cost", description = "Administrators can set everyone=true.")
    @GetMapping("/ai-usage")
    Usage usage(@AuthenticationPrincipal CurrentUser user, @RequestParam(defaultValue = "false") boolean everyone,
                @RequestParam(defaultValue = "30") @Min(1) @Max(365) int days) {
        return analytics.usage(user.id(), everyone && user.isAdmin(), days);
    }

    @Operation(summary = "Download the learning report as PDF")
    @GetMapping(value = "/report", produces = MediaType.APPLICATION_PDF_VALUE)
    ResponseEntity<byte[]> report(@AuthenticationPrincipal CurrentUser user, @RequestParam(defaultValue = "UTC") String timeZone) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("codebridge-learning-report.pdf").build().toString())
                .body(reports.pdf(user.id(), zone(timeZone)));
    }

    private static ZoneId zone(String name) {
        try {
            return ZoneId.of(name);
        } catch (DateTimeException e) {
            return ZoneOffset.UTC;
        }
    }
}
