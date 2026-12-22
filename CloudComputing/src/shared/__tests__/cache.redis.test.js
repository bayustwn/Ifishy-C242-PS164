jest.mock('../redis', () => ({
  get: jest.fn(),
  set: jest.fn(),
  del: jest.fn(),
}));

const redis = require('../redis');
const cache = require('../cache');

beforeEach(() => jest.resetAllMocks());

describe('cache dengan Redis', () => {
  test('get mengembalikan hasil JSON.parse saat ada', async () => {
    redis.get.mockResolvedValue(JSON.stringify({ a: 1 }));
    await expect(cache.get('key')).resolves.toEqual({ a: 1 });
    expect(redis.get).toHaveBeenCalledWith('key');
  });

  test('get null saat key tidak ada', async () => {
    redis.get.mockResolvedValue(null);
    await expect(cache.get('key')).resolves.toBeNull();
  });

  test('get error/JSON rusak → null tanpa melempar', async () => {
    redis.get.mockResolvedValue('{rusak');
    await expect(cache.get('key')).resolves.toBeNull();

    redis.get.mockRejectedValue(new Error('redis down'));
    await expect(cache.get('key')).resolves.toBeNull();
  });

  test('set menyimpan JSON dengan TTL EX', async () => {
    redis.set.mockResolvedValue('OK');
    await cache.set('key', { a: 1 }, 30);
    expect(redis.set).toHaveBeenCalledWith('key', JSON.stringify({ a: 1 }), 'EX', 30);
  });

  test('set error tidak melempar', async () => {
    redis.set.mockRejectedValue(new Error('redis down'));
    await expect(cache.set('key', { a: 1 })).resolves.toBeUndefined();
  });

  test('del memanggil redis.del dan menelan error', async () => {
    redis.del.mockResolvedValue(1);
    await cache.del('key');
    expect(redis.del).toHaveBeenCalledWith('key');

    redis.del.mockRejectedValue(new Error('redis down'));
    await expect(cache.del('key')).resolves.toBeUndefined();
  });
});
