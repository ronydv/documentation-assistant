package com.example.documentation_assistant;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.core.io.Resource;
import org.springframework.shell.command.annotation.Command;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@RestController
@RequestMapping("/docs")
public class DocAssistantController {

    private final VectorStore vectorStore;
    private final OllamaChatModel ollamaChatModel;
    @Value("classpath:/prompts/spring-boot-reference.st")
    private Resource sbPromptTemplate;

    @PostMapping("/chat")
    public String question(@DefaultValue(value = "What is Spring Boot") @RequestBody LLMRequest body) {
        List<String> relevantDocs = findSimilarDocuments(body.message());
        if (relevantDocs.isEmpty()) {
            return "There is no such answer in the documentation";
        }
        PromptTemplate promptTemplate = new PromptTemplate(sbPromptTemplate);
        Map<String, Object> promptParameters = new HashMap<>();
        promptParameters.put("input", body.message());
        promptParameters.put("documents", String.join("\n", relevantDocs));
        return ollamaChatModel.call(promptTemplate.create(promptParameters))
                .getResult()
                .getOutput()
                .getText();
    }

    private List<String> findSimilarDocuments(String message) {
        List<Document> similarDocuments = vectorStore.similaritySearch(SearchRequest.builder()
                .query(message)
                .topK(5)
                .similarityThreshold(0.7) // Add threshold (adjust as needed) minimum similarity score required for vector search results
                .build());
        if (similarDocuments.isEmpty()) return Collections.emptyList();
        return similarDocuments.stream()
                .map(Document::getText)
                .toList();
    }
}
