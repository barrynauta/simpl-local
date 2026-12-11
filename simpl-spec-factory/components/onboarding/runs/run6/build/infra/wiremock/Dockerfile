# WireMock with the Ubuntu packages upgraded (Trivy: OS findings fixed in newer packages). Test infrastructure only.
FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
RUN apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/*
