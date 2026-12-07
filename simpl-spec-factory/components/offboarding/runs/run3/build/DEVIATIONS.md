# Deviations

Each line says what differs from the inputs, why, and the effect.

1. **Participants subnet 198.18.3.0/24.** The build profile names 198.18.0.0/24. That range and 198.18.2.0/24 were already taken by other networks on this host. The address policy tests use the actual subnet. No effect on behaviour.
2. **E114 over OFFB-2/AC5.** OFFB-2/AC5 reads IATTR_M only from realm roles. E114 also accepts it from resource_access.offboarding-be. Decisions win, so both places are accepted.
3. **simpl-http-client not available.** The catalogue library could not be downloaded. Agent calls use Apache HttpClient 5 behind `SimplHttpClientAdapter`, named after the library, so a swap stays local.
4. **WireMock extension on Java 11 API.** The stateful stub (participants and credentials remember their state) is a WireMock extension, built in the stubs image. It is test infrastructure only.
5. **Correlation header to agents.** D127 asks to send the correlation id on every outbound call. AD-18 lists only the agent API headers. We follow D127 and send it to agents too.
6. **Malformed URLs.** Tomcat answers a URL with a bad escape (for example `%ZZ`) with its own 400 text/html page, before the application sees it. It is a 4xx, not a 5xx, but it is not in the problem format.
7. **No UI end-to-end browser tests.** The UI has 106 vitest tests (one per problem type) but no Playwright run against the stack. The stack flows are covered by smoke.sh and e2e/probe.py on the API.
8. **Static analysis and complexity not measured.** No SonarQube or similar ran. PIT ran on the domain package only (91.5%).
9. **Agents stub on the stubs image.** The agents service uses the patched stubs image with the plain WireMock entrypoint, to drop third-party scan findings. Same WireMock version.
10. **Kafka 4.0.2 instead of 4.0.0.** Patch release in the same line, for scan findings.
11. **Credential texts in the UI.** The credential action labels are literal in the UI. They are not in the TEXTS catalogue.
