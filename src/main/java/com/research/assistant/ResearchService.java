package com.research.assistant;

import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import reactor.util.retry.Retry;
import tools.jackson.databind.ObjectMapper;

@Service
public class ResearchService {

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public ResearchService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public String processContent(ResearchRequest request) {
        String prompt = buildPrompt(request);

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[] {
                        Map.of("parts", new Object[] {
                                Map.of("text", prompt)
                        })
                });

        String response;
        try {
            response = webClient.post()
                    .uri(geminiApiUrl + geminiApiKey)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(25))
                    .retryWhen(
                            Retry.backoff(2, Duration.ofSeconds(2))
                                    .filter(ex -> ex instanceof WebClientResponseException wcre
                                            && wcre.getStatusCode().value() == 503))
                    .block();
        } catch (WebClientResponseException ex) {
            HttpStatusCode status = ex.getStatusCode();
            String body = ex.getResponseBodyAsString();
            System.err.println("Gemini API error -> HTTP " + status + " | Body: " + body);
            throw new ResponseStatusException(status, body, ex);
        } catch (Exception ex) {
            System.err.println("Unexpected error calling Gemini API: " + ex.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), ex);
        }

        return extractTextFromResponse(response);
    }

    private String extractTextFromResponse(String response) {
        try {
            GeminiResponse geminiResponse = objectMapper.readValue(response, GeminiResponse.class);
            if (geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty()) {
                GeminiResponse.Candidate firstCandidate = geminiResponse.getCandidates().get(0);
                if (firstCandidate.getContent() != null
                        && firstCandidate.getContent().getParts() != null
                        && !firstCandidate.getContent().getParts().isEmpty()) {
                    return firstCandidate.getContent().getParts().get(0).getText();
                }
            }
            return "No content found in response";
        } catch (Exception e) {
            return "Error parsing: " + e.getMessage();
        }
    }

    private String buildPrompt(ResearchRequest request) {
        String operation = request.getOperation();
        if (operation == null || operation.isBlank()) {
            throw new IllegalArgumentException("Operation must not be null or blank");
        }

        StringBuilder prompt = new StringBuilder();
        switch (operation) {
            case "summarize":
                prompt.append("summarize the text in 2-3 lines to provide a clear idea of the topic:\n\n");
                break;
            case "suggest":
                prompt.append("based on the text suggest similar topic to study in depth:\n\n");
                break;
            default:
                throw new IllegalArgumentException("Unknown Operation: " + operation);
        }
        prompt.append(request.getContent());
        return prompt.toString();
    }
}