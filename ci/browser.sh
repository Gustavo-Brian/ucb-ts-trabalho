#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../gerenciador-funcionarios"
: "${DB_USER:?}" "${DB_PASSWORD:?}" "${JWT_SECRET:?}" "${BOOTSTRAP_KEY:?}" "${E2E_PASSWORD:?}"
[[ ${DB_NAME:-} =~ ^staff_ui[0-9_]*$ ]] || { echo 'Use an empty staff_ui test database.' >&2; exit 1; }
python - <<'PY'
import socket
for port in (3000, 19132):
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", port))
PY

java -jar backend/target/gerenciadorfuncionarios-0.0.1-SNAPSHOT.jar >backend/target/browser.log 2>&1 &
backend=$!
cd frontend/frontend
node node_modules/vite/bin/vite.js preview &
frontend=$!
trap 'kill "$frontend" "$backend" 2>/dev/null || true; wait || true' EXIT

python - <<'PY'
import time
from urllib.request import urlopen
for _ in range(90):
    try:
        with urlopen("http://127.0.0.1:19132/auth/csrf", timeout=1) as backend:
            if backend.status == 200:
                with urlopen("http://127.0.0.1:3000/", timeout=1) as frontend:
                    if frontend.status == 200:
                        break
    except OSError:
        pass
    time.sleep(1)
else:
    raise SystemExit("Readiness timed out. Inspect the private backend/target/browser.log.")
PY
kill -0 "$frontend" "$backend"
robot --output NONE --log NONE --report NONE robot-tests
