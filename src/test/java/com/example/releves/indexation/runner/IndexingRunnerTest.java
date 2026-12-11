package com.example.releves.indexation.runner;

import com.example.releves.indexation.service.ReleveIndexingService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IndexingRunnerTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withUserConfiguration(IndexingRunner.class)
                    .withBean(ReleveIndexingService.class,
                            () -> mock(ReleveIndexingService.class));

    @Test
    void lanceUneIndexationQuandOnExecuteLeRunner() throws Exception {
        ReleveIndexingService service = mock(ReleveIndexingService.class);

        new IndexingRunner(service).run();

        verify(service).index();
    }

    @Test
    void laisseRemonterLErreurQuandLIndexationEchoue() throws Exception {
        ReleveIndexingService service = mock(ReleveIndexingService.class);
        when(service.index()).thenThrow(new IllegalStateException("lot en échec"));

        assertThatThrownBy(() -> new IndexingRunner(service).run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("lot en échec");
    }

    @Test
    void necreePasLeRunnerParDefautPourNePasIndexerAChaqueDemarrage() {
        contextRunner.run(context ->
                assertThat(context).doesNotHaveBean(IndexingRunner.class));
    }

    @Test
    void necreePasLeRunnerQuandLIndexationEstDesactivee() {
        contextRunner.withPropertyValues("app.indexation.enabled=false")
                .run(context ->
                        assertThat(context).doesNotHaveBean(IndexingRunner.class));
    }

    @Test
    void creeLeRunnerQuandLIndexationEstActivee() {
        contextRunner.withPropertyValues("app.indexation.enabled=true")
                .run(context ->
                        assertThat(context).hasSingleBean(IndexingRunner.class));
    }
}