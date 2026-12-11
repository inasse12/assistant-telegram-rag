package com.example.releves.telegram.handler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MessageSplitterTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n\n"})
    void renvoieUneListeVideQuandLeTexteEstAbsentOuBlanc(String texte) {
        assertThat(MessageSplitter.split(texte)).isEmpty();
    }

    @Test
    void limiteTelegramVaut4096Caracteres() {
        assertThat(MessageSplitter.TELEGRAM_LIMIT).isEqualTo(4096);
    }

    @Test
    void garde_UnSeulMessageQuandLeTexteEstCourtEtRetireLesEspacesAutour() {
        assertThat(MessageSplitter.split("  Bonjour  ")).containsExactly("Bonjour");
    }

    @Test
    void garde_UnSeulMessageQuandLeTexteFaitExactement4096Caracteres() {
        String texte = "x".repeat(4096);

        assertThat(MessageSplitter.split(texte)).containsExactly(texte);
    }

    @Test
    void decoupeUnTexteDe4097CaracteresEnDeuxMessagesDeMoinsDe4097Caracteres() {
        List<String> parties = MessageSplitter.split("x".repeat(4097));

        assertThat(parties).hasSize(2);
        assertThat(parties).allSatisfy(
                partie -> assertThat(partie.length()).isLessThanOrEqualTo(4096));
        assertThat(String.join("", parties)).hasSize(4097);
    }

    @Test
    void decoupeUneReponseDe5000CaracteresEnPlusieursMessages() {
        List<String> parties = MessageSplitter.split("x".repeat(5000));

        assertThat(parties).hasSizeGreaterThan(1);
        assertThat(parties).allSatisfy(
                partie -> assertThat(partie.length()).isLessThanOrEqualTo(4096));
    }

    @Test
    void decoupeDeRevanceALaFinDUnParagraphe() {
        String texte = "A".repeat(3000) + "\n\n" + "B".repeat(2000);

        assertThat(MessageSplitter.split(texte))
                .containsExactly("A".repeat(3000), "B".repeat(2000));
    }

    @Test
    void decoupeALaFinDUneLigneQuandIlNYAPasDeParagraphe() {
        String texte = "A".repeat(3000) + "\n" + "B".repeat(2000);

        assertThat(MessageSplitter.split(texte))
                .containsExactly("A".repeat(3000), "B".repeat(2000));
    }

    @Test
    void decoupeAUnEspaceQuandIlNYAPasDeSautDeLigne() {
        String texte = "A".repeat(3000) + " " + "B".repeat(2000);

        assertThat(MessageSplitter.split(texte))
                .containsExactly("A".repeat(3000), "B".repeat(2000));
    }

    @Test
    void coupeALaLimiteQuandLeSeparateurEstTropTotDansLeTexte() {
        String texte = "A".repeat(100) + "\n\n" + "B".repeat(5000);

        List<String> parties = MessageSplitter.split(texte);

        assertThat(parties.getFirst()).hasSize(4096);
        assertThat(parties).hasSize(2);
    }

    @Test
    void coupeALaLimiteQuandLeTexteNeContientAucunSeparateur() {
        List<String> parties = MessageSplitter.split("x".repeat(9000));

        assertThat(parties).extracting(String::length).containsExactly(4096, 4096, 808);
    }

    @Test
    void decoupeUnLongTexteDeMotsSansDepasserLaLimite() {
        List<String> parties = MessageSplitter.split("mot ".repeat(3000));

        assertThat(parties).hasSizeGreaterThan(2);
        assertThat(parties).allSatisfy(partie -> {
            assertThat(partie.length()).isLessThanOrEqualTo(4096);
            assertThat(partie).isNotBlank().doesNotStartWith(" ").doesNotEndWith(" ");
        });
    }

    @Test
    void neSepareJamaisUnEmojiEnDeuxMessages() {
        String texte = "aaaa\uD83D\uDE00bbbb";

        List<String> parties = MessageSplitter.split(texte, 5);

        assertThat(parties).containsExactly("aaaa", "\uD83D\uDE00bbb", "b");
        assertThat(String.join("", parties)).isEqualTo(texte);
        assertThat(parties).allSatisfy(partie -> assertThat(
                Character.isLowSurrogate(partie.charAt(0))).isFalse());
    }
}