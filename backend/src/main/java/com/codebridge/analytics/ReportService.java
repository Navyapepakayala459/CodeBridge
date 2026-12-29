package com.codebridge.analytics;

import com.codebridge.agent.RecommendationEngine;
import com.codebridge.analytics.AnalyticsDtos.*;
import com.codebridge.users.UserService;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/** Builds the learning report as a PDF from the same data as the analytics page. */
@Service
@RequiredArgsConstructor
public class ReportService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final String STYLE = """
            @page { size: A4; margin: 18mm 16mm; @bottom-right { content: 'Page ' counter(page) ' of ' counter(pages); font-size: 8pt; color: #64748b; } }
            body { font-family: Helvetica, sans-serif; font-size: 10pt; color: #0f172a; }
            h1 { font-size: 19pt; margin: 0; } h2 { font-size: 12.5pt; margin: 20px 0 6px; color: #1d4ed8; }
            .muted { color: #475569; } table { width: 100%; border-collapse: collapse; -fs-table-paginate: paginate; }
            th { text-align: left; font-size: 8.5pt; color: #475569; border-bottom: 1.2px solid #94a3b8; padding: 4px; }
            td { border-bottom: 0.6px solid #e2e8f0; padding: 4px; vertical-align: top; } tr { page-break-inside: avoid; }
            .n { text-align: right; } li { margin-bottom: 3px; }
            """;

    private final AnalyticsService analytics;
    private final RecommendationEngine recommendations;
    private final UserService users;

    public byte[] pdf(Long userId, ZoneId zone) {
        var profile = users.view(userId);
        var data = analytics.analytics(userId, zone);
        var t = data.totals();
        var html = new StringBuilder("<html><head><style>").append(STYLE).append("</style></head><body>");
        html.append("<h1>CodeBridge learning report</h1><p class='muted'>").append(safe(profile.displayName()))
                .append(" | ").append(profile.skillLevel().name().charAt(0)).append(profile.skillLevel().name().substring(1).toLowerCase(Locale.ROOT))
                .append(" | ").append(ZonedDateTime.now(zone).format(DATE)).append("</p>");

        html.append("<h2>Summary</h2><table><tr>").append(head("Attempted")).append(head("Solved")).append(head("Reasoning accuracy"))
                .append(head("Implementation accuracy")).append(head("Hints used")).append(head("Streak")).append("</tr><tr>")
                .append(cell(t.attempted())).append(cell(t.solved())).append(cell(percent(t.reasoningAccuracy())))
                .append(cell(percent(t.implementationAccuracy()))).append(cell(t.hintsUsed())).append(cell(t.streakDays() + " days")).append("</tr></table>");
        html.append("<p class='muted'>Reasoning accuracy is the average of your best reasoning score per problem. Implementation accuracy is ")
                .append("the share of code submissions that passed every test. AI scores are estimates.</p>");

        html.append("<h2>Problem history</h2>");
        if (data.history().isEmpty()) {
            html.append("<p>No problems started yet.</p>");
        } else {
            html.append("<table><thead><tr>").append(head("Problem")).append(head("Topic")).append(head("Reasoning: first to best"))
                    .append(head("Attempts")).append(head("Submissions")).append(head("Implementation")).append(head("Hints")).append(head("Result")).append("</tr></thead><tbody>");
            for (var r : data.history()) {
                html.append("<tr>").append(cell(r.title())).append(cell(r.topic().label()))
                        .append(cell(r.firstReasoningScore() == null ? "Not scored" : r.firstReasoningScore() + " to " + r.bestReasoningScore()))
                        .append(cell(r.reasoningAttempts())).append(cell(r.codeSubmissions()))
                        .append(cell(r.implementationScore() == null ? "Not scored" : r.implementationScore())).append(cell(r.hintsUsed()))
                        .append(cell(r.solved() ? r.solutionRevealedBeforeSolving() ? "Solved after viewing the solution" : "Solved" : "In progress")).append("</tr>");
            }
            html.append("</tbody></table>");
        }

        html.append("<h2>Progress by topic</h2>");
        if (data.topics().isEmpty()) {
            html.append("<p>No topic data yet.</p>");
        } else {
            html.append("<table><tr>").append(head("Topic")).append(head("Solved")).append(head("Average reasoning")).append(head("Mastery")).append("</tr>");
            data.topics().forEach(p -> html.append("<tr>").append(cell(p.label())).append(cell(p.solved() + " of " + p.attempted()))
                    .append(cell(percent(p.averageReasoning()))).append(cell(p.mastery() + "%")).append("</tr>"));
            html.append("</table>");
        }

        var strengths = data.topics().stream().filter(p -> p.mastery() >= 60).map(p -> p.label() + " (mastery " + p.mastery() + "%)").toList();
        list(html, "Strengths", strengths, "Strengths appear here once a topic reaches 60% mastery.");
        list(html, "Common mistakes", analytics.mistakes(userId).stream().limit(6)
                .map(m -> m.label() + ": seen " + m.occurrences() + ", corrected " + m.corrected() + ". " + m.tip()).toList(), "No mistakes recorded yet.");
        list(html, "Recommended practice", recommendations.recommend(userId, 5).stream()
                .map(r -> r.title() + " (" + r.topic().label() + ", " + r.difficulty().name().toLowerCase(Locale.ROOT) + "). " + String.join(". ", r.reasons())).toList(), "You have solved every problem.");
        html.append("</body></html>");

        var out = new ByteArrayOutputStream();
        try {
            new PdfRendererBuilder().withHtmlContent(html.toString(), null).toStream(out).run();
        } catch (IOException e) {
            throw new IllegalStateException("The report could not be created", e);
        }
        return out.toByteArray();
    }

    private static void list(StringBuilder html, String title, List<String> items, String empty) {
        html.append("<h2>").append(title).append("</h2>");
        if (items.isEmpty()) {
            html.append("<p>").append(empty).append("</p>");
            return;
        }
        html.append("<ul>");
        items.forEach(i -> html.append("<li>").append(safe(i)).append("</li>"));
        html.append("</ul>");
    }

    private static String head(String text) {
        return "<th>" + text + "</th>";
    }

    private static String cell(Object value) {
        return "<td>" + safe(String.valueOf(value)) + "</td>";
    }

    private static String percent(Integer value) {
        return value == null ? "No data" : value + "%";
    }

    /** Escapes HTML and drops control characters, which are not allowed in XML. */
    private static String safe(String text) {
        return HtmlUtils.htmlEscapeDecimal(text.replaceAll("\\p{Cntrl}", " "));
    }
}
