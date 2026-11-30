#!/bin/bash
# 앱 실행 전에 Ollama·Docker를 켜고, 앱이 종료되면 자동으로 정리하는 스크립트
# 지원 OS: macOS, Linux(Docker Desktop / Docker Engine), Windows(Git Bash), WSL
# 처음 한 번: chmod +x start-docker.sh

# 프로젝트 이름(settings.gradle의 rootProject.name, 없으면 폴더명)으로 파일을 구분
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT=$(sed -n "s/^rootProject\.name *= *['\"]\([^'\"]*\)['\"].*/\1/p" "$SCRIPT_DIR/settings.gradle" 2>/dev/null)
[ -n "$PROJECT" ] || PROJECT=$(basename "$SCRIPT_DIR")

# 메인 클래스(@SpringBootApplication)를 찾아서 앱 실행 감지에 사용 (예: com.todo.TodoApplication)
MAIN_FILE=$(grep -rl "@SpringBootApplication" "$SCRIPT_DIR/src/main/java" 2>/dev/null | head -1)
if [ -z "$MAIN_FILE" ]; then
    echo "@SpringBootApplication 클래스를 찾을 수 없음"
    exit 1
fi
MAIN_CLASS="$(sed -n 's/^package \(.*\);/\1/p' "$MAIN_FILE" | tr -d '\r').$(basename "$MAIN_FILE" .java)"
APP_ESCAPED="${MAIN_CLASS//./\\.}"
APP="[${APP_ESCAPED:0:1}]${APP_ESCAPED:1}"

WATCH_PID_FILE=/tmp/$PROJECT-docker-watch.pid
WATCH_LOG=/tmp/$PROJECT-docker-watch.log
STOPPING_FILE=/tmp/$PROJECT-docker-stopping
OLLAMA_PID_FILE=/tmp/$PROJECT-ollama.pid
OLLAMA_LOG=/tmp/$PROJECT-ollama.log

# ───────────────────────── OS 판별 ─────────────────────────
case "$(uname -s)" in
    Darwin) OS=mac ;;
    Linux)
        if grep -qi microsoft /proc/version 2>/dev/null; then OS=wsl; else OS=linux; fi ;;
    MINGW*|MSYS*|CYGWIN*) OS=windows ;;
    *) OS=unknown ;;
esac

# Docker 종류: desktop(Docker Desktop 앱) / engine(리눅스 시스템 서비스)
DOCKER_MODE=desktop
if [ "$OS" = linux ] && ! systemctl --user cat docker-desktop.service > /dev/null 2>&1; then
    DOCKER_MODE=engine
fi

# Ollama 실행 파일 (IDE에서 실행하면 PATH가 짧을 수 있어서 OS별 기본 설치 경로로 대비)
case "$OS" in
    mac)     OLLAMA_DEFAULT=/opt/homebrew/bin/ollama ;;
    windows) OLLAMA_DEFAULT="$(cygpath "${LOCALAPPDATA:-C:/}" 2>/dev/null)/Programs/Ollama/ollama.exe" ;;
    *)       OLLAMA_DEFAULT=/usr/local/bin/ollama ;;
esac
OLLAMA_BIN=$(command -v ollama || echo "$OLLAMA_DEFAULT")

# ───────────────────────── OS별 동작 ─────────────────────────
WIN_DOCKER_EXE='C:\Program Files\Docker\Docker\Docker Desktop.exe'

# Docker 설치 여부
docker_installed() {
    command -v docker > /dev/null 2>&1 || return 1
    case "$OS" in
        mac) osascript -e 'id of application "Docker"' > /dev/null 2>&1 ;;
        *)   return 0 ;;
    esac
}

# Docker 앱(백엔드)이 떠 있는지 (엔진 응답 여부는 docker info로 따로 확인)
docker_app_running() {
    case "$OS" in
        mac|linux|wsl)
            if [ "$DOCKER_MODE" = engine ]; then
                systemctl is-active --quiet docker
            elif [ "$OS" = wsl ]; then
                tasklist.exe 2>/dev/null | grep -qi "com.docker.backend"
            else
                pgrep com.docker.backend > /dev/null
            fi ;;
        windows) tasklist //FI "IMAGENAME eq com.docker.backend.exe" 2>/dev/null | grep -qi "com.docker.backend" ;;
    esac
}

# Docker 켜기
docker_start() {
    case "$OS" in
        mac) open -a Docker ;;
        linux)
            if [ "$DOCKER_MODE" = desktop ]; then
                systemctl --user start docker-desktop
            else
                # 비밀번호 없이 가능할 때만 시도, 안 되면 안내
                sudo -n systemctl start docker 2>/dev/null \
                    || echo "Docker 서비스를 켤 권한이 없음 → sudo systemctl start docker 를 직접 실행하세요"
            fi ;;
        windows) cmd //c start "" "$WIN_DOCKER_EXE" ;;
        wsl)     cmd.exe /c start "" "$WIN_DOCKER_EXE" 2>/dev/null ;;
    esac
}

# Docker 재시작 (앱은 떠 있는데 엔진이 응답하지 않을 때)
docker_restart() {
    docker desktop restart > /dev/null 2>&1 && return
    [ "$OS" = linux ] && [ "$DOCKER_MODE" = desktop ] && systemctl --user restart docker-desktop
}

# Docker 끄기 1회 시도
docker_stop_once() {
    docker desktop stop >> "$WATCH_LOG" 2>&1 && return
    case "$OS" in
        mac)     osascript -e 'quit app "Docker"' >> "$WATCH_LOG" 2>&1 ;;
        linux)   systemctl --user stop docker-desktop >> "$WATCH_LOG" 2>&1 ;;
        windows) taskkill //IM "Docker Desktop.exe" //F >> "$WATCH_LOG" 2>&1 ;;
        wsl)     taskkill.exe /IM "Docker Desktop.exe" /F >> "$WATCH_LOG" 2>&1 ;;
    esac
}

# 우리 앱(java 메인 클래스)이 실행 중이면 pid 출력
app_pid() {
    case "$OS" in
        windows)
            powershell.exe -NoProfile -Command \
                "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { \$_.CommandLine -match '$APP' } | Select-Object -First 1 -ExpandProperty ProcessId" \
                2>/dev/null | tr -d '\r' | grep -E '^[0-9]+$' ;;
        *) pgrep -f "$APP" | head -1 ;;
    esac
}

app_running() {
    [ -n "$(app_pid)" ]
}

# 이전 감시 프로세스가 이 스크립트인지 확인
is_old_watcher() {
    case "$OS" in
        windows) kill -0 "$1" 2>/dev/null ;;
        *) ps -p "$1" -o command= 2>/dev/null | grep -q start-docker ;;
    esac
}

install_hint_docker() {
    case "$OS" in
        linux) echo "https://docs.docker.com/engine/install/" ;;
        *)     echo "https://www.docker.com/products/docker-desktop/" ;;
    esac
}

install_hint_ollama() {
    case "$OS" in
        mac)   echo "brew install ollama" ;;
        linux) echo "curl -fsSL https://ollama.com/install.sh | sh" ;;
        *)     echo "https://ollama.com/download" ;;
    esac
}

# ───────────────────────── 준비물 확인 ─────────────────────────
# 없으면 무엇을 해야 하는지 알려주고 중단
check_requirements() {
    local missing=0

    if [ "$OS" = unknown ]; then
        echo "[준비 필요] 지원하지 않는 OS입니다 ($(uname -s)). Docker와 Ollama를 직접 켠 뒤 ./gradlew bootRun -x startDocker 로 실행하세요."
        exit 1
    fi

    if ! docker_installed; then
        echo "[준비 필요] Docker가 설치되어 있지 않습니다 → $(install_hint_docker)"
        missing=1
    fi

    # Ollama는 이미 실행 중이면(서비스/트레이 앱 등) 설치 경로를 못 찾아도 통과
    if [ ! -x "$OLLAMA_BIN" ] && ! curl -s http://localhost:11434 > /dev/null 2>&1; then
        echo "[준비 필요] Ollama가 설치되어 있지 않습니다 → $(install_hint_ollama)"
        missing=1
    fi

    local env_file="$SCRIPT_DIR/.env"
    if [ ! -f "$env_file" ]; then
        echo "[준비 필요] .env 파일이 없습니다 → cp .env.example .env 후 값을 채우세요"
        missing=1
    else
        local key
        for key in DB_ROOT_PASSWORD DB_NAME DB_USER DB_PASSWORD JWT_SECRET ANTHROPIC_API_KEY; do
            if ! grep -qE "^${key}=[^[:space:]]+" "$env_file"; then
                echo "[준비 필요] .env의 ${key} 값이 비어 있습니다"
                missing=1
            fi
        done
    fi

    if [ $missing -ne 0 ]; then
        echo "위 항목을 준비한 뒤 다시 실행하세요."
        exit 1
    fi
}

check_requirements

# ───────────────────────── 공통 로직 ─────────────────────────
log() {
    echo "[$(date '+%F %T')] $1" >> "$WATCH_LOG"
}

start_ollama() {
    if curl -s http://localhost:11434 > /dev/null 2>&1; then
        echo "올라마 이미 실행 중"
        return
    fi
    nohup "$OLLAMA_BIN" serve >> "$OLLAMA_LOG" 2>&1 < /dev/null &
    echo $! > "$OLLAMA_PID_FILE"
    echo "올라마 실행 (pid $!), 응답 대기 중..."
    for i in $(seq 1 15); do
        curl -s http://localhost:11434 > /dev/null 2>&1 && { echo "올라마 준비 완료"; return; }
        sleep 1
    done
    echo "올라마가 15초 안에 응답하지 않음 (로그: $OLLAMA_LOG)"
}

# 이 스크립트가 직접 켠 Ollama만 끔
stop_ollama() {
    [ -f "$OLLAMA_PID_FILE" ] || return
    kill "$(cat "$OLLAMA_PID_FILE")" 2>/dev/null && log "올라마 종료 완료"
    rm -f "$OLLAMA_PID_FILE"
}

stop_docker() {
    stop_ollama
    if [ "$DOCKER_MODE" = engine ]; then
        log "Docker Engine은 시스템 서비스라 종료하지 않음"
        return
    fi
    for i in 1 2 3 4 5 6 7 8 9 10; do
        docker_app_running && break
        sleep 1
    done
    local start=$SECONDS
    while docker_app_running && [ $((SECONDS - start)) -lt 90 ]; do
        touch "$STOPPING_FILE"
        docker_stop_once
        sleep 3
    done
    if docker_app_running; then
        log "도커 종료 실패 (90초 초과)"
    else
        log "도커 종료 완료"
    fi
    rm -f "$STOPPING_FILE"
}

watch_app() {
    trap '' HUP INT TERM
    log "감시 시작 (OS: $OS, Docker: $DOCKER_MODE)"
    while kill -0 "$MAIN_PID" 2>/dev/null && [ ! -f "$READY_FILE" ]; do
        sleep 1
    done
    if [ ! -f "$READY_FILE" ]; then
        log "도커 준비 전에 중단됨, 도커 종료"
        stop_docker
        exit 0
    fi
    rm -f "$READY_FILE"
    log "도커 준비 완료, 앱 대기"
    SECONDS=0
    until app_running; do
        if [ $SECONDS -ge 30 ]; then
            log "30초 동안 앱이 안 떠서 도커 종료"
            stop_docker
            exit 0
        fi
        sleep 1
    done
    log "앱 실행 감지: $MAIN_CLASS (pid $(app_pid))"
    while app_running; do
        sleep 2
    done
    log "앱 종료 감지, 도커 종료"
    stop_docker
}

if [ -f "$WATCH_PID_FILE" ]; then
    old_pid=$(cat "$WATCH_PID_FILE")
    if is_old_watcher "$old_pid"; then
        kill -9 "$old_pid" 2>/dev/null
        log "이전 감시 종료 (pid $old_pid)"
    fi
    rm -f "$WATCH_PID_FILE"
fi

MAIN_PID=$$
READY_FILE=/tmp/$PROJECT-docker-ready.$MAIN_PID
find /tmp/ -maxdepth 1 -name "$PROJECT-docker-ready.*" -delete 2>/dev/null

( watch_app > /dev/null 2>&1 < /dev/null & echo $! > "$WATCH_PID_FILE" )

if [ -f "$STOPPING_FILE" ]; then
    echo "이전 도커 종료가 진행 중, 끝날 때까지 대기..."
    SECONDS=0
    while docker_app_running && [ $SECONDS -lt 30 ]; do
        sleep 1
    done
    rm -f "$STOPPING_FILE"
fi

start_ollama
echo "도커 엔진 실행 대기 중... (OS: $OS, Docker: $DOCKER_MODE)"

for attempt in 1 2 3; do
    if [ $attempt -eq 1 ]; then
        docker info > /dev/null 2>&1 || docker_start
    elif ! docker_app_running; then
        echo "도커 앱이 실행되지 않음, 다시 실행합니다..."
        docker_start
    else
        echo "도커 엔진 응답 없음, 재시작합니다..."
        docker_restart
    fi

    if [ $attempt -lt 3 ]; then label="재시도까지"; else label="종료까지"; fi

    SECONDS=0
    while [ $SECONDS -lt 30 ]; do
        if docker info > /dev/null 2>&1; then
            printf "\n"
            touch "$READY_FILE"
            echo "도커 실행 완료! 스프링 부트를 시작합니다."
            exit 0
        fi
        elapsed=$SECONDS
        filled=$((elapsed / 2))
        bar=$(printf "%${filled}s" "" | tr ' ' '*')$(printf "%$((15 - filled))s" "" | tr ' ' '-')
        printf "\r%s [%s] %02d초..." "$label" "$bar" $((30 - elapsed))
        sleep 1
    done
    printf "\r%s [***************] 00초...\n" "$label"
    echo "${attempt}번째 시도 실패"
done

echo "도커 실행 실패 (3번 시도)"
exit 1
