const cors = require('cors');
const express = require('express');
const helmet = require('helmet');
const compression = require('compression');
const pinoHttp = require('pino-http');
const routes = require('./routes');
const logger = require('./shared/logger');
const prisma = require('./shared/prisma');
const redis = require('./shared/redis');
const { ok, fail } = require('./shared/response');
const { limit, globalLimiter } = require('./shared/rateLimit');
const { notFound, errorHandler } = require('./middleware/errorHandler');

const app = express();
const allowedOrigins = (process.env.CORS_ORIGINS || '')
  .split(',')
  .map((origin) => origin.trim())
  .filter(Boolean);

const trustProxy = process.env.TRUST_PROXY;
if (trustProxy && String(trustProxy).trim()) {
  const value = String(trustProxy).trim();
  if (value === 'false') app.set('trust proxy', false);
  else if (value === 'true') app.set('trust proxy', 1);
  else if (/^\d+$/.test(value)) app.set('trust proxy', Number(value));
  else app.set('trust proxy', value);
}

const withTimeout = (promise, ms) => new Promise((resolve, reject) => {
  const timer = setTimeout(() => reject(new Error('timeout')), ms);
  if (typeof timer.unref === 'function') timer.unref();
  Promise.resolve(promise).then(
    (value) => {
      clearTimeout(timer);
      resolve(value);
    },
    (error) => {
      clearTimeout(timer);
      reject(error);
    },
  );
});

app.use(helmet({ crossOriginResourcePolicy: { policy: 'cross-origin' } }));
app.use(cors({
  origin: (origin, callback) => {
    if (!origin) return callback(null, true);
    return callback(null, allowedOrigins.includes(origin));
  },
}));
if (allowedOrigins.length === 0) {
  logger.warn('CORS_ORIGINS is not set: browser cross-origin requests are denied');
}
app.use(compression());
app.use(pinoHttp({ logger }));

app.use(express.json({ limit: '100kb' }));
app.use(express.urlencoded({ extended: true, limit: '100kb' }));

app.get('/health', async (req, res) => {
  try {
    await withTimeout(prisma.$queryRaw`SELECT 1`, 1500);
  } catch (error) {
    logger.warn({ err: error }, 'Health check database failed');
    return fail(res, 503, 'SERVICE_UNAVAILABLE', 'Database is unavailable');
  }

  let redisStatus = 'disabled';
  if (redis) {
    try {
      await withTimeout(redis.ping(), 1500);
      redisStatus = 'up';
    } catch (error) {
      logger.warn({ err: error }, 'Health check redis failed');
      return fail(res, 503, 'SERVICE_UNAVAILABLE', 'Redis is unavailable');
    }
  }

  return ok(res, { status: 'ok', database: 'up', redis: redisStatus });
});

app.use(['/api/auth', '/api'], limit(globalLimiter, 'Too many requests, please try again later'), routes);

app.get('/', (req, res) => {
  res.send('Welcome to the Ifishy Backend API!');
});

app.use(notFound);
app.use(errorHandler);

module.exports = app;
