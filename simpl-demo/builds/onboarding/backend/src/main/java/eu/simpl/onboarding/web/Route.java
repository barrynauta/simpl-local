package eu.simpl.onboarding.web;

/** One operation of the published contract: method, path pattern, roles and whether it takes a JSON body. */
public record Route(String method, String pattern, String operationId, Access access, boolean hasBody, boolean built) {

    public static final String ATTRIBUTE = Route.class.getName();
}
