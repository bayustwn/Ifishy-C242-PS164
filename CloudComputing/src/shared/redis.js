const Redis = require('ioredis');
const logger = require('./logger');

const ERROR_LOG_INTERVAL_MS = 30000;

const client = process.env.REDIS_URL
  ? new Redis(process.env.REDIS_URL, {
      maxRetriesPerRequest: 1,
      connectTimeout: 3000,
      enableOfflineQueue: false,
      retryStrategy: (times) => (times > 5 ? null : Math.min(times * 200, 1000)),
    })
  : null;

if (client) {
  let lastErrorLog = 0;
  client.on('error', (error) => {
    const now = Date.now();
    if (now - lastErrorLog < ERROR_LOG_INTERVAL_MS) return;
    lastErrorLog = now;
    logger.warn({ code: error?.code, message: error?.message }, 'Redis connection error');
  });
}

module.exports = client;
