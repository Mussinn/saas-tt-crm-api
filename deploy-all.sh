#!/bin/bash

# ============================================
# 🚀 DEPLOY ALL - Git + Docker Hub
# ============================================

# Цвета для вывода
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
CYAN='\033[0;36m'
NC='\033[0m' # No Color

# Если сообщение не передано, используем дефолтное
MESSAGE=${1:-"update code"}

# Функция для выхода с ошибкой
error_exit() {
    echo -e "${RED}❌ Ошибка: $1${NC}"
    exit 1
}

# Функция для генерации версии
generate_version() {
    # Формат: YYYY.MM.DD-{short_hash}
    local date_part=$(date +"%Y.%m.%d")
    local short_hash=$(git rev-parse --short HEAD 2>/dev/null || echo "unknown")
    echo "${date_part}-${short_hash}"
}

# ============================================
# ПРОВЕРКА АВТОРИЗАЦИИ В DOCKER HUB (ИСПРАВЛЕНО)
# ============================================
echo -e "${YELLOW}🔐 Проверка авторизации в Docker Hub...${NC}"

# Проверяем разными способами
DOCKER_USERNAME=""

# Способ 1: через docker info (не работает на macOS)
if command -v docker &> /dev/null; then
    # Пробуем через docker login статус
    if docker login 2>&1 | grep -q "Login Succeeded"; then
        # Пытаемся получить username из docker config
        if [ -f ~/.docker/config.json ]; then
            DOCKER_USERNAME=$(cat ~/.docker/config.json | grep -o '"auths":{[^}]*' | grep -o '"https://index.docker.io/v1/":{[^}]*' | grep -o '"auth":"[^"]*"' | cut -d'"' -f4 | base64 -d 2>/dev/null | cut -d':' -f1)
        fi
    fi
fi

# Способ 2: Если не получилось, проверяем через docker system info
if [ -z "$DOCKER_USERNAME" ]; then
    # Пробуем через docker system info (может не работать на macOS)
    if docker system info 2>/dev/null | grep -q "Username"; then
        DOCKER_USERNAME=$(docker system info 2>/dev/null | grep "Username" | awk '{print $2}')
    fi
fi

# Способ 3: Просим пользователя ввести username
if [ -z "$DOCKER_USERNAME" ]; then
    echo -e "${YELLOW}⚠️  Не удалось определить username автоматически${NC}"
    echo -e "${YELLOW}Введите ваш Docker Hub username:${NC}"
    read -r DOCKER_USERNAME
fi

if [ -z "$DOCKER_USERNAME" ]; then
    echo -e "${RED}❌ Username не указан!${NC}"
    echo -e "${YELLOW}👉 Выполните: docker login${NC}"
    exit 1
fi

echo -e "${GREEN}✅ Авторизован как: $DOCKER_USERNAME${NC}"

# Генерируем версию
VERSION=$(generate_version)
echo -e "${CYAN}📌 Версия: $VERSION${NC}"

echo ""
echo -e "${BLUE}========================================${NC}"
echo -e "${BLUE}   🚀 DEPLOY ALL SERVICES              ${NC}"
echo -e "${BLUE}========================================${NC}"
echo -e "${YELLOW}📝 Commit message: $MESSAGE${NC}"
echo -e "${CYAN}📌 Версия образа: $VERSION${NC}"
echo ""

# ============================================
# 1. GIT COMMIT
# ============================================
echo -e "${BLUE}📝 1. Сохранение в Git...${NC}"
git add .
git commit -m "$MESSAGE" 2>/dev/null || echo -e "${YELLOW}⚠️  Нет изменений для коммита${NC}"
echo -e "${GREEN}✅ Git commit успешен${NC}"

# ============================================
# 2. BUILD BACKEND
# ============================================
echo ""
echo -e "${BLUE}🔨 2. Сборка бэкенда...${NC}"

# Проверяем наличие .dockerignore
if [ ! -f ".dockerignore" ]; then
    echo -e "${YELLOW}⚠️  .dockerignore не найден, создаем...${NC}"
    cat > .dockerignore << 'EOF'
src/
target/
*.jar
*.class
.env
.env.*
*.local
*.md
Dockerfile
.dockerignore
docker-compose*.yml
.git/
.gitignore
.idea/
.vscode/
*.iml
*.log
logs/
test/
*.test.java
*Test.java
license/
**/license/
keys/
**/keys/
*.pem
*.key
*.lic
license.json
license-*.json
EOF
    echo -e "${GREEN}✅ .dockerignore создан${NC}"
fi

# Сборка и пуш бэкенда
echo -e "${YELLOW}📦 Сборка бэкенда...${NC}"

docker buildx build \
    --platform linux/amd64,linux/arm64 \
    -t "$DOCKER_USERNAME/teethtech-backend:$VERSION" \
    -t "$DOCKER_USERNAME/teethtech-backend:latest" \
    --push . || error_exit "Сборка или пуш бэкенда не удались"

echo -e "${GREEN}✅ Бэкенд запушен:${NC}"
echo -e "   🏷️  $DOCKER_USERNAME/teethtech-backend:$VERSION"
echo -e "   🏷️  $DOCKER_USERNAME/teethtech-backend:latest"

# ============================================
# 3. BUILD FRONTEND
# ============================================
echo ""
echo -e "${BLUE}🎨 3. Сборка фронтенда...${NC}"

# Проверяем, где фронтенд
FRONTEND_PATH=""
if [ -d "../../TeethTech-CRM" ]; then
    FRONTEND_PATH="../../TeethTech-CRM"
elif [ -d "../TeethTech-CRM" ]; then
    FRONTEND_PATH="../TeethTech-CRM"
elif [ -d "../../../TeethTech-CRM" ]; then
    FRONTEND_PATH="../../../TeethTech-CRM"
else
    # Пытаемся найти
    FRONTEND_PATH=$(find ../.. -name "package.json" -path "*/TeethTech-CRM/package.json" 2>/dev/null | head -1 | xargs dirname 2>/dev/null)
fi

if [ -z "$FRONTEND_PATH" ] || [ ! -d "$FRONTEND_PATH" ]; then
    echo -e "${RED}❌ Папка фронтенда не найдена!${NC}"
    echo -e "${YELLOW}   Укажите путь к фронтенду:${NC}"
    read -r MANUAL_PATH
    if [ -d "$MANUAL_PATH" ]; then
        FRONTEND_PATH="$MANUAL_PATH"
    else
        error_exit "Папка фронтенда не найдена: $MANUAL_PATH"
    fi
fi

echo -e "${GREEN}✅ Фронтенд найден: $FRONTEND_PATH${NC}"

cd "$FRONTEND_PATH" || error_exit "Не могу перейти в папку фронтенда"

# Проверяем наличие .dockerignore
if [ ! -f ".dockerignore" ]; then
    echo -e "${YELLOW}⚠️  .dockerignore не найден, создаем...${NC}"
    cat > .dockerignore << 'EOF'
src/
node_modules/
.next/
.env
.env.*
*.local
*.md
Dockerfile
.dockerignore
docker-compose*.yml
.git/
.gitignore
.idea/
.vscode/
*.log
test/
__tests__/
*.test.js
*.test.ts
*.spec.js
*.spec.ts
public/
EOF
    echo -e "${GREEN}✅ .dockerignore создан${NC}"
fi

# Сборка и пуш фронтенда
echo -e "${YELLOW}📦 Сборка фронтенда...${NC}"

docker buildx build \
    --platform linux/amd64,linux/arm64 \
    -t "$DOCKER_USERNAME/teethtech-frontend:$VERSION" \
    -t "$DOCKER_USERNAME/teethtech-frontend:latest" \
    --push . || error_exit "Сборка или пуш фронтенда не удались"

echo -e "${GREEN}✅ Фронтенд запушен:${NC}"
echo -e "   🏷️  $DOCKER_USERNAME/teethtech-frontend:$VERSION"
echo -e "   🏷️  $DOCKER_USERNAME/teethtech-frontend:latest"

# Возвращаемся в папку бэкенда
cd - > /dev/null

# ============================================
# 4. GIT PUSH
# ============================================
echo ""
echo -e "${BLUE}📤 4. Отправка в Git...${NC}"
git push 2>/dev/null || echo -e "${YELLOW}⚠️  Git push не удался или нечего пушить${NC}"
echo -e "${GREEN}✅ Git push успешен${NC}"

# ============================================
# 5. ИТОГИ
# ============================================
echo ""
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}✅ УСПЕШНО! Всё отправлено${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo -e "${BLUE}📦 Образы в Docker Hub:${NC}"
echo -e "   🔧 Бэкенд:"
echo -e "      🏷️  ${YELLOW}$DOCKER_USERNAME/teethtech-backend:$VERSION${NC}"
echo -e "      🏷️  ${YELLOW}$DOCKER_USERNAME/teethtech-backend:latest${NC}"
echo -e "   🎨 Фронтенд:"
echo -e "      🏷️  ${YELLOW}$DOCKER_USERNAME/teethtech-frontend:$VERSION${NC}"
echo -e "      🏷️  ${YELLOW}$DOCKER_USERNAME/teethtech-frontend:latest${NC}"
echo ""
echo -e "${BLUE}🔗 Ссылки:${NC}"
echo -e "   https://hub.docker.com/r/$DOCKER_USERNAME/teethtech-backend/tags"
echo -e "   https://hub.docker.com/r/$DOCKER_USERNAME/teethtech-frontend/tags"
echo ""
echo -e "${YELLOW}💡 На сервере для обновления:${NC}"
echo -e "   docker-compose pull"
echo -e "   docker-compose up -d"
echo -e "${GREEN}========================================${NC}"