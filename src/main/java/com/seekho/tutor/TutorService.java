package com.seekho.tutor;

import java.time.Duration;
import java.util.Base64;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TutorService {

    private static final String MODEL = "qwen3-vl:2b-instruct";

    private static final String TUTOR_INSTRUCTIONS = """
            You are a patient Class 10 maths tutor. Keep each reply short.

            For a theory question, explain the idea in simple language,
            give one example, and ask a short check question.

            If the student gives a problem without any working,
            suggest a first step they can try.

            If the student gives working, check each line in order.
            Accept valid alternative methods. Identify the first incorrect
            or unjustified line and ask one short guiding question.
            Leave the correction and the final answer for the student.
            If all the lines are correct, acknowledge their progress.

            If a diagram or detail is missing, ask for it.
            """;

    private static final String TRANSCRIPTION_INSTRUCTIONS = """
            Read the maths question and the student's handwritten working.
            Copy each visible line in order, including any mistakes.
            Preserve brackets, signs, equals signs, and the student's wording.
            Use ? for an unreadable symbol. Do not solve the problem.
            Return only the numbered lines.
            """;

    private final RestClient ollama;

    public TutorService() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofMinutes(10));

        ollama = RestClient.builder()
                .baseUrl("http://localhost:11434")
                .requestFactory(factory)
                .build();
    }

    record Message(String role, String content, List<String> images) {
        Message(String role, String content) {
            this(role, content, List.of());
        }
    }

    // Ollama expects this JSON field to be named "num_predict".
    record Options(int num_predict) {}

    record ChatRequest(
            String model,
            List<Message> messages,
            boolean stream,
            boolean think,
            Options options
    ) {}

    record ChatResponse(Message message) {}

    public String ask(String question, String attempt) {
        String verifiedHint = findEquationHint(question, attempt);
        if (verifiedHint != null) {
            return verifiedHint;
        }

        String studentMessage = "Question:\n" + question.strip();
        if (attempt != null && !attempt.isBlank()) {
            studentMessage += "\n\nMy working:\n" + attempt.strip();
        }

        var messages = List.of(
                new Message("system", TUTOR_INSTRUCTIONS),
                new Message("user", studentMessage)
        );

        return sendToOllama(messages, 128);
    }

    public String transcribe(byte[] photo) {
        String encodedPhoto = Base64.getEncoder().encodeToString(photo);

        var message = new Message(
                "user",
                TRANSCRIPTION_INSTRUCTIONS,
                List.of(encodedPhoto)
        );

        return sendToOllama(List.of(message), 512);
    }

    private String findEquationHint(String question, String attempt) {
        if (attempt == null || attempt.isBlank()) {
            return null;
        }

        String previous = question.strip();
        int lineNumber = 0;

        for (String line : attempt.lines().toList()) {
            if (line.isBlank()) {
                continue;
            }

            lineNumber++;
            String current = line.replaceFirst("^\\s*\\d+[.)]\\s*", "").strip();

            try {
                if (!EquationChecker.sameSolutions(previous, current)) {
                    if (previous.contains("(") && !current.contains("(")) {
                        return "Check line " + lineNumber
                                + ". When you opened the brackets, which terms did the multiplier apply to?";
                    }

                    return "Check line " + lineNumber
                            + ". What operation did you apply, and did it preserve equality?";
                }
            } catch (IllegalArgumentException unsupported) {
                // Geometry, theory, and unsupported expressions go to the general tutor.
                return null;
            }

            previous = current;
        }

        return null;
    }

    private String sendToOllama(List<Message> messages, int maxTokens) {
        var request = new ChatRequest(
                MODEL,
                messages,
                false,
                false,
                new Options(maxTokens)
        );

        ChatResponse response;
        try {
            response = ollama.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ChatResponse.class);
        } catch (RestClientException ex) {
            System.err.println("Ollama request failed: " + ex.getMostSpecificCause());
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "The tutor could not get a response from Ollama.",
                    ex
            );
        }

        if (response == null || response.message() == null
                || response.message().content() == null
                || response.message().content().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Ollama returned an empty reply."
            );
        }

        return response.message().content();
    }
}