const mockOn = jest.fn();
const mockRedisCtor = jest.fn(() => ({ on: mockOn }));

jest.mock('ioredis', () => mockRedisCtor);

process.env.REDIS_URL = 'redis://127.0.0.1:6379';

const logger = require('../logger');
const client = require('../redis');

describe('redis client', () => {
  test('membuat client dengan opsi resilience saat REDIS_URL diisi', () => {
    expect(client).toBeTruthy();
    expect(mockRedisCtor).toHaveBeenCalledWith('redis://127.0.0.1:6379', expect.objectContaining({
      maxRetriesPerRequest: 1,
      enableOfflineQueue: false,
      connectTimeout: 3000,
      retryStrategy: expect.any(Function),
    }));

    const options = mockRedisCtor.mock.calls[0][1];
    expect(options.retryStrategy(1)).toBe(200);
    expect(options.retryStrategy(6)).toBeNull();
  });

  test('error listener mencatat warning dan di-throttle', () => {
    expect(mockOn).toHaveBeenCalledWith('error', expect.any(Function));
    const handler = mockOn.mock.calls.find(([event]) => event === 'error')[1];
    const warn = jest.spyOn(logger, 'warn').mockImplementation(() => {});

    handler(Object.assign(new Error('connect ECONNREFUSED'), { code: 'ECONNREFUSED' }));
    handler(Object.assign(new Error('connect ECONNREFUSED'), { code: 'ECONNREFUSED' }));

    expect(warn).toHaveBeenCalledTimes(1);
    expect(warn).toHaveBeenCalledWith({ code: 'ECONNREFUSED', message: 'connect ECONNREFUSED' }, 'Redis connection error');
    warn.mockRestore();
  });
});
