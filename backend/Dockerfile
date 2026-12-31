FROM node:22-alpine

ENV NODE_ENV=production
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci --omit=dev

COPY db ./db
COPY src ./src

EXPOSE 3000

# Apply pending migrations, then start the API + WebSocket server.
CMD ["sh", "-c", "node db/migrate.js && node src/index.js"]
