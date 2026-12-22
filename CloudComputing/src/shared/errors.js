const PRISMA_ERROR_MAP = {
  P2002: { status: 409, code: 'CONFLICT', message: 'Resource already exists' },
  P2003: { status: 404, code: 'NOT_FOUND', message: 'Referenced resource not found' },
  P2025: { status: 404, code: 'NOT_FOUND', message: 'Resource not found' },
  P2023: { status: 400, code: 'BAD_REQUEST', message: 'Invalid identifier format' },
};

const mapError = (error) => {
  if (!error || typeof error !== 'object') return null;
  const mapped = PRISMA_ERROR_MAP[error.code];
  return mapped ? { ...mapped } : null;
};

module.exports = { mapError, PRISMA_ERROR_MAP };
