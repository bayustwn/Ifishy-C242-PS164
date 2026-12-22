const guard = require('../guard');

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

describe('guard', () => {
  test('handler sukses diteruskan', async () => {
    const res = fakeRes();
    const handler = jest.fn(async (_req, r) => r.status(201).json({ ok: true }));
    await guard('label', 'fallback', handler)({}, res);
    expect(res.statusCode).toBe(201);
    expect(res.body).toEqual({ ok: true });
  });

  test('error Prisma dikenal dipetakan ke status yang tepat', async () => {
    const res = fakeRes();
    const handler = jest.fn(async () => {
      throw Object.assign(new Error('duplicate'), { code: 'P2002' });
    });
    await guard('label', 'fallback', handler)({}, res);
    expect(res.statusCode).toBe(409);
    expect(res.body.error).toEqual({ code: 'CONFLICT', message: 'Resource already exists' });
  });

  test('error tak dikenal → 500 dengan pesan fallback', async () => {
    const res = fakeRes();
    const handler = jest.fn(async () => {
      throw new Error('boom');
    });
    await guard('label', 'fallback message', handler)({}, res);
    expect(res.statusCode).toBe(500);
    expect(res.body.error).toEqual({ code: 'INTERNAL_ERROR', message: 'fallback message' });
  });
});
