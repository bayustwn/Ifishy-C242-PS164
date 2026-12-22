jest.mock('../redis', () => ({
  set: jest.fn(),
  get: jest.fn(),
}));

const redis = require('../redis');
const { revokeToken, isTokenRevoked, clearRevocationMemory } = require('../revocation');

const futureExp = () => Math.floor(Date.now() / 1000) + 60;

beforeEach(() => {
  jest.resetAllMocks();
  clearRevocationMemory();
});

describe('revocation', () => {
  test('payload tanpa jti / kedaluwarsa → false', async () => {
    expect(await revokeToken(null)).toBe(false);
    expect(await revokeToken({ exp: futureExp() })).toBe(false);
    expect(await revokeToken({ jti: 'x', exp: Math.floor(Date.now() / 1000) - 10 })).toBe(false);
    expect(await isTokenRevoked(null)).toBe(false);
    expect(await isTokenRevoked({ exp: futureExp() })).toBe(false);
    expect(await isTokenRevoked({ jti: 'x', exp: Math.floor(Date.now() / 1000) - 10 })).toBe(false);
  });

  test('revoke menyimpan di memory + Redis dan isTokenRevoked mendeteksi', async () => {
    redis.set.mockResolvedValue('OK');
    const payload = { jti: 'jti-1', exp: futureExp() };

    expect(await revokeToken(payload)).toBe(true);
    expect(redis.set).toHaveBeenCalledWith('jwt:revoked:jti-1', '1', 'PX', expect.any(Number));
    expect(await isTokenRevoked(payload)).toBe(true);
    expect(redis.get).not.toHaveBeenCalled();
  });

  test('token tidak ada di memory dicek ke Redis', async () => {
    const payload = { jti: 'jti-redis', exp: futureExp() };

    redis.get.mockResolvedValueOnce(null);
    expect(await isTokenRevoked(payload)).toBe(false);

    redis.get.mockResolvedValueOnce('1');
    expect(await isTokenRevoked(payload)).toBe(true);
  });

  test('Redis error tidak melempar dan fallback ke memory', async () => {
    const payload = { jti: 'jti-fallback', exp: futureExp() };
    redis.set.mockRejectedValue(new Error('redis down'));
    redis.get.mockRejectedValue(new Error('redis down'));

    expect(await revokeToken(payload)).toBe(true);
    expect(await isTokenRevoked(payload)).toBe(true);
    expect(await isTokenRevoked({ jti: 'jti-lain', exp: futureExp() })).toBe(false);
  });

  test('clearRevocationMemory menghapus token dari memory', async () => {
    const payload = { jti: 'jti-clear', exp: futureExp() };
    await revokeToken(payload);
    clearRevocationMemory();
    redis.get.mockResolvedValue(null);
    expect(await isTokenRevoked(payload)).toBe(false);
  });
});
