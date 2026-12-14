"""Data Offering payload for SD tooling /finalized: the working Application Offering payload of simpl-demo (smoke/make_payload.py) with
rdf:type DataOffering, dataProperties instead of applicationProperties, and a MinIO data address (resource address template 5, MinioS3)."""
import json, os, runpy, sys, io, contextlib
src = os.environ["APP_PAYLOAD_PY"]
buf = io.StringIO()
with contextlib.redirect_stdout(buf):
    runpy.run_path(src, run_name="__main__")
p = json.loads(buf.getvalue())
sd = p["sdJson"]
sd["rdf:type"] = {"@id": "simpl:DataOffering"}
sd.pop("simpl:applicationProperties", None)
sd["simpl:dataProperties"] = {"rdf:type": {"@id": "simpl:DataProperties"}, "simpl:format": "CSV",
                              "simpl:producedBy": {"@type": "xsd:anyURI", "@value": "https://weather.example.eu"}}
g = sd["simpl:generalServiceProperties"]
g["simpl:name"] = "Demo weather data"; g["simpl:description"] = "Daily temperatures of two stations, CSV, data offering test"
p["properties"]["resourceAddress"] = {"templateId": "5", "value": json.dumps(
    {"type": "MinioS3", "bucketName": "provider-bucket", "objectName": "weather.csv", "endpoint": "http://garage.simpl.test:3900"})}
s = json.dumps(p).replace("http://files.simpl.test/", "https://files.prov.simpl.test:8443/")
sys.stdout.write(s)
