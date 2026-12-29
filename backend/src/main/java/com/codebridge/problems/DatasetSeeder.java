package com.codebridge.problems;

import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Loads dataset/problems.json into the database. Problems that already exist (same slug) are skipped, so a restart
 * changes nothing and new problems are added by extending the dataset.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatasetSeeder implements ApplicationRunner {
    private final ObjectMapper json;
    private final ProblemRepository problems;
    private final ProblemWriter writer;

    record SeedTest(TestKind kind, String input, String expectedOutput) {}

    record SeedProblem(String slug, String title, Topic topic, Difficulty difficulty, String description, String inputFormat,
                       String outputFormat, String constraints, String explanation, String expectedTime, String expectedSpace,
                       String objective, List<String> concepts, List<String> edgeCases, List<String> dataStructures,
                       List<String> hints, String referenceSolution, String inputValidator, List<SeedTest> tests) {}

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        SeedProblem[] seeds;
        try (var in = new ClassPathResource("dataset/problems.json").getInputStream()) {
            seeds = json.readValue(in, SeedProblem[].class);
        }
        int added = 0;
        for (var s : seeds) {
            if (problems.existsBySlug(s.slug())) {
                continue;
            }
            writer.write(new Problem(), new ProblemDtos.AdminProblem(null, s.slug(), s.title(), s.topic(), s.difficulty(),
                    s.description(), s.inputFormat(), s.outputFormat(), s.constraints(), s.explanation(), s.expectedTime(),
                    s.expectedSpace(), s.objective(), s.concepts(), s.edgeCases(), s.dataStructures(), s.hints(),
                    s.referenceSolution(), s.inputValidator(), true,
                    s.tests().stream().map(t -> new ProblemDtos.AdminTest(t.kind(), t.input(), t.expectedOutput())).toList()));
            added++;
        }
        log.info("Problem library: {} added, {} already present", added, seeds.length - added);
    }
}
