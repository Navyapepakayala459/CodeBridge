FROM ubuntu:24.04
RUN apt-get update \
    && apt-get install -y --no-install-recommends gcc g++ libc6-dev openjdk-21-jdk-headless python3 \
    && rm -rf /var/lib/apt/lists/*
COPY sandbox.c /tmp/sandbox.c
RUN gcc -O2 -Wall -Wextra -Werror -o /usr/local/bin/sandbox /tmp/sandbox.c && chmod 700 /usr/local/bin/sandbox
WORKDIR /app
COPY server.py test_runner.py ./
CMD ["python3", "server.py"]
