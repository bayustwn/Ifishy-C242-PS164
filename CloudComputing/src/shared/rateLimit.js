const { RateLimiterRedis, RateLimiterMemory } = require('rate-limiter-flexible');
const redis = require('./redis');
const logger = require('./logger');
const { fail } = require('./response');
const { normalizeEmail } = require('./normalize');

if (!redis && process.env.NODE_ENV === 'production') {
  logger.warn('REDIS_URL is not set: rate limits are per instance');
}

const createLimiter = (opts) =>
  redis
    ? new RateLimiterRedis({ storeClient: redis, ...opts, insuranceLimiter: new RateLimiterMemory(opts) })
    : new RateLimiterMemory(opts);

const globalLimiter = createLimiter({ keyPrefix: 'rl_global', points: 300, duration: 60 });
const authLimiter = createLimiter({ keyPrefix: 'rl_auth', points: 10, duration: 60, blockDuration: 60 });
const authEmailLimiter = createLimiter({ keyPrefix: 'rl_auth_email', points: 10, duration: 60, blockDuration: 60 });
const uploadLimiter = createLimiter({ keyPrefix: 'rl_upload', points: 30, duration: 60, blockDuration: 60 });
const uploadUserLimiter = createLimiter({
  keyPrefix: 'rl_upload_user',
  points: 60,
  duration: 3600,
  blockDuration: 600,
});

const limit = (limiter, message, keyResolver) => (req, res, next) => {
  const key = typeof keyResolver === 'function' ? keyResolver(req) : req.ip;
  limiter.consume(key)
    .then(() => next(), () => fail(res, 429, 'TOO_MANY_REQUESTS', message));
};

const limitMany = (buildChecks, message) => async (req, res, next) => {
  try {
    const checks = buildChecks(req);
    await Promise.all(checks.map(([limiter, key]) => limiter.consume(key)));
  } catch {
    return fail(res, 429, 'TOO_MANY_REQUESTS', message);
  }
  return next();
};

const authLimit = (message) => limitMany((req) => {
  const checks = [[authLimiter, req.ip]];
  const email = normalizeEmail(req.body?.email);
  if (email) checks.push([authEmailLimiter, email]);
  return checks;
}, message);

const uploadLimit = (message) => limitMany((req) => {
  const checks = [[uploadLimiter, req.ip]];
  if (req.user?.id) checks.push([uploadUserLimiter, `user:${req.user.id}`]);
  return checks;
}, message);

const closeLimiter = async () => {
  if (redis) redis.disconnect();
};

module.exports = {
  limit,
  limitMany,
  authLimit,
  uploadLimit,
  globalLimiter,
  authLimiter,
  authEmailLimiter,
  uploadLimiter,
  uploadUserLimiter,
  closeLimiter,
};
