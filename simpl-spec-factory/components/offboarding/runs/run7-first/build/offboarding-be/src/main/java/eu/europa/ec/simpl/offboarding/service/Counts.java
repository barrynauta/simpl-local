package eu.europa.ec.simpl.offboarding.service;

import java.util.ArrayList;
import java.util.List;

/** The exact counts of an attempt (decision 8). */
public class Counts {
    int revokedCredentials;
    int failedRevocations;
    final List<String> disabledUserIds = new ArrayList<>();
    int failedAccounts;
    boolean accountsUnread;

    public int revokedCredentials() {
        return revokedCredentials;
    }

    public int failedRevocations() {
        return failedRevocations;
    }

    public List<String> disabledUserIds() {
        return List.copyOf(disabledUserIds);
    }

    public int failedAccounts() {
        return failedAccounts;
    }
}
