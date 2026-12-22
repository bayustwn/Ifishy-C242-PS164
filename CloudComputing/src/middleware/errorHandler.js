const logger = require('../shared/logger');
const { fail } = require('../shared/response');
const { mapError } = require('../shared/errors');

const STATUS_CODES = {
  400: 'BAD_REQUEST',
  401: 'UNAUTHORIZED',
  403: 'FORBIDDEN',
  404: 'NOT_FOUND',
  409: 'CONFLICT',
  413: 'PAYLOAD_TOO_LARGE',
  429: 'TOO_MANY_REQUESTS',
  503: 'SERVICE_UNAVAILABLE',
};

const notFound = (req, res) => {
  fail(res, 404, 'NOT_FOUND', `Route not found: ${req.method} ${req.originalUrl}`);
};

const errorHandler = (err, req, res, next) => {
  if (res.headersSent) return next(err);

  if (err.type === 'entity.parse.failed') {
    return fail(res, 400, 'INVALID_JSON', 'Invalid JSON payload');
  }

  if (err.type === 'entity.too.large') {
    return fail(res, 413, 'PAYLOAD_TOO_LARGE', 'Payload too large');
  }

  const mapped = mapError(err);
  if (mapped) {
    logger.warn({ err, method: req.method, url: req.originalUrl }, 'Request failed');
    return fail(res, mapped.status, mapped.code, mapped.message);
  }

  const status = err.status || err.statusCode || 500;
  if (status >= 500) {
    logger.error({ err, method: req.method, url: req.originalUrl }, 'Request failed');
    return fail(res, status, status === 500 ? 'INTERNAL_ERROR' : (STATUS_CODES[status] || 'INTERNAL_ERROR'), 'Internal server error');
  }

  logger.warn({ err, method: req.method, url: req.originalUrl }, 'Request failed');
  return fail(res, status, STATUS_CODES[status] || 'BAD_REQUEST', err.message);
};

module.exports = { notFound, errorHandler };
