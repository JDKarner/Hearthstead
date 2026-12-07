FROM node:22-bookworm-slim

ENV NODE_ENV=production \
    DATA_DIR=/data \
    SYNC_PORT=3480 \
    ADMIN_PORT=3481 \
    PUID=99 \
    PGID=100 \
    TZ=America/Denver

# Install gosu for clean Unraid PUID/PGID privilege dropping + tzdata for America/Denver
RUN apt-get update \
    && apt-get install -y --no-install-recommends gosu tzdata ca-certificates \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY package.json ./
COPY src ./src
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh

RUN chmod +x /usr/local/bin/docker-entrypoint.sh \
    && mkdir -p /data

VOLUME ["/data"]

# 3480 = Public Sync API (reverse-proxy externally via HTTPS)
# 3481 = Private LAN-Only Admin WebUI (NEVER expose externally)
EXPOSE 3480 3481

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD node -e "fetch('http://127.0.0.1:' + (process.env.SYNC_PORT || 3480) + '/api/v1/health').then(r => process.exit(r.ok ? 0 : 1)).catch(() => process.exit(1))"

ENTRYPOINT ["/usr/local/bin/docker-entrypoint.sh"]
CMD ["node", "src/index.js"]
