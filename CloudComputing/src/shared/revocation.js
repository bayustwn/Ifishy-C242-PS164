const redis = require('./redis');
const logger = require('./logger');

const KEY_PREFIX = 'jwt:revoked:';
const memory = new Map();

const pruneMemory = (now = Date.now()) => {
  for (const [jti, expiresAt] of memory) {
    if (expiresAt <= now) memory.delete(jti);
  }
};

const remainingMs = (payload) => {
  if (!payload || typeof payload.exp !== 'number') return 0;
  return payload.exp * 1000 - Date.now();
};

const revokeToken = async (payload) => {
  if (!payload || !payload.jti) return false;
  const ttlMs = remainingMs(payload);
  if (ttlMs <= 0) return false;

  pruneMemory();
  memory.set(payload.jti, Date.now() + ttlMs);

  if (redis) {
    try {
      await redis.set(`${KEY_PREFIX}${payload.jti}`, '1', 'PX', ttlMs);
    } catch (error) {
      logger.warn({ err: error }, 'Failed to store revoked token in Redis');
    }
  }
  return true;
};

const isTokenRevoked = async (payload) => {
  if (!payload || !payload.jti) return false;
  if (remainingMs(payload) <= 0) return false;

  const expiresAt = memory.get(payload.jti);
  if (expiresAt !== undefined) {
    if (expiresAt > Date.now()) return true;
    memory.delete(payload.jti);
  }

  if (redis) {
    try {
      const found = await redis.get(`${KEY_PREFIX}${payload.jti}`);
      if (found) return true;
    } catch (error) {
      logger.warn({ err: error }, 'Failed to read revoked token from Redis');
    }
  }
  return false;
};

const clearRevocationMemory = () => memory.clear();

module.exports = { revokeToken, isTokenRevoked, clearRevocationMemory };
