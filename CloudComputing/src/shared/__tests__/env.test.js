const { validateEnv, REQUIRED, MIN_JWT_SECRET_LENGTH } = require('../env');

const SECRET = 'a-very-long-random-secret-for-tests-1234';

describe('validateEnv', () => {
  test('env lengkap → true', () => {
    expect(validateEnv({ JWT_SECRET: SECRET, DATABASE_URL: 'postgresql://x' })).toBe(true);
  });

  test('env kosong → melempar ENV_INVALID berisi daftar variabel', () => {
    let caught;
    try {
      validateEnv({});
    } catch (error) {
      caught = error;
    }
    expect(caught.code).toBe('ENV_INVALID');
    for (const key of REQUIRED) expect(caught.message).toContain(key);
  });

  test('nilai spasi dianggap kosong', () => {
    expect(() => validateEnv({ JWT_SECRET: '   ', DATABASE_URL: 'postgresql://x' })).toThrow(/JWT_SECRET/);
  });

  test('JWT_SECRET terlalu pendek ditolak', () => {
    const shortSecret = 's'.repeat(MIN_JWT_SECRET_LENGTH - 1);
    expect(() => validateEnv({ JWT_SECRET: shortSecret, DATABASE_URL: 'postgresql://x' })).toThrow(/at least 32 characters/);
  });

  test('JWT_SECRET default/lemah ditolak', () => {
    for (const weak of ['change-me', 'dev-secret-ifishy', 'secret']) {
      expect(() => validateEnv({ JWT_SECRET: weak, DATABASE_URL: 'postgresql://x' })).toThrow(/ENV_INVALID|weak|at least/);
    }
  });

  test('DATABASE_URL harus postgres', () => {
    expect(() => validateEnv({ JWT_SECRET: SECRET, DATABASE_URL: 'mysql://x' })).toThrow(/PostgreSQL/);
    expect(validateEnv({ JWT_SECRET: SECRET, DATABASE_URL: 'postgres://x' })).toBe(true);
  });

  test('PORT harus valid jika diisi', () => {
    expect(() => validateEnv({ JWT_SECRET: SECRET, DATABASE_URL: 'postgresql://x', PORT: 'abc' })).toThrow(/PORT/);
    expect(() => validateEnv({ JWT_SECRET: SECRET, DATABASE_URL: 'postgresql://x', PORT: '70000' })).toThrow(/PORT/);
    expect(validateEnv({ JWT_SECRET: SECRET, DATABASE_URL: 'postgresql://x', PORT: '9080' })).toBe(true);
  });

  test('konfigurasi R2 parsial ditolak, lengkap/no-R2 lolos', () => {
    const base = { JWT_SECRET: SECRET, DATABASE_URL: 'postgresql://x' };
    expect(() => validateEnv({ ...base, R2_ACCOUNT_ID: 'acc' })).toThrow(/Incomplete R2/);

    const fullR2 = {
      ...base,
      R2_ACCOUNT_ID: 'acc',
      R2_ACCESS_KEY_ID: 'key',
      R2_SECRET_ACCESS_KEY: 'secret',
      R2_BUCKET_PUBLIC: 'bucket',
      R2_PUBLIC_BASE_URL: 'https://media.example.com',
    };
    expect(validateEnv(fullR2)).toBe(true);
    expect(validateEnv({ ...base, R2_BUCKET_PUBLIC: 'bucket', R2_PUBLIC_BASE_URL: 'https://media.example.com' })).toBe(true);
  });
});
