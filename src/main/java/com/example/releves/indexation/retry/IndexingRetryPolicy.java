package com.example.releves.indexation.retry;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.client.ResourceAccessException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.sql.SQLTransientException;
import java.util.function.Supplier;

@Component
public class IndexingRetryPolicy {

    private static final Logger log =
            LoggerFactory.getLogger(IndexingRetryPolicy.class);

    private static final int MAX_ATTEMPTS = 4;
    private static final long INITIAL_DELAY_MS = 2000;

    public <T> T execute(
            Supplier<T> operation,
            long batchNumber
    ) {

        long delay = INITIAL_DELAY_MS;

        for (int attempt = 1;
             attempt <= MAX_ATTEMPTS;
             attempt++) {

            try {
                return operation.get();

            } catch (RuntimeException exception) {

                if (!isRetryable(exception)
                        || attempt == MAX_ATTEMPTS) {

                    throw exception;
                }

                log.warn(
                        "Lot {} : tentative {}/{} échouée. "
                                + "Nouvelle tentative dans {} ms.",
                        batchNumber,
                        attempt,
                        MAX_ATTEMPTS,
                        delay
                );

                waitBeforeRetry(delay);

                delay *= 2;
            }
        }

        throw new IllegalStateException(
                "Nombre de tentatives épuisé."
        );
    }

    private boolean isRetryable(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof TransientDataAccessException
                    || cause instanceof DataAccessResourceFailureException
                    || cause instanceof CannotCreateTransactionException
                    || cause instanceof ResourceAccessException
                    || cause instanceof SQLTransientException
                    || cause instanceof ConnectException
                    || cause instanceof SocketTimeoutException) {

                return true;
            }

            if (cause.getCause() == cause) {
                break;
            }

            cause = cause.getCause();
        }

        return false;
    }

    protected void waitBeforeRetry(long delayMillis) {

        try {
            Thread.sleep(delayMillis);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Indexation interrompue pendant le retry.",
                    exception
            );
        }
    }
}