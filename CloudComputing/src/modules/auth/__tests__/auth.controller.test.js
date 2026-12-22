// Unit test auth.controller: mock service; jalankan via `npm test`.
jest.mock('../auth.service', () => ({
  signJwt: jest.fn(),
  registerUser: jest.fn(),
  loginUser: jest.fn(),
}));

jest.mock('../../../shared/revocation', () => ({
  revokeToken: jest.fn(),
}));

const authService = require('../auth.service');
const { revokeToken } = require('../../../shared/revocation');
const controller = require('../auth.controller');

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

const call = (handler, req) => {
  const res = fakeRes();
  return Promise.resolve(handler(req, res)).then(() => res);
};

beforeEach(() => jest.resetAllMocks());

describe('registerUser', () => {
  test('field kosong → 400 pesan required', async () => {
    const res = await call(controller.registerUser, { body: { username: 'bayu', password: 'password1', confirmPassword: 'password1' } });
    expect(res.statusCode).toBe(400);
    expect(res.body.error.message).toBe('Username, email, password, and confirm password are required.');
    expect(authService.registerUser).not.toHaveBeenCalled();
  });

  test('confirmPassword beda → 400 "Passwords do not match"', async () => {
    const res = await call(controller.registerUser, {
      body: { username: 'bayu', email: 'x@t.loc', password: 'password1', confirmPassword: 'beda1234' },
    });
    expect(res.statusCode).toBe(400);
    expect(res.body.error.message).toBe('Passwords do not match');
  });

  test('email dinormalisasi lowercase sebelum kirim ke service', async () => {
    authService.registerUser.mockResolvedValue({ id: 9, username: 'bayu', email: 'x@t.loc' });

    await call(controller.registerUser, {
      body: { username: 'bayu', email: '  X@T.LOC ', password: 'password1', confirmPassword: 'password1' },
    });

    expect(authService.registerUser).toHaveBeenCalledWith(expect.objectContaining({ email: 'x@t.loc' }));
  });

  test('sukses → 201 {user}', async () => {
    authService.registerUser.mockResolvedValue({ id: 9, username: 'b', email: 'x@t.loc' });

    const res = await call(controller.registerUser, {
      body: { username: 'bayu', email: 'x@t.loc', password: 'password1', confirmPassword: 'password1' },
    });

    expect(res.statusCode).toBe(201);
    expect(res.body.message).toBe('User successfully registered!');
    expect(res.body.data).toEqual({ id: 9, username: 'b', email: 'x@t.loc' });
  });

  test('service "conflict" (email/username duplikat) → 409', async () => {
    authService.registerUser.mockResolvedValue('conflict');

    const res = await call(controller.registerUser, {
      body: { username: 'bayu', email: 'x@t.loc', password: 'password1', confirmPassword: 'password1' },
    });

    expect(res.statusCode).toBe(409);
    expect(res.body.error.code).toBe('CONFLICT');
    expect(res.body.error.message).toBe('Email or username is already registered');
  });

  test('db error tak dikenal → 500 "Failed to create user"', async () => {
    authService.registerUser.mockRejectedValue(new Error('db down'));

    const res = await call(controller.registerUser, {
      body: { username: 'bayu', email: 'x@t.loc', password: 'password1', confirmPassword: 'password1' },
    });

    expect(res.statusCode).toBe(500);
    expect(res.body.error.message).toBe('Failed to create user');
  });
});

describe('loginUser', () => {
  test('body tidak valid → 400 "Invalid input data"', async () => {
    const res = await call(controller.loginUser, { body: { email: 'bukan-email', password: 'x' } });
    expect(res.statusCode).toBe(400);
    expect(res.body.error.code).toBe('VALIDATION_ERROR');
  });

  test('service "not_found" → 401 generic (anti-enumeration)', async () => {
    authService.loginUser.mockResolvedValue('not_found');
    const res = await call(controller.loginUser, { body: { email: 'x@t.loc', password: 'password1' } });
    expect(res.statusCode).toBe(401);
    expect(res.body.error.code).toBe('INVALID_CREDENTIALS');
    expect(res.body.error.message).toBe('Invalid credentials');
  });

  test('service "invalid" → 401', async () => {
    authService.loginUser.mockResolvedValue('invalid');
    const res = await call(controller.loginUser, { body: { email: 'x@t.loc', password: 'salah' } });
    expect(res.statusCode).toBe(401);
    expect(res.body.error.message).toBe('Invalid credentials');
  });

  test('sukses → 200 dengan token', async () => {
    authService.loginUser.mockResolvedValue({ token: 'jwt-token' });
    const res = await call(controller.loginUser, { body: { email: 'x@t.loc', password: 'password1' } });
    expect(res.statusCode).toBe(200);
    expect(res.body.data.token).toBe('jwt-token');
    expect(res.body.message).toBe('Login successful');
  });

  test('service error (mis. JWT_SECRET hilang) → 500 "Failed to login"', async () => {
    authService.loginUser.mockRejectedValue(new Error('JWT_SECRET is missing'));
    const res = await call(controller.loginUser, { body: { email: 'x@t.loc', password: 'password1' } });
    expect(res.statusCode).toBe(500);
    expect(res.body.error.message).toBe('Failed to login');
  });
});

describe('logoutUser', () => {
  test('revoke token lalu 200 "Logout successful"', async () => {
    const user = { id: 'u1', jti: 'jti-1', exp: 9999999999 };
    revokeToken.mockResolvedValue(true);

    const res = await call(controller.logoutUser, { user });

    expect(revokeToken).toHaveBeenCalledWith(user);
    expect(res.statusCode).toBe(200);
    expect(res.body.message).toBe('Logout successful');
  });
});
