const logger = require('../shared/logger');
const { verifyToken } = require('../shared/token');
const { isTokenRevoked } = require('../shared/revocation');
const { isUuid } = require('../shared/id');
const { fail } = require('../shared/response');
const prisma = require('../shared/prisma');

const isJwtError = (error) =>
  typeof error?.code === 'string'
  && (error.code.startsWith('ERR_JWT') || error.code.startsWith('ERR_JWS') || error.code.startsWith('ERR_JOSE'));

const invalidToken = (res) => fail(res, 401, 'INVALID_TOKEN', 'Invalid token, please login again');

const authenticateToken = async (req, res, next) => {
  const authHeader = req.header('Authorization');

  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    return fail(res, 401, 'UNAUTHORIZED', 'Access denied, token missing or invalid');
  }

  const token = authHeader.slice('Bearer '.length).trim();
  if (!token) {
    return fail(res, 401, 'UNAUTHORIZED', 'Access denied, token missing or invalid');
  }

  let payload;
  try {
    payload = await verifyToken(token);
  } catch (error) {
    if (error.code === 'ERR_JWT_EXPIRED') {
      return fail(res, 401, 'TOKEN_EXPIRED', 'Token expired, please login again');
    }
    if (isJwtError(error)) {
      logger.debug({ code: error.code }, 'Rejected token');
      return invalidToken(res);
    }
    logger.error({ err: error }, 'Token verification failed');
    return fail(res, 500, 'INTERNAL_ERROR', 'An error occurred during token verification');
  }

  if (!isUuid(payload.id)) {
    return invalidToken(res);
  }

  try {
    if (await isTokenRevoked(payload)) {
      return invalidToken(res);
    }

    const user = await prisma.user.findUnique({
      where: { id: payload.id },
      select: { id: true, email: true },
    });

    if (!user) {
      return invalidToken(res);
    }

    req.user = { ...payload, id: user.id, email: user.email };
    req.token = token;
    return next();
  } catch (error) {
    logger.error({ err: error }, 'Authentication lookup failed');
    return fail(res, 500, 'INTERNAL_ERROR', 'An error occurred during token verification');
  }
};

module.exports = { authenticateToken };
