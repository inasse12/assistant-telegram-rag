package com.example.releves.rag.service;

import com.example.releves.rag.prompt.RagPromptBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    private static final String AUCUN_RELEVE =
            "Je ne dispose d'aucun relevé permettant de répondre à cette question.";

    private static final String AUCUNE_REPONSE =
            "Je ne suis pas en mesure de fournir une réponse à cette question.";

    @Mock
    private ReleveSearchService searchService;

    @Mock
    private RagPromptBuilder promptBuilder;

    @Mock
    private ChatModel chatModel;

    @Mock
    private AggregationService aggregationService;

    private RagService service() {
        return new RagService(searchService, promptBuilder, chatModel,aggregationService);
    }

    @Test
    void repondSansAppelerLeModeleQuandAucunReleveNEstTrouve() {
        when(searchService.search("PDL 99999999999999")).thenReturn(List.of());

        String reponse = service().answer("PDL 99999999999999");

        assertThat(reponse).isEqualTo(AUCUN_RELEVE);
        verifyNoInteractions(chatModel, promptBuilder);
    }

    @Test
    void envoieLaQuestionEtLesRelevesTrouvesAuConstructeurDePrompt() {
        List<Document> documents = List.of(document("Relevé A"), document("Relevé B"));
        when(searchService.search("Quelle consommation ?")).thenReturn(documents);
        Prompt prompt = mock(Prompt.class);
        when(promptBuilder.build("Quelle consommation ?", documents)).thenReturn(prompt);
        ChatResponse reponse = reponseDuModele("711 kWh");
        when(chatModel.call(prompt)).thenReturn(reponse);

        service().answer("Quelle consommation ?");

        verify(promptBuilder).build("Quelle consommation ?", documents);
        verify(chatModel).call(prompt);
    }

    @Test
    void renvoieLaReponseDuModele() {
        List<Document> documents = List.of(document("Relevé A"));
        when(searchService.search("q")).thenReturn(documents);
        Prompt prompt = mock(Prompt.class);
        when(promptBuilder.build("q", documents)).thenReturn(prompt);
        ChatResponse reponse = reponseDuModele("711 kWh, relevé du 23/01/2026");
        when(chatModel.call(prompt)).thenReturn(reponse);

        assertThat(service().answer("q")).isEqualTo("711 kWh, relevé du 23/01/2026");
    }

    @Test
    void renvoieUnMessageDeRepliQuandLeModeleNeRenvoieAucuneReponse() {
        preparerUnAppelAuModele(null);

        assertThat(service().answer("q")).isEqualTo(AUCUNE_REPONSE);
    }

    @Test
    void renvoieUnMessageDeRepliQuandLaReponseNAucunResultat() {
        ChatResponse reponse = mock(ChatResponse.class);
        when(reponse.getResult()).thenReturn(null);
        preparerUnAppelAuModele(reponse);

        assertThat(service().answer("q")).isEqualTo(AUCUNE_REPONSE);
    }

    @Test
    void renvoieUnMessageDeRepliQuandLeResultatNAPasDeMessage() {
        Generation generation = mock(Generation.class);
        when(generation.getOutput()).thenReturn(null);
        ChatResponse reponse = mock(ChatResponse.class);
        when(reponse.getResult()).thenReturn(generation);
        preparerUnAppelAuModele(reponse);

        assertThat(service().answer("q")).isEqualTo(AUCUNE_REPONSE);
    }

    @Test
    void renvoieUnMessageDeRepliQuandLeTexteDuModeleEstNull() {
        preparerUnAppelAuModele(reponseDuModele(null));

        assertThat(service().answer("q")).isEqualTo(AUCUNE_REPONSE);
    }

    @Test
    void renvoieUnMessageDeRepliQuandLeTexteDuModeleEstBlanc() {
        preparerUnAppelAuModele(reponseDuModele("   "));

        assertThat(service().answer("q")).isEqualTo(AUCUNE_REPONSE);
    }

    @Test
    void laisseRemonterLErreurQuandLeModeleEstInjoignable() {
        List<Document> documents = List.of(document("Relevé A"));
        when(searchService.search("q")).thenReturn(documents);
        Prompt prompt = mock(Prompt.class);
        when(promptBuilder.build("q", documents)).thenReturn(prompt);
        when(chatModel.call(prompt)).thenThrow(new IllegalStateException("Ollama arrêté"));

        assertThatThrownBy(() -> service().answer("q"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Ollama arrêté");
    }

    @Test
    void refuseUneQuestionNullOuVideSansRechercherNiAppelerLeModele() {
        assertThatThrownBy(() -> service().answer(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service().answer("  "))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(searchService, chatModel, promptBuilder);
    }

    @Test
    void n_appellePasLeModeleSiLaRechercheEchoue() {
        when(searchService.search("q")).thenThrow(new IllegalStateException("base injoignable"));

        assertThatThrownBy(() -> service().answer("q"))
                .isInstanceOf(IllegalStateException.class);

        verify(chatModel, never()).call(any(Prompt.class));
    }

    private void preparerUnAppelAuModele(ChatResponse reponse) {
        List<Document> documents = List.of(document("Relevé A"));
        when(searchService.search("q")).thenReturn(documents);
        Prompt prompt = mock(Prompt.class);
        when(promptBuilder.build("q", documents)).thenReturn(prompt);
        when(chatModel.call(prompt)).thenReturn(reponse);
    }

    private static ChatResponse reponseDuModele(String texte) {
        AssistantMessage message = mock(AssistantMessage.class);
        when(message.getText()).thenReturn(texte);
        Generation generation = mock(Generation.class);
        when(generation.getOutput()).thenReturn(message);
        ChatResponse reponse = mock(ChatResponse.class);
        when(reponse.getResult()).thenReturn(generation);
        return reponse;
    }

    private static Document document(String texte) {
        return new Document("id", texte, Map.of());
    }
}