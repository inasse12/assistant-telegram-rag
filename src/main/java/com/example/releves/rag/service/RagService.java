package com.example.releves.rag.service;

import com.example.releves.rag.formatter.SourceCitationFormatter;
import com.example.releves.rag.prompt.RagPromptBuilder;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RagService {

    private static final String NO_DOCUMENTS_MESSAGE =
            "Je ne dispose d'aucun relevé permettant "
                    + "de répondre à cette question.";

    private static final String NO_RESPONSE_MESSAGE =
            "Je ne suis pas en mesure de fournir "
                    + "une réponse à cette question.";

    private final ReleveSearchService searchService;

    private final RagPromptBuilder promptBuilder;

    private final ChatModel chatModel;

    private final AggregationService aggregationService;

    public RagService(
            ReleveSearchService searchService,
            RagPromptBuilder promptBuilder,
            ChatModel chatModel,
            AggregationService aggregationService
    ) {

        this.searchService = searchService;
        this.promptBuilder = promptBuilder;
        this.chatModel = chatModel;
        this.aggregationService = aggregationService;
    }

    public String answer(String question) {

        validateQuestion(question);

        Optional<String> exactAnswer =
                aggregationService.answer(question);

        if (exactAnswer.isPresent()) {

            return exactAnswer.get();
        }

        List<Document> documents =
                searchService.search(question);

        if (documents.isEmpty()) {

            return NO_DOCUMENTS_MESSAGE;
        }

        Prompt prompt =
                promptBuilder.build(
                        question,
                        documents
                );

        ChatResponse response =
                chatModel.call(prompt);

        return SourceCitationFormatter.normalize(
                extractAnswer(response),
                documents
        );
    }

    private void validateQuestion(String question) {

        if (question == null || question.isBlank()) {

            throw new IllegalArgumentException(
                    "La question est obligatoire."
            );
        }
    }

    private String extractAnswer(
            ChatResponse response
    ) {

        if (response == null
                || response.getResult() == null
                || response.getResult().getOutput() == null) {

            return NO_RESPONSE_MESSAGE;
        }

        String answer =
                response.getResult()
                        .getOutput()
                        .getText();

        return answer == null || answer.isBlank()
                ? NO_RESPONSE_MESSAGE
                : answer;
    }
}