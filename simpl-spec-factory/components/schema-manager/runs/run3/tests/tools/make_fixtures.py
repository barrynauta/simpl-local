"""Derive the fixture variants from fixtures/resource-valid.ttl.

Run once after editing resource-valid.ttl:  python3 tools/make_fixtures.py
Each variant breaks exactly one rule of D19, D20, D22 or D23, so the check that
fails first is known (D22 order: file, syntax, semantic, SHACL/default properties).
"""
import pathlib

FX = pathlib.Path(__file__).resolve().parent.parent / "fixtures"
valid = (FX / "resource-valid.ttl").read_text()
body = valid.split("\n@prefix", 1)
header_comment, rest = body[0], "@prefix" + body[1]


def write(name, text, note):
    (FX / name).write_text(f"# {note}\n" + text)


def drop_lines(text, needle):
    out = [ln for ln in text.splitlines() if needle not in ln]
    return "\n".join(out) + "\n"


# D19 (3): the edcConnector link is missing from the offering shape.
t = rest.replace(
    " ,\n                [ sh:path simpl:edcConnector ; sh:node simpl:EdcConnectorShape ; sh:minCount 1 ; sh:maxCount 1 ] .",
    " .",
)
assert t != rest
write("resource-missing-link.ttl", t, "D19 (3): offering shape without the edcConnector link. Expect 400 'Default Properties Error: '.")

# D19 (3), SIMPL-26105: the UUID default property dcterms:identifier is missing.
write("resource-missing-identifier.ttl", drop_lines(rest, "sh:path dcterms:identifier"),
      "SIMPL-26105: no dcterms:identifier (UUID) property. Expect 400 'Default Properties Error: '.")

# D19 (3), SIMPL-26105: the Version default property schema:version is missing.
write("resource-missing-version.ttl", drop_lines(rest, "sh:path schema:version"),
      "SIMPL-26105: no schema:version property. Expect 400 'Default Properties Error: '.")

# D19 (1): a required prefix is not declared.
write("resource-missing-prefix.ttl", drop_lines(rest, "@prefix gax-validation:"),
      "D19 (1): the gax-validation prefix is not declared. Expect 400 'Default Properties Error: '.")

# D19 (2): valid SHACL, but no offering shape.
t = rest.replace("simpl:@@Kind@@OfferingShape a sh:NodeShape ;\n    sh:targetClass simpl:@@Kind@@Offering ;",
                 "simpl:@@Kind@@CatalogueEntryShape a sh:NodeShape ;\n    sh:targetClass simpl:@@Kind@@CatalogueEntry ;")
assert t != rest
write("resource-no-offering-shape.ttl", t, "D19 (2): no DataOfferingShape, ApplicationOfferingShape or InfrastructureOfferingShape. Expect 400 'Default Properties Error: '.")

# D23: a term of an internal vocabulary namespace the registry does not know.
sem = rest.replace("@prefix schema: <http://schema.org/> .",
                   "@prefix schema: <http://schema.org/> .\n@prefix iv: <@@INTERNAL_BASE@@UnknownVocabulary@@TOKEN@@#> .")
sem += ("\nsimpl:InternalTermShape a sh:NodeShape ;\n    sh:targetClass simpl:GeneralServiceProperties ;\n"
        "    sh:property [ sh:path iv:unknownTerm ; sh:datatype xsd:string ] .\n")
write("resource-semantic-error.ttl", sem,
      "D23: uses an internal vocabulary namespace the registry stub does not know. Expect 400 'Semantic Validation Error: ' with issue localReferenceUnavailable.")

# D22 order: semantic error and missing default property together; the semantic stage runs first.
both = sem.replace(
    " ,\n                [ sh:path simpl:edcConnector ; sh:node simpl:EdcConnectorShape ; sh:minCount 1 ; sh:maxCount 1 ] .",
    " .",
)
assert both != sem
write("resource-semantic-and-default-error.ttl", both,
      "D22 order: unknown internal term and no edcConnector link. Expect 400 'Semantic Validation Error: '.")

# D23: a term of an external namespace: a warning, never an error.
ext = rest.replace("@prefix schema: <http://schema.org/> .",
                   "@prefix schema: <http://schema.org/> .\n@prefix ext: <@@EXTERNAL_BASE@@@@TOKEN@@/> .")
ext += ("\nsimpl:ExternalTermShape a sh:NodeShape ;\n    sh:targetClass simpl:GeneralServiceProperties ;\n"
        "    sh:property [ sh:path ext:externalProperty ; sh:datatype xsd:string ] .\n")
write("resource-external-warning.ttl", ext,
      "D23: uses an external namespace. Expect 201 with validationWarnings code externalReferenceSkipped.")

print("fixtures written to", FX)
