"""Builds the SD tooling v1 /finalized payload (sdJson + properties.resourceAddress) for a simple Application offering."""
import json, os, sys
PID = os.environ.get("PROVIDER_ID", "provider")
acc = {"@context": "http://www.w3.org/ns/odrl.jsonld", "@type": "Set", "profile": "http://www.w3.org/ns/odrl/2/odrl.jsonld",
       "uid": "a5bedff0-e3e3-4806-8c83-9a97002fae4e", "target": "",
       "assigner": {"uid": PID, "role": "http://www.w3.org/ns/odrl/2/assigner"},
       "permission": [{"target": "", "assignee": {"uid": "CONSUMER", "role": "http://www.w3.org/ns/odrl/2/assignee"},
                       "action": ["http://simpl.eu/odrl/actions/search"], "constraint": []}]}
use = {"@context": "http://www.w3.org/ns/odrl.jsonld", "@type": "Set", "profile": "http://www.w3.org/ns/odrl/2/odrl.jsonld",
       "uid": "47b65a0c-d19d-4350-9225-13208ef649ff", "target": "",
       "assigner": {"uid": PID, "role": "http://www.w3.org/ns/odrl/2/assigner"},
       "permission": [{"target": "", "assignee": {"uid": "CONSUMER", "role": "http://www.w3.org/ns/odrl/2/assignee"},
                       "action": ["http://www.w3.org/ns/odrl/2/use"],
                       "constraint": [{"leftOperand": "http://www.w3.org/ns/odrl/2/deletion",
                                       "operator": "http://www.w3.org/ns/odrl/2/eq", "rightOperand": "after_use"}]}]}
def t(c): return {"rdf:type": {"@id": "simpl:" + c}}
sd = {
 "@context": {"dcterms": "http://purl.org/dc/terms/", "dcat": "http://www.w3.org/ns/dcat#", "rdf": "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
              "schema": "https://schema.org/", "simpl": "http://w3id.org/gaia-x/simpl#", "xsd": "http://www.w3.org/2001/XMLSchema#"},
 "@id": "local:did:placeholder",
 "rdf:type": {"@id": "simpl:ApplicationOffering"},
 "simpl:generalServiceProperties": {**t("GeneralServiceProperties"),
    "simpl:name": "Demo application offering", "simpl:description": "A small demo application offering",
    "simpl:inLanguage": "en", "simpl:offeringType": "", "simpl:sharingMethodId": "",
    "simpl:serviceAccessPoint": {"@type": "xsd:anyURI", "@value": "https://demo.example.eu"},
    "dcterms:identifier": "", "schema:version": ""},
 "simpl:applicationProperties": {**t("ApplicationProperties"), "dcterms:type": "web application", "dcat:format": {"@type": "xsd:anyURI", "@value": "https://www.iana.org/assignments/media-types/text/html"}},
 "simpl:assetProperties": t("AssetProperties"),
 "simpl:providerInformation": {**t("ProviderInformation"), "simpl:providedBy": "", "simpl:contact": "demo@example.eu", "simpl:signature": "demo"},
 "simpl:offeringPrice": {**t("OfferingPrice"), "simpl:currency": "EUR", "simpl:price": {"@type": "xsd:decimal", "@value": 0},
                         "simpl:priceType": "free", "simpl:license": {"@type": "xsd:anyURI", "@value": "https://demo.example.eu/license"}},
 "simpl:servicePolicy": {**t("ServicePolicy"), "simpl:access-policy": json.dumps(acc), "simpl:usage-policy": json.dumps(use)},
 "simpl:contractTemplate": {**t("ContractTemplate"), "simpl:contractTemplateDocument": "Contract Template 1",
    "simpl:contractTemplateHashAlg": "x", "simpl:contractTemplateHashValue": "x", "simpl:contractTemplateURL": "x"},
 "simpl:contractClauses": {**t("ContractClauses"),
    "simpl:slaAgreements": {**t("SlaAgreements"), "dcterms:title": "Demo SLA", "simpl:documentName": "SLAAgreement1.pdf",
        "simpl:documentId": "sla-1", "simpl:hashAlgorithm": "SHA-256", "dcterms:source": "http://files.simpl.test/static/pdf/SLAAgreement1.pdf",
        "simpl:slaAgreementsEntry": {**t("SlaAgreementsEntry"), "dcterms:type": "availability", "simpl:target": "availability", "simpl:operator": "gte"}},
    "simpl:licenseAgreement": {**t("LicenseAgreement"), "dcterms:title": "Demo licence", "simpl:documentName": "ContractTemplate1.pdf",
        "simpl:documentId": "lic-1", "simpl:hashAlgorithm": "SHA-256", "dcterms:source": "http://files.simpl.test/static/pdf/ContractTemplate1.pdf"},
    "simpl:billingSchema": {**t("BillingSchema"), "dcterms:title": "Demo billing", "simpl:documentName": "BillingSchema1.pdf",
        "simpl:documentId": "bill-1", "simpl:hashAlgorithm": "SHA-256", "dcterms:source": "http://files.simpl.test/static/pdf/BillingSchema1.pdf",
        "simpl:billingModel": "freemium", "simpl:billingModelDetails": "free of charge",
        "simpl:billingSchedule": "none", "simpl:billingTrigger": "none"}},
}
payload = {"sdJson": sd, "properties": {"resourceAddress": {"templateId": "13", "value": json.dumps(
    {"type": "AppLogic", "assetType": "RD_APP", "subType": "AO_PROCESSING", "jobType": "ProviderHostManually", "callBackNeeded": "false"})}}}
json.dump(payload, sys.stdout, indent=1)
