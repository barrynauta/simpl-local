package eu.europa.ec.simpl.schemamanager.notification;

/** Sends one e-mail to one recipient. */
public interface NotificationChannel {

    /**
     * @param recipient e-mail address
     * @param message the e-mail
     * @throws RuntimeException when the message is not accepted
     */
    void send(String recipient, ProviderMessages.Message message);
}
