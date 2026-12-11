package eu.europa.ec.simpl.schemamanager.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** D25 recipients and triggers, run on the calling thread. */
class ProviderNotifierTest {

    private final ParticipantDirectory directory = mock(ParticipantDirectory.class);
    private final List<String> sent = new ArrayList<>();
    private final NotificationChannel channel = (recipient, message) -> sent.add(recipient + "|" + message.subject());

    private static Schema schema(SchemaType type, SchemaStatus status) {
        Instant now = Instant.now();
        return new Schema("DataOne", type, type == SchemaType.RESOURCE ? "Data" : null, "t", "d", status, 1, now, now);
    }

    private static SchemaVersion version() {
        return new SchemaVersion("DataOne", SchemaType.RESOURCE, 1, "c", Instant.now(), "urn:g");
    }

    @Test
    void disabledOrSearchSendsNothing() {
        new ProviderNotifier(false, directory, channel, Runnable::run, "f")
                .schemaCreated(schema(SchemaType.RESOURCE, SchemaStatus.PUBLISHED), version());
        new ProviderNotifier(true, directory, channel, Runnable::run, "f")
                .schemaRevoked(schema(SchemaType.SEARCH, SchemaStatus.REVOKED));
        verifyNoInteractions(directory);
        assertThat(sent).isEmpty();
    }

    @Test
    void eachProviderGetsTheMails() {
        when(directory.providerEmails()).thenReturn(List.of("a@example.org", "b@example.org"));
        ProviderNotifier notifier = new ProviderNotifier(true, directory, channel, Runnable::run, "f");
        notifier.schemaCreated(schema(SchemaType.RESOURCE, SchemaStatus.REVOKED), version());
        assertThat(sent)
                .containsExactly(
                        "a@example.org|SIMPL New Schema Published", "b@example.org|SIMPL New Schema Published",
                        "a@example.org|SIMPL Schema Revoked", "b@example.org|SIMPL Schema Revoked");
        sent.clear();
        notifier.versionCreated(schema(SchemaType.RESOURCE, SchemaStatus.PUBLISHED), version());
        assertThat(sent)
                .containsExactly(
                        "a@example.org|SIMPL New Schema Version Published",
                        "b@example.org|SIMPL New Schema Version Published");
    }

    @Test
    void failuresAreContained() {
        when(directory.providerEmails()).thenReturn(List.of("a@example.org", "b@example.org"));
        NotificationChannel failing = mock(NotificationChannel.class);
        doThrow(new IllegalStateException("smtp down")).when(failing).send(any(), any());
        new ProviderNotifier(true, directory, failing, Runnable::run, "f")
                .schemaRevoked(schema(SchemaType.RESOURCE, SchemaStatus.REVOKED));
        verify(failing, times(2)).send(any(), any());

        ParticipantDirectory down = mock(ParticipantDirectory.class);
        when(down.providerEmails()).thenThrow(new IllegalStateException("idp down"));
        NotificationChannel unused = mock(NotificationChannel.class);
        new ProviderNotifier(true, down, unused, Runnable::run, "f")
                .schemaRevoked(schema(SchemaType.RESOURCE, SchemaStatus.REVOKED));
        verify(unused, never()).send(any(), any());

        new ProviderNotifier(
                        true,
                        directory,
                        channel,
                        task -> {
                            throw new java.util.concurrent.RejectedExecutionException("full");
                        },
                        "f")
                .schemaRevoked(schema(SchemaType.RESOURCE, SchemaStatus.REVOKED));
    }
}
