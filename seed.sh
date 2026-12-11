#!/bin/sh

set -eu

if [ -f /app/quiz.jar ]; then
    exec java -XX:MaxRAMPercentage=75 -Dapp.seed-on-startup=true -jar /app/quiz.jar
fi

echo "seed.sh is the Docker container entrypoint. Use docker.sh to build and start the container." >&2
exit 1
