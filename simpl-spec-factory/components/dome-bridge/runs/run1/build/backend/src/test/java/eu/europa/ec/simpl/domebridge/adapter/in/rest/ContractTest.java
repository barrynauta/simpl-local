package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.yaml.snakeyaml.Yaml;

class ContractTest {

    private static final Path CONTRACT = Path.of("openapi/dome-bridge-v1.yaml");
    private static final Path DECIDED = Path.of("../../input/specs/api/dome-bridge/dome-bridge-v1.yaml");

    @Test
    @DisplayName("INTERFACES.md: the operations of the build are those of the contract")
    @SuppressWarnings("unchecked")
    void operations() throws IOException {
        Map<String, Object> contract = new Yaml().load(Files.readString(CONTRACT));
        var expected = new TreeSet<String>();
        ((Map<String, Map<String, Object>>) contract.get("paths"))
                .forEach((path, item) -> item.forEach((method, value) -> {
                    if (value instanceof Map<?, ?> operation && operation.containsKey("operationId")) {
                        Map<String, Object> body = (Map<String, Object>) operation.get("requestBody");
                        String media = body == null
                                ? null
                                : ((Map<String, Object>) body.get("content"))
                                        .keySet()
                                        .iterator()
                                        .next();
                        expected.add(String.join(
                                " ",
                                operation.get("operationId").toString(),
                                method.toUpperCase(),
                                "/domeBridge/v1" + path,
                                String.valueOf(media)));
                    }
                }));
        var built = Arrays.stream(ApiOperation.values())
                .map(o -> String.join(" ", o.operationId(), o.method().name(), o.path(), String.valueOf(o.body())))
                .collect(Collectors.toCollection(TreeSet::new));
        assertThat(built).isEqualTo(expected).hasSize(19);
    }

    @Test
    @DisplayName("AD-10: every problem type of the contract exists in the build")
    void problemTypes() throws IOException {
        var named = Pattern.compile("urn:problem-type:simpl:domeBridge:[A-Za-z]+")
                .matcher(Files.readString(CONTRACT))
                .results()
                .map(match -> match.group())
                .collect(Collectors.toCollection(TreeSet::new));
        var built = Arrays.stream(ProblemType.values()).map(ProblemType::urn).collect(Collectors.toSet());
        assertThat(built).containsAll(named);
        named.add(ProblemType.METHOD_NOT_ALLOWED.urn());
        assertThat(built).isEqualTo(named);
    }

    @Test
    @DisplayName("D40: the served contract is the decided one, with 400 added on two operations")
    void servedContract() throws IOException {
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.exists(DECIDED));
        String added = "        '400':\n          $ref: '#/components/responses/BadRequest'\n        '401':";
        String served = Files.readString(CONTRACT);
        int read = served.indexOf("operationId: getOffering");
        int withdraw = served.indexOf("operationId: withdrawOffering");
        assertThat(served.indexOf(added, read)).isPositive();
        assertThat(served.indexOf(added, withdraw)).isPositive();
        assertThat(served.length() - Files.readString(DECIDED).length())
                .isEqualTo(2 * (added.length() - "        '401':".length()));
    }

    @ParameterizedTest
    @CsvSource({
        "a@b,true",
        "first.last+tag@energy-space.example,true",
        "a@b.,false",
        "@b.example,false",
        "a@-b.example,false",
        "a b@c.example,false",
        "a@b@c,false"
    })
    @DisplayName("DOME-10/AC5: email addresses")
    void emails(String value, boolean valid) {
        assertThat(TextRules.isEmail(value)).isEqualTo(valid);
    }

    @Test
    @DisplayName("D28, D5: identifiers")
    void identifiers() {
        assertThat(TextRules.isAiServiceId("a".repeat(200))).isTrue();
        assertThat(TextRules.isAiServiceId("a".repeat(201))).isFalse();
        assertThat(TextRules.isAiServiceId("A-1._~")).isTrue();
        assertThat(TextRules.isAiServiceId("a\n")).isFalse();
        assertThat(TextRules.isSecretName("a" + "-".repeat(62))).isTrue();
        assertThat(TextRules.isSecretName("a" + "b".repeat(63))).isFalse();
        assertThat(TextRules.isSecretName("-a")).isFalse();
        assertThat(TextRules.isStorable("\uD83D\uDE00")).isTrue();
        assertThat(TextRules.isStorable("\uD83D")).isFalse();
        assertThat(TextRules.isAbsoluteUri("https://a.example/x")).isTrue();
        assertThat(TextRules.isAbsoluteUri("/x")).isFalse();
    }
}
