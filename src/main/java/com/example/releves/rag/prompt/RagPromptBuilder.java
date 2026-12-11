package com.example.releves.rag.prompt;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;

import org.springframework.ai.document.Document;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class RagPromptBuilder {

    private final SystemPromptTemplate systemTemplate;

    private final PromptTemplate userTemplate;

    public RagPromptBuilder(

            @Value("classpath:/templates/rag-system.st")
            Resource systemResource,

            @Value("classpath:/templates/rag-user.st")
            Resource userResource

    ) {

        this.systemTemplate =
                new SystemPromptTemplate(systemResource);

        this.userTemplate =
                new PromptTemplate(userResource);
    }

    public Prompt build(
            String question,
            List<Document> documents
    ) {

        String context = buildContext(documents);

        Message systemMessage =
                systemTemplate.createMessage();

        Message userMessage =
                userTemplate.createMessage(

                        Map.of(
                                "context", context,
                                "question", question
                        )
                );

        return new Prompt(
                List.of(
                        systemMessage,
                        userMessage
                )
        );
    }

    private String buildContext(
            List<Document> documents
    ) {

        return documents.stream()

                .map(Document::getText)

                .collect(
                        Collectors.joining(
                                "\n\n--------------------\n\n"
                        )
                );
    }
}