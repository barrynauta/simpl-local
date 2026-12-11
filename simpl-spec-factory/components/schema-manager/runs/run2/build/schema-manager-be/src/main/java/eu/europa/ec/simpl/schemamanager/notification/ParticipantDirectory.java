package eu.europa.ec.simpl.schemamanager.notification;

import java.util.List;

/** Finds the e-mail addresses of the Providers at the time of sending (D25). */
public interface ParticipantDirectory {

    /** @return the distinct contact e-mails of the participants with an enabled provider attribute */
    List<String> providerEmails();
}
