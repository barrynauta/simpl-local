package eu.simpl.onboarding.notification;

/** One e-mail: recipients are resolved when sending (NOTARY users come from Keycloak). */
public record MailMessage(String subject, String text, String html) {}
