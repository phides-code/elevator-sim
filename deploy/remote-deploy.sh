#!/bin/sh
# Runs on the Lightsail VM via AWS SSM Run Command; the workflow prepends IMAGE=<ref>.
set -eu

: "${IMAGE:?IMAGE must be set}"

docker pull "$IMAGE"
docker rm -f elevator-sim 2>/dev/null || true
docker run -d --name elevator-sim --restart unless-stopped \
--read-only --tmpfs /tmp \
--cap-drop ALL --security-opt no-new-privileges \
--memory 512m --pids-limit 256 \
--log-opt max-size=10m --log-opt max-file=3 \
-p 127.0.0.1:7070:7070 "$IMAGE"

for _ in 1 2 3 4 5 6 7 8 9 10; do
    if curl -fsS http://127.0.0.1:7070/health >/dev/null 2>&1; then
        docker image prune -af
        echo "Deployed $IMAGE"
        exit 0
    fi
    sleep 1
done

echo "Health check failed; container logs:" >&2
docker logs elevator-sim >&2 || true
exit 1
