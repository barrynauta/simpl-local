package eu.simpl.onboarding.service;

import eu.simpl.onboarding.client.KeycloakAdmin;
import eu.simpl.onboarding.client.Notifier;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.OnboardingRequest;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.domain.StatusLabelRepository;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** The e-mail texts of SIMPL-19832 and SIMPL-19833 (D20). Plain text; no content of documents. */
@Component
public class Mails {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneOffset.UTC);

    private final Notifier notifier;
    private final KeycloakAdmin keycloak;
    private final StatusLabelRepository labels;
    private final OnboardingProperties props;
    private final Executor executor;

    public Mails(Notifier notifier, KeycloakAdmin keycloak, StatusLabelRepository labels, OnboardingProperties props,
                 @Qualifier("workerExecutor") Executor executor) {
        this.notifier = notifier;
        this.keycloak = keycloak;
        this.labels = labels;
        this.props = props;
        this.executor = executor;
    }

    /** Links to the UI pages: the applicant's own page or the NOTARY page of the request. */
    private String link(OnboardingRequest r, boolean notary) {
        String base = props.uiBaseUrl() == null ? "" : props.uiBaseUrl();
        return base + (notary ? "/onboarding/administration/onboarding-requests/" : "/onboarding/application/onboarding-requests/")
                + r.id;
    }

    private static String name(OnboardingRequest r) {
        return r.applicantFirstName != null ? r.applicantFirstName
                : r.applicantUsername != null ? r.applicantUsername : "applicant";
    }

    /** Applicant mail on APPROVED, REJECTED and back to IN_PROGRESS (SIMPL-19833 AC1 to AC5). */
    public void statusChanged(OnboardingRequest r) {
        if (r.applicantEmail == null) {
            return;
        }
        String label = labels.findByValue(r.status).map(l -> l.label).orElse(r.status.name());
        String subject = r.organization + " - Onboarding Request " + label;
        String body = "Dear " + name(r) + ",\n\nYour onboarding request for " + r.organization + ", created on "
                + DATE.format(r.createdAt) + " has been updated to " + label + ".\n\n"
                + "To review the request, open the following link: " + link(r, false) + "\n\nThank you\n";
        notifier.send(List.of(r.applicantEmail), subject, body);
    }

    /** Applicant mail when the request is closed for inactivity (SIMPL-19833 AC6). */
    public void expired(OnboardingRequest r) {
        if (r.applicantEmail == null) {
            return;
        }
        String subject = r.organization + " - Onboarding Request Deleted";
        String body = "Dear " + name(r) + ",\n\nYour onboarding request for " + r.organization + ", created on "
                + DATE.format(r.createdAt) + " has been deleted due to inactivity.\n\n"
                + "To start a new onboarding application, open the following link: "
                + (props.uiBaseUrl() == null ? "" : props.uiBaseUrl()) + "/onboarding/application/create-onboarding-request"
                + "\n\nThank you\n";
        notifier.send(List.of(r.applicantEmail), subject, body);
    }

    /** NOTARY mails (SIMPL-19832): ready for review or automatically approved. Looked up after commit. */
    public void notaries(OnboardingRequest r, RequestStatus status) {
        boolean auto = status == RequestStatus.APPROVED;
        String subject = r.organization + " - Onboarding Request " + (auto ? "Automatically Approved" : "Ready for Review");
        String created = DATE.format(r.createdAt);
        String org = r.organization;
        String url = link(r, true);
        Runnable task = () -> {
            for (String email : keycloak.notaryEmails()) {
                String body = "Dear NOTARY,\n\nThe onboarding request for " + org + ", created on " + created
                        + (auto ? " has been automatically approved." : " is ready for review.")
                        + "\n\nTo review the request, open the following link: " + url + "\n\nThank you\n";
                notifier.send(List.of(email), subject, body);
            }
        };
        Runnable wrapped = eu.simpl.onboarding.logging.TraceContext.wrap(task);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.execute(wrapped);
                }
            });
        } else {
            executor.execute(wrapped);
        }
    }
}
