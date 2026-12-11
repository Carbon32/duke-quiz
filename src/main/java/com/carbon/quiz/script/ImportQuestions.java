package com.carbon.quiz.script;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import tools.jackson.core.type.TypeReference;

import com.carbon.quiz.model.Question;
import com.carbon.quiz.repository.QuestionRepository;

import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(name = "app.seed-on-startup", havingValue = "true")
public class ImportQuestions implements ApplicationRunner {
    private final QuestionRepository questionRepository;
    private final ObjectMapper mapper = new ObjectMapper();

    public ImportQuestions(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("Loading questions from JSON files in the questions directory.");
        Path folderPath = Paths.get("questions");

        try {
            if(!Files.exists(folderPath) || !Files.isDirectory(folderPath)) {
                throw new IllegalStateException("Questions directory not found: " + folderPath.toAbsolutePath());
            }

            System.out.println("Scanning the directory...");

            try (Stream<Path> paths = Files.walk(folderPath, 1)) {
                paths.filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".json"))
                .forEach(filePath -> processSingleFile(filePath, questionRepository, mapper));
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not import questions", exception);
        }

        System.out.println("Completed importing the questions.");
    }

    private static void processSingleFile(Path filePath, QuestionRepository repository, ObjectMapper mapper) {
        String fileName = filePath.getFileName().toString();

        try {
            System.out.println("Processing " + fileName + "...");

            List<Question> questions = mapper.readValue(
                filePath.toFile(),
                new TypeReference<List<Question>>() {}
            );

            int importedCount = 0;
            int skippedCount = 0;

            for (Question question : questions) {
                boolean exists = repository.existsByQuestionText(question.getQuestionText());
                if(!exists) {
                    repository.save(question);
                    importedCount++;
                } else {
                    skippedCount++;
                }
            }

            System.out.println("Imported " + importedCount + " (skipped: " + skippedCount + ")" + " questions from " + fileName);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to process " + fileName, exception);
        }
    }
}
