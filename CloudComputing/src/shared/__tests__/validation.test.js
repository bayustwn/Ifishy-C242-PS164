const { z } = require('zod');
const validation = require('../validation');
const { parseRequest, invalidTypeMessage } = validation;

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

describe('parseRequest', () => {
  const schema = z.object({
    name: z.string({ error: invalidTypeMessage('name is required') }).min(1, 'name is required'),
    age: z.coerce.number().int().min(0),
  });

  test('returns parsed data and does not touch response when valid', () => {
    const res = fakeRes();
    const data = parseRequest(schema, { name: 'Bayu', age: '21' }, res);

    expect(data).toEqual({ name: 'Bayu', age: 21 });
    expect(res.statusCode).toBeNull();
    expect(res.body).toBeNull();
  });

  test('uses custom invalid_type message when field is missing', () => {
    const res = fakeRes();
    const data = parseRequest(schema, { age: 21 }, res);

    expect(data).toBeNull();
    expect(res.statusCode).toBe(400);
    expect(res.body.error).toEqual({ code: 'VALIDATION_ERROR', message: 'name is required' });
  });

  test('sends first issue as 400 VALIDATION_ERROR by default', () => {
    const res = fakeRes();
    const data = parseRequest(schema, { name: '', age: 21 }, res);

    expect(data).toBeNull();
    expect(res.statusCode).toBe(400);
    expect(res.body).toEqual({
      success: false,
      error: { code: 'VALIDATION_ERROR', message: 'name is required' },
    });
  });

  test('supports custom message', () => {
    const res = fakeRes();
    parseRequest(schema, { name: '', age: 21 }, res, { message: 'Invalid input data' });

    expect(res.statusCode).toBe(400);
    expect(res.body.error).toEqual({ code: 'VALIDATION_ERROR', message: 'Invalid input data' });
  });

  test('supports custom status and error code', () => {
    const res = fakeRes();
    parseRequest(schema, {}, res, { status: 404, code: 'NOT_FOUND', message: 'User not found' });

    expect(res.statusCode).toBe(404);
    expect(res.body.error).toEqual({ code: 'NOT_FOUND', message: 'User not found' });
  });
});
