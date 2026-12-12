package com.research.assistant;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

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

    // this method will query the AI model (in this case gemini api), it will get
    // the response and parse it as a String
    public String processContent(ResearchRequest request) {

        // build the prompt
        String prompt = buildPrompt(request);

        // query the ai model api
        Map<String, Object> requestBody = Map.of(
                "contents", new Object[] {
                        Map.of("parts", new Object[] {
                                Map.of(
                                        "text", prompt)
                        })
                });

        // This snippet uses Spring's WebClient to make a synchronous HTTP POST request
        // to the Gemini API and store the raw JSON response in a String variable
        // (response).
        String response = webClient.post()
                .uri(geminiApiUrl + geminiApiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        // parse the response
        // return reponse
        return ExtractTextFromResponse(response);
    }

    private String ExtractTextFromResponse(String response) {
        // the response that we are getting in "response will be mapped to
        // geminiResponse"
        try {
            GeminiResponse geminiResponse = objectMapper.readValue(response, GeminiResponse.class);
            if (geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty()) {
                GeminiResponse.Candidate firstCandidate = geminiResponse.getCandidates().get(0);
                if (firstCandidate.getContent() != null &&
                        firstCandidate.getContent().getParts() != null &&
                        !firstCandidate.getContent().getParts().isEmpty()) {
                    return firstCandidate.getContent().getParts().get(0).getText();
                }
            }
            return "No content found in response";

        } catch (Exception e) {
            return "Error parsing: " + e.getMessage();
        }
    }

    private String buildPrompt(ResearchRequest request) {
        StringBuilder prompt = new StringBuilder();
        switch (request.getOperation()) {
            case "summarize":
                prompt.append("summarize the text in 2-3 lines to provide a clear idea of the topic:\n\n");
                break;

            case "suggest":
                prompt.append("based on the text suggest similar topic to study in depth:\n\n");
                break;

            default:
                throw new IllegalArgumentException("Unknown Operation" + request.getOperation());
        }
        prompt.append(request.getContent());
        return prompt.toString();
    }

}
