package com.codebridge.problems;

import com.codebridge.problems.ProblemDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Administrator: problem library")
@RestController
@RequestMapping("/api/admin/problems")
@RequiredArgsConstructor
public class AdminProblemController {
    private final AdminProblemService problems;

    @Operation(summary = "List all library problems")
    @GetMapping
    List<AdminProblemRow> list() {
        return problems.list();
    }

    @Operation(summary = "Read a problem with its reference solution and hidden tests")
    @GetMapping("/{id}")
    AdminProblem get(@PathVariable Long id) {
        return problems.get(id);
    }

    @Operation(summary = "Add a problem")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AdminProblem create(@Valid @RequestBody AdminProblem problem) {
        return problems.save(null, problem);
    }

    @Operation(summary = "Change a problem")
    @PutMapping("/{id}")
    AdminProblem update(@PathVariable Long id, @Valid @RequestBody AdminProblem problem) {
        return problems.save(id, problem);
    }

    @Operation(summary = "Delete a problem that no student has used")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        problems.delete(id);
    }

    @Operation(summary = "Run the reference solution against all tests in Judge0")
    @PostMapping("/{id}/validate")
    ValidationResult validate(@PathVariable Long id) {
        return problems.validate(id);
    }
}
