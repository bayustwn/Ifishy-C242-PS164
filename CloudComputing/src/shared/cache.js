const redis = require('./redis');
const logger = require('./logger');

const get = async (key) => {
  if (!redis) return null;
  try {
    const raw = await redis.get(key);
    return raw ? JSON.parse(raw) : null;
  } catch (error) {
    logger.debug({ err: error, key }, 'Cache get failed');
    return null;
  }
};

const set = async (key, value, ttlSeconds = 60) => {
  if (!redis) return;
  try {
    await redis.set(key, JSON.stringify(value), 'EX', ttlSeconds);
  } catch (error) {
    logger.debug({ err: error, key }, 'Cache set failed');
  }
};

const del = async (key) => {
  if (!redis) return;
  try {
    await redis.del(key);
  } catch (error) {
    logger.debug({ err: error, key }, 'Cache delete failed');
  }
};

module.exports = { get, set, del };
