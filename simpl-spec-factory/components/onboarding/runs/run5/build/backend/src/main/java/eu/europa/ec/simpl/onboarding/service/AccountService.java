package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.client.KeycloakAdminClient;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.logging.BusinessLog;
import eu.europa.ec.simpl.onboarding.persistence.AccountDeletionEntity;
import eu.europa.ec.simpl.onboarding.persistence.AccountDeletionRepository;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestRepository;
import eu.europa.ec.simpl.onboarding.web.Caller;
import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * DELETE /user (D13, SIMPL-31019, SIMPL-31516): marks the account; a job deletes the non-final requests, then the
 * Keycloak account, and logs applicant_account_deleted. APPROVED and REJECTED requests stay.
 */
@Service
public class AccountService {

    private static final Logger LOG = LoggerFactory.getLogger(AccountService.class);

    private final AccountDeletionRepository deletions;
    private final OnboardingRequestRepository requests;
    private final RequestService requestService;
    private final KeycloakAdminClient keycloak;
    private final BusinessLog businessLog;
    private final TransactionTemplate tx;
    private final Clock clock;

    public AccountService(
            AccountDeletionRepository deletions,
            OnboardingRequestRepository requests,
            RequestService requestService,
            KeycloakAdminClient keycloak,
            BusinessLog businessLog,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.deletions = deletions;
        this.requests = requests;
        this.requestService = requestService;
        this.keycloak = keycloak;
        this.businessLog = businessLog;
        this.tx = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    @Transactional
    public void markForDeletion(Caller caller) {
        if (!deletions.existsById(caller.subject())) {
            deletions.save(new AccountDeletionEntity(caller.subject(), caller.username(), clock.instant()));
        }
    }

    /** One run of the account deletion job. */
    public void processDeletions() {
        List<AccountDeletionEntity> pending = deletions.findAll();
        for (AccountDeletionEntity marker : pending) {
            String applicantId = marker.getApplicantId();
            try {
                tx.executeWithoutResult(status -> {
                    List<OnboardingRequestEntity> open = requests.findByApplicantIdAndStatusIn(
                            applicantId,
                            EnumSet.of(RequestStatus.IN_PROGRESS, RequestStatus.EVALUATING, RequestStatus.IN_REVIEW));
                    for (OnboardingRequestEntity r : open) {
                        requestService.remove(r, BusinessLog.Actor.SYSTEM);
                    }
                });
                keycloak.deleteApplicant(applicantId);
                tx.executeWithoutResult(status -> deletions.deleteById(applicantId));
                businessLog.accountDeleted(applicantId);
            } catch (RuntimeException e) {
                LOG.warn("Account deletion of {} failed, retried on the next run: {}", applicantId, e.getMessage());
            }
        }
    }
}
