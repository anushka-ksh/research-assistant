package com.research.assistant;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true) // if it returns properties unknown to our app then ignore it instead of
                                            // throwing error
public class GeminiResponse {
    private List<Candidate> candidates;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true) // if it returns properties unknown to our app then ignore it instead of
                                                // throwing error

    public static class Candidate {
        private Content content;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true) // if it returns properties unknown to our app then ignore it instead of
                                                // throwing error

    public static class Content {
        private List<Part> parts;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true) // if it returns properties unknown to our app then ignore it instead of
                                                // throwing error

    public static class Part {
        private String text;
    }
}
