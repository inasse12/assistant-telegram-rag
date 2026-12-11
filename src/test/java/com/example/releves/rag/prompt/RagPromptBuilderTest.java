package com.example.releves.rag.prompt;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RagPromptBuilderTest {

    private final RagPromptBuilder builder = new RagPromptBuilder(
            ressource("Tu es un assistant. Réponds en français."),
            ressource("Contexte : {context} Question : {question}"));

    @Test
    void construitUnMessageSystemPuisUnMessageUtilisateur() {
        Prompt prompt = builder.build("Quelle consommation ?",
                List.of(document("Relevé A")));

        List<Message> messages = prompt.getInstructions();

        assertThat(messages).hasSize(2);
        assertThat(messages.get(0)).isInstanceOf(SystemMessage.class);
        assertThat(messages.get(0).getText()).contains("Réponds en français");
        assertThat(messages.get(1)).isInstanceOf(UserMessage.class);
    }

    @Test
    void placeLaQuestionEtLesReleveTrouvesDansLeMessageUtilisateur() {
        Prompt prompt = builder.build("Quelle consommation ?",
                List.of(document("Relevé A : 711 kWh"), document("Relevé B : 758 kWh")));

        String message = prompt.getInstructions().get(1).getText();

        assertThat(message)
                .contains("Question : Quelle consommation ?")
                .contains("Relevé A : 711 kWh")
                .contains("Relevé B : 758 kWh");
    }

    @Test
    void separeLesReleveParUneLigneDeTirets() {
        Prompt prompt = builder.build("q", List.of(document("A"), document("B")));

        assertThat(prompt.getInstructions().get(1).getText().replace("\r\n", "\n"))
                .contains("A\n\n--------------------\n\nB");
    }

    @Test
    void laisseLeContexteVideQuandAucunDocumentNEstFourni() {
        Prompt prompt = builder.build("q", List.of());

        assertThat(prompt.getInstructions().get(1).getText())
                .contains("Contexte :  Question : q");
    }

    @Test
    void remplaceToutesLesVariablesAvecLesVraisModelesDeLApplication() {
        RagPromptBuilder reel = new RagPromptBuilder(
                new ClassPathResource("templates/rag-system.st"),
                new ClassPathResource("templates/rag-user.st"));

        Prompt prompt = reel.build("Quelle consommation ?",
                List.of(document("Relevé du PDL 01016455098396")));

        assertThat(prompt.getInstructions().get(0).getText())
                .contains("français")
                .contains("PDL");
        assertThat(prompt.getInstructions().get(1).getText())
                .contains("Quelle consommation ?")
                .contains("Relevé du PDL 01016455098396")
                .doesNotContain("{context}")
                .doesNotContain("{question}");
    }

    private static ByteArrayResource ressource(String texte) {
        return new ByteArrayResource(texte.getBytes(StandardCharsets.UTF_8));
    }

    private static Document document(String texte) {
        return new Document("id", texte, Map.of());
    }
}