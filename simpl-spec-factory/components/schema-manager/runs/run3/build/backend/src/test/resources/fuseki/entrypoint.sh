#!/bin/sh
# Starts Fuseki with one persistent TDB2 dataset /schemas. When FUSEKI_PASSWORD is set, the dataset
# endpoints need HTTP basic authentication; the ping endpoint stays open for the health check.
set -eu
mkdir -p /fuseki/databases/schemas
if [ -n "${FUSEKI_PASSWORD:-}" ]; then
  umask 077
  cat > /tmp/fuseki-config.ttl <<CFG
PREFIX fuseki: <http://jena.apache.org/fuseki#>
PREFIX tdb2:   <http://jena.apache.org/2016/tdb#>
PREFIX rdf:    <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
PREFIX ja:     <http://jena.hpl.hp.com/2005/11/Assembler#>

[] rdf:type fuseki:Server ;
   fuseki:passwd "/tmp/fuseki-passwd" ;
   fuseki:auth "basic" ;
   fuseki:services ( <#service> ) .

<#service> rdf:type fuseki:Service ;
   fuseki:name "schemas" ;
   fuseki:allowedUsers "${FUSEKI_USERNAME:-schema-manager}" ;
   fuseki:endpoint [ fuseki:operation fuseki:query ; fuseki:name "query" ] ;
   fuseki:endpoint [ fuseki:operation fuseki:query ; fuseki:name "sparql" ] ;
   fuseki:endpoint [ fuseki:operation fuseki:update ; fuseki:name "update" ] ;
   fuseki:endpoint [ fuseki:operation fuseki:gsp-rw ; fuseki:name "data" ] ;
   fuseki:endpoint [ fuseki:operation fuseki:query ] ;
   fuseki:endpoint [ fuseki:operation fuseki:update ] ;
   fuseki:dataset <#dataset> .

<#dataset> rdf:type tdb2:DatasetTDB2 ;
   tdb2:location "/fuseki/databases/schemas" .
CFG
  printf '%s: %s\n' "${FUSEKI_USERNAME:-schema-manager}" "${FUSEKI_PASSWORD}" > /tmp/fuseki-passwd
  exec java ${JAVA_OPTS} -jar /opt/fuseki/fuseki-server.jar --ping --port=3030 --config=/tmp/fuseki-config.ttl
fi
exec java ${JAVA_OPTS} -jar /opt/fuseki/fuseki-server.jar --ping --port=3030 --tdb2 --loc=/fuseki/databases/schemas --update /schemas
