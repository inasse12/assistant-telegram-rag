package com.example.releves.rag.service;

import com.example.releves.rag.prompt.RagPromptBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ChatModel;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagServiceAgregationTest {

    private static final String QUESTION =
            "Quelle est la consommation totale des compteurs de Lyon en 2025 ?";

    @Mock
    private ReleveSearchService searchService;

    @Mock
    private RagPromptBuilder promptBuilder;

    @Mock
    private ChatModel chatModel;

    @Mock
    private AggregationService aggregationService;

    @Test
    void renvoieLeResultatSqlSansRechercheNiModele() {
        when(aggregationService.answer(QUESTION))
                .thenReturn(Optional.of("La consommation totale est de 1 381 288 kWh."));

        RagService service = new RagService(
                searchService, promptBuilder, chatModel, aggregationService);

        assertThat(service.answer(QUESTION))
                .isEqualTo("La consommation totale est de 1 381 288 kWh.");
        verifyNoInteractions(searchService, promptBuilder, chatModel);
    }
}