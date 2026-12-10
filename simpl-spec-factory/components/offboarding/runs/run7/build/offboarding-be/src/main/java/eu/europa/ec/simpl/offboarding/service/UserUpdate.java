package eu.europa.ec.simpl.offboarding.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The body of updateUserById: the user as read with enabled false, nothing else changed (M1, OFFB-10/AC11). */
public final class UserUpdate {
    private static final List<String> MEMBERS = List.of("id", "username", "firstName", "lastName", "email", "roles");

    private UserUpdate() {}

    public static Map<String, Object> disabled(Map<String, Object> user) {
        Map<String, Object> update = new LinkedHashMap<>();
        for (String member : MEMBERS) {
            if (user.containsKey(member)) {
                update.put(member, user.get(member));
            }
        }
        update.put("enabled", Boolean.FALSE);
        return update;
    }
}
