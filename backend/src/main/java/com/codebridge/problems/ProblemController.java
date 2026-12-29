package com.codebridge.problems;

import com.codebridge.common.PageResponse;
import com.codebridge.problems.ProblemDtos.*;
import com.codebridge.problems.ProblemService.StatusFilter;
import com.codebridge.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Problems and bookmarks")
@RestController
@RequestMapping("/api/problems")
@RequiredArgsConstructor
public class ProblemController {
    private final ProblemService problems;

    @Operation(summary = "Search and filter problems", description = "Set mine=true to list the custom problems you added.")
    @GetMapping
    PageResponse<ProblemSummary> browse(@AuthenticationPrincipal CurrentUser user,
                                        @RequestParam(defaultValue = "false") boolean mine,
                                        @RequestParam(required = false) Topic topic,
                                        @RequestParam(required = false) Difficulty difficulty,
                                        @RequestParam(defaultValue = "") @Size(max = 100) String search,
                                        @RequestParam(defaultValue = "ALL") StatusFilter status,
                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                        @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return problems.browse(user.id(), mine, topic, difficulty, search, status, page, size);
    }

    @Operation(summary = "Read one problem with its sample tests")
    @GetMapping("/{id}")
    ProblemDetail detail(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return problems.detail(user.id(), id);
    }

    @Operation(summary = "Add your own problem with one or two sample tests")
    @PostMapping("/custom")
    @ResponseStatus(HttpStatus.CREATED)
    ProblemDetail createCustom(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody CustomProblemRequest request) {
        return problems.createCustom(user.id(), request);
    }

    @Operation(summary = "Delete one of your own problems and its history")
    @DeleteMapping("/custom/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCustom(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        problems.deleteCustom(user.id(), id);
    }

    @Operation(summary = "Add a bookmark")
    @PutMapping("/{id}/bookmark")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addBookmark(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        problems.bookmark(user.id(), id, true);
    }

    @Operation(summary = "Remove a bookmark")
    @DeleteMapping("/{id}/bookmark")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeBookmark(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        problems.bookmark(user.id(), id, false);
    }
}
