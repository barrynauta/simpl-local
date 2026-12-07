"""One-off: copies the component schemas of the decided and published contracts into JSON files
under fixtures/contracts, so the suite validates stub answers and SUT answers without the input folder."""
import json, sys, yaml
IN = sys.argv[1]; OUT = sys.argv[2]
FILES = {
    "offboarding": "api/offboarding-be/offboarding-v1.yaml",
    "idp_changes": "api/identity-provider/identityprovider-tier1-v2-offboarding-changes.yaml",
    "idp_published": "reference/published/identityprovider-tier1-v2.yaml",
    "contract_manager": "api/contract-manager/contractmanager-active-contracts-v1.yaml",
    "catalogue": "api/catalogue/catalogue-active-resource-descriptions-v1.yaml",
    "usersroles": "reference/published/usersroles-tier1-v2.yaml",
}
def fix(o):
    if isinstance(o, dict):
        return {k: (v.replace("#/components/schemas/", "#/definitions/") if k == "$ref" else fix(v)) for k, v in o.items()
                if k not in ("example", "examples")}
    if isinstance(o, list):
        return [fix(x) for x in o]
    return o
for name, f in FILES.items():
    d = yaml.safe_load(open(f"{IN}/{f}"))
    d = json.loads(json.dumps(d, default=str))
    json.dump({"definitions": fix(d["components"]["schemas"])}, open(f"{OUT}/{name}.json", "w"), indent=1)
    print(name, len(d["components"]["schemas"]))
