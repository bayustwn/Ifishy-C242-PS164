jest.mock('../redis', () => null);

const {
  limit,
  authLimit,
  uploadLimit,
  authLimiter,
  authEmailLimiter,
  uploadLimiter,
  uploadUserLimiter,
} = require('../rateLimit');

const run = (limiter, res, next = jest.fn()) => {
  limit(limiter, 'Too many')({ ip: '1.1.1.1' }, res, next);
  return new Promise((resolve) => setImmediate(resolve));
};

const fakeRes = () => {
  const res = { statusCode: null, body: null };
  res.status = (code) => {
    res.statusCode = code;
    return res;
  };
  res.json = (body) => {
    res.body = body;
    return res;
  };
  return res;
};

describe('limit middleware', () => {
  test('consume sukses → next()', async () => {
    const limiter = { consume: jest.fn().mockResolvedValue({ remainingPoints: 9 }) };
    const next = jest.fn();
    await run(limiter, fakeRes(), next);

    expect(limiter.consume).toHaveBeenCalledWith('1.1.1.1');
    expect(next).toHaveBeenCalled();
  });

  test('consume gagal → 429 TOO_MANY_REQUESTS', async () => {
    const limiter = { consume: jest.fn().mockRejectedValue(new Error('blocked')) };
    const next = jest.fn();
    const res = fakeRes();
    await run(limiter, res, next);

    expect(next).not.toHaveBeenCalled();
    expect(res.statusCode).toBe(429);
    expect(res.body.error.code).toBe('TOO_MANY_REQUESTS');
    expect(res.body.error.message).toBe('Too many');
  });
});

describe('authLimit', () => {
  beforeEach(() => {
    jest.spyOn(authLimiter, 'consume').mockResolvedValue({});
    jest.spyOn(authEmailLimiter, 'consume').mockResolvedValue({});
  });

  afterEach(() => jest.restoreAllMocks());

  test('membatasi per IP dan per email ternormalisasi', async () => {
    const next = jest.fn();
    await authLimit('Terlalu banyak')({ ip: '1.1.1.1', body: { email: '  User@Example.COM ' } }, fakeRes(), next);

    expect(authLimiter.consume).toHaveBeenCalledWith('1.1.1.1');
    expect(authEmailLimiter.consume).toHaveBeenCalledWith('user@example.com');
    expect(next).toHaveBeenCalled();
  });

  test('tanpa email hanya memakai IP; consume gagal → 429', async () => {
    const next = jest.fn();
    await authLimit('Terlalu banyak')({ ip: '1.1.1.1', body: {} }, fakeRes(), next);
    expect(authEmailLimiter.consume).not.toHaveBeenCalled();
    expect(next).toHaveBeenCalled();

    authLimiter.consume.mockRejectedValue(new Error('blocked'));
    const res = fakeRes();
    const blockedNext = jest.fn();
    await authLimit('Terlalu banyak')({ ip: '1.1.1.1', body: { email: 'x@y.z' } }, res, blockedNext);
    expect(blockedNext).not.toHaveBeenCalled();
    expect(res.statusCode).toBe(429);
  });
});

describe('uploadLimit', () => {
  beforeEach(() => {
    jest.spyOn(uploadLimiter, 'consume').mockResolvedValue({});
    jest.spyOn(uploadUserLimiter, 'consume').mockResolvedValue({});
  });

  afterEach(() => jest.restoreAllMocks());

  test('membatasi per IP dan per user', async () => {
    const next = jest.fn();
    await uploadLimit('Terlalu banyak upload')({ ip: '2.2.2.2', user: { id: 'user-1' } }, fakeRes(), next);

    expect(uploadLimiter.consume).toHaveBeenCalledWith('2.2.2.2');
    expect(uploadUserLimiter.consume).toHaveBeenCalledWith('user:user-1');
    expect(next).toHaveBeenCalled();
  });

  test('tanpa user hanya IP; consume gagal → 429', async () => {
    const next = jest.fn();
    await uploadLimit('Terlalu banyak upload')({ ip: '2.2.2.2' }, fakeRes(), next);
    expect(uploadUserLimiter.consume).not.toHaveBeenCalled();
    expect(next).toHaveBeenCalled();

    uploadUserLimiter.consume.mockRejectedValue(new Error('blocked'));
    const res = fakeRes();
    const blockedNext = jest.fn();
    await uploadLimit('Terlalu banyak upload')({ ip: '2.2.2.2', user: { id: 'user-1' } }, res, blockedNext);
    expect(blockedNext).not.toHaveBeenCalled();
    expect(res.statusCode).toBe(429);
  });
});
