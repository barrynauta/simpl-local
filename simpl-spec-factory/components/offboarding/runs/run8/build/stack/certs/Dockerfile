FROM python:3.13-alpine@sha256:b47659d21a60135f52f162f9a9234784dcef99bdbaf6cd57c8486bfd0eddb29d
RUN apk add --no-cache openssl=3.5.4-r0 || apk add --no-cache openssl
RUN rm -rf /usr/local/lib/python3.13/site-packages/pip /usr/local/lib/python3.13/site-packages/pip-* \
    /usr/local/lib/python3.13/site-packages/setuptools* /usr/local/bin/pip*
COPY generate.py /generate.py
RUN mkdir /out && chown 1000:1000 /out
USER 1000
ENTRYPOINT ["python3", "/generate.py"]
