#!/bin/bash
# Builds simpl-demo/connector-be:1.1.3-offb31: the published connector-be 1.1.3 with the OFFB-31 membership check (AD-26 b).
# Compiles the three changed classes against the libraries inside the published jar (no Maven, no access to the EDC fork needed)
# and puts them into a copy of that jar. Needs docker, a JDK 21 (javac) and lombok 1.18.36 (LOMBOK=path to the jar).
set -eu
D="$(cd "$(dirname "$0")" && pwd)"
IMG=code.europa.eu:4567/simpl/simpl-open/integration/resource-sharing/resource-sharing-runtime/connector/connector-be:1.1.3
LOMBOK=${LOMBOK:-$HOME/.m2/repository/org/projectlombok/lombok/1.18.36/lombok-1.18.36.jar}
JAVAC=${JAVAC:-javac}
W="$D/.work"; rm -rf "$W"; mkdir -p "$W/x" "$W/out" "$W/stage/BOOT-INF/classes" "$W/img"
cid=$(docker create --platform linux/amd64 "$IMG"); docker cp "$cid:/connector.jar" "$W/img/connector.jar"; docker rm "$cid" >/dev/null
(cd "$W/x" && unzip -q ../img/connector.jar)
CP="$W/x/BOOT-INF/classes:$(find "$W/x/BOOT-INF/lib" -name '*.jar' | grep -v lombok | tr '\n' ':')$LOMBOK"
"$JAVAC" --release 21 -proc:full -processorpath "$LOMBOK" -cp "$CP" -d "$W/out" "$D"/src/*.java
cp -R "$W/out/eu" "$W/stage/BOOT-INF/classes/"
(cd "$W/stage" && zip -q -r ../img/connector.jar BOOT-INF/classes/eu/europa/ec/simpl/iam/service)
cp "$D/Dockerfile" "$W/img/Dockerfile"
docker build -q --platform linux/amd64 -t simpl-demo/connector-be:1.1.3-offb31 "$W/img"
rm -rf "$W"
