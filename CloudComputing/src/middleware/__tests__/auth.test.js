// Unit test middleware authenticateToken (jose); jalankan via `npm test`.
const { SignJWT } = require('jose');

const encoder = new TextEncoder();
const SECRET = 'test-secret-ifishy-that-is-long-enough';
const USER_ID = '60000000-0000-4000-8000-000000000009';

const mockFindUnique = jest.fn();
jest.mock('../../shared/prisma', () => ({
  user: { findUnique: (...args) => mockFindUnique(...args) },
}));

const mockIsTokenRevoked = jest.fn();
jest.mock('../../shared/revocation', () => ({
  isTokenRevoked: (...args) => mockIsTokenRevoked(...args),
}));

const { authenticateToken } = require('../auth');

const fakeRes = () => {
  const res = { statusCode: null, body: null };
  res.status = (code) => {
    res.statusCode = code;
    return res;
  };
  res.json = (b) => {
    res.body = b;
    return res;
  };
  return res;
};

const sign = async ({ expired = false, alg = 'HS256', iss = 'ifishy-api', aud = 'ifishy-client', id = USER_ID } = {}) => {
  const payload = { id, email: 'x@t.loc' };
  if (iss !== null) payload.iss = iss;
  if (aud !== null) payload.aud = aud;
  const builder = new SignJWT({ id: payload.id, email: payload.email })
    .setProtectedHeader({ alg })
    .setIssuedAt()
    .setJti('jti-1');
  if (iss !== null) builder.setIssuer(iss);
  if (aud !== null) builder.setAudience(aud);
  if (expired) builder.setExpirationTime(Math.floor(Date.now() / 1000) - 10);
  else builder.setExpirationTime('2d');
  return builder.sign(encoder.encode(SECRET));
};

const run = (header) => {
  const req = { header: (h) => (h === 'Authorization' ? header : undefined) };
  const res = fakeRes();
  const next = jest.fn();
  return Promise.resolve(authenticateToken(req, res, next)).then(() => ({ req, res, next }));
};

beforeAll(() => {
  process.env.JWT_SECRET = SECRET;
});

beforeEach(() => {
  mockFindUnique.mockReset().mockResolvedValue({ id: USER_ID, email: 'x@t.loc' });
  mockIsTokenRevoked.mockReset().mockResolvedValue(false);
});

describe('authenticateToken', () => {
  test('token hilang / format salah / kosong → 401', async () => {
    for (const header of [undefined, 'Basic abc', 'Bearer ', 'Bearer    ']) {
      const { res, next } = await run(header);
      expect(res.statusCode).toBe(401);
      expect(res.body.error.code).toBe('UNAUTHORIZED');
      expect(res.body.error.message).toBe('Access denied, token missing or invalid');
      expect(next).not.toHaveBeenCalled();
    }
  });

  test('token valid → req.user terisi dari DB, req.token ada, next() dipanggil', async () => {
    const token = await sign();
    const { req, res, next } = await run(`Bearer ${token}`);

    expect(res.statusCode).toBeNull();
    expect(next).toHaveBeenCalled();
    expect(req.user).toMatchObject({ id: USER_ID, email: 'x@t.loc' });
    expect(req.token).toBe(token);
    expect(mockFindUnique).toHaveBeenCalledWith({
      where: { id: USER_ID },
      select: { id: true, email: true },
    });
  });

  test('token expired → 401 TOKEN_EXPIRED', async () => {
    const token = await sign({ expired: true });
    const { res, next } = await run(`Bearer ${token}`);
    expect(res.statusCode).toBe(401);
    expect(res.body.error.code).toBe('TOKEN_EXPIRED');
    expect(res.body.error.message).toBe('Token expired, please login again');
    expect(next).not.toHaveBeenCalled();
  });

  test('tanda tangan salah → 401 INVALID_TOKEN', async () => {
    const token = await sign();
    const { res } = await run(`Bearer ${token.slice(0, -2)}xx`);
    expect(res.statusCode).toBe(401);
    expect(res.body.error.code).toBe('INVALID_TOKEN');
    expect(res.body.error.message).toBe('Invalid token, please login again');
  });

  test('issuer/audience salah → 401 INVALID_TOKEN', async () => {
    const wrongIssuer = await sign({ iss: 'other-issuer' });
    expect((await run(`Bearer ${wrongIssuer}`)).res.statusCode).toBe(401);

    const wrongAudience = await sign({ aud: 'other-audience' });
    expect((await run(`Bearer ${wrongAudience}`)).res.statusCode).toBe(401);
  });

  test('alg selain HS256 → 401 INVALID_TOKEN', async () => {
    const token = await sign({ alg: 'HS384' });
    const { res } = await run(`Bearer ${token}`);
    expect(res.statusCode).toBe(401);
    expect(res.body.error.code).toBe('INVALID_TOKEN');
  });

  test('payload id bukan UUID → 401 tanpa query DB', async () => {
    const token = await sign({ id: '1' });
    const { res, next } = await run(`Bearer ${token}`);
    expect(res.statusCode).toBe(401);
    expect(res.body.error.code).toBe('INVALID_TOKEN');
    expect(mockFindUnique).not.toHaveBeenCalled();
    expect(next).not.toHaveBeenCalled();
  });

  test('token sudah direvoke → 401 tanpa query DB', async () => {
    mockIsTokenRevoked.mockResolvedValue(true);
    const token = await sign();
    const { res, next } = await run(`Bearer ${token}`);
    expect(res.statusCode).toBe(401);
    expect(res.body.error.code).toBe('INVALID_TOKEN');
    expect(mockFindUnique).not.toHaveBeenCalled();
    expect(next).not.toHaveBeenCalled();
  });

  test('user sudah dihapus → 401 INVALID_TOKEN', async () => {
    mockFindUnique.mockResolvedValue(null);
    const token = await sign();
    const { res, next } = await run(`Bearer ${token}`);
    expect(res.statusCode).toBe(401);
    expect(res.body.error.code).toBe('INVALID_TOKEN');
    expect(next).not.toHaveBeenCalled();
  });

  test('query DB gagal → 500 INTERNAL_ERROR', async () => {
    mockFindUnique.mockRejectedValue(new Error('db down'));
    const token = await sign();
    const { res, next } = await run(`Bearer ${token}`);
    expect(res.statusCode).toBe(500);
    expect(res.body.error.code).toBe('INTERNAL_ERROR');
    expect(next).not.toHaveBeenCalled();
  });
});
