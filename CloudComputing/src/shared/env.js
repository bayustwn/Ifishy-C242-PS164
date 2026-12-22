const REQUIRED = ['JWT_SECRET', 'DATABASE_URL'];
const MIN_JWT_SECRET_LENGTH = 32;
const WEAK_SECRETS = new Set([
  'change-me',
  'change-me-to-a-long-random-secret-at-least-32-chars',
  'dev-secret-ifishy',
  'replace-with-a-secure-random-jwt-secret',
  'secret',
  'jwt-secret',
  'password',
  'your-secret',
]);
const R2_CREDENTIAL_KEYS = ['R2_ACCOUNT_ID', 'R2_ACCESS_KEY_ID', 'R2_SECRET_ACCESS_KEY'];
const R2_REQUIRED_WHEN_CONFIGURED = [
  ...R2_CREDENTIAL_KEYS,
  'R2_BUCKET_PUBLIC',
  'R2_PUBLIC_BASE_URL',
];

const isBlank = (value) => value === undefined || value === null || !String(value).trim();

const envError = (message) => {
  const error = new Error(message);
  error.code = 'ENV_INVALID';
  return error;
};

const validateEnv = (env = process.env) => {
  const missing = REQUIRED.filter((key) => isBlank(env[key]));
  if (missing.length) {
    throw envError(`Missing required environment variables: ${missing.join(', ')}`);
  }

  const jwtSecret = String(env.JWT_SECRET).trim();
  if (jwtSecret.length < MIN_JWT_SECRET_LENGTH) {
    throw envError(`JWT_SECRET must be at least ${MIN_JWT_SECRET_LENGTH} characters`);
  }
  if (WEAK_SECRETS.has(jwtSecret.toLowerCase())) {
    throw envError('JWT_SECRET must not use a default or weak value');
  }

  const databaseUrl = String(env.DATABASE_URL).trim();
  if (!/^postgres(ql)?:\/\//i.test(databaseUrl)) {
    throw envError('DATABASE_URL must be a PostgreSQL connection string');
  }

  if (!isBlank(env.PORT)) {
    const port = Number(env.PORT);
    if (!Number.isInteger(port) || port < 1 || port > 65535) {
      throw envError('PORT must be an integer between 1 and 65535');
    }
  }

  const r2Touched = R2_CREDENTIAL_KEYS.some((key) => !isBlank(env[key]));
  if (r2Touched) {
    const missingR2 = R2_REQUIRED_WHEN_CONFIGURED.filter((key) => isBlank(env[key]));
    if (missingR2.length) {
      throw envError(`Incomplete R2 configuration: missing ${missingR2.join(', ')}`);
    }
  }

  return true;
};

module.exports = { validateEnv, REQUIRED, MIN_JWT_SECRET_LENGTH };
