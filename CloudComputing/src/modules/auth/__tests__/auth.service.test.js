// Unit test auth.service: mock prisma & bcrypt; jalankan via `npm test`.
const mockPrisma = {
  user: {
    create: jest.fn(),
    findUnique: jest.fn(),
  },
  $disconnect: jest.fn(),
};

jest.mock('@prisma/client', () => ({ PrismaClient: jest.fn(() => mockPrisma) }));
jest.mock('bcrypt', () => ({ hash: jest.fn(), compare: jest.fn() }));

const bcrypt = require('bcrypt');
const authService = require('../auth.service');

const STRONG_SECRET = 'test-secret-ifishy-that-is-long-enough';

beforeEach(() => {
  jest.resetAllMocks();
  process.env.JWT_SECRET = STRONG_SECRET;
});

describe('registerUser', () => {
  test('hash password lalu create, balik {id,username,email}', async () => {
    bcrypt.hash.mockResolvedValue('hashed-123');
    mockPrisma.user.create.mockResolvedValue({ id: 9, username: 'bayu', email: 'b@t.loc', password: 'hashed-123' });

    const user = await authService.registerUser({ username: 'bayu', email: 'b@t.loc', password: 'rahasia' });

    expect(bcrypt.hash).toHaveBeenCalledWith('rahasia', 10);
    expect(mockPrisma.user.create).toHaveBeenCalledWith({
      data: { username: 'bayu', email: 'b@t.loc', password: 'hashed-123' },
    });
    expect(user).toEqual({ id: 9, username: 'bayu', email: 'b@t.loc' });
  });

  test('email disimpan lowercase dan trim', async () => {
    bcrypt.hash.mockResolvedValue('hashed');
    mockPrisma.user.create.mockResolvedValue({ id: 9, username: 'bayu', email: 'b@t.loc' });

    await authService.registerUser({ username: 'bayu', email: '  B@T.LOC ', password: 'rahasia' });

    expect(mockPrisma.user.create).toHaveBeenCalledWith({
      data: { username: 'bayu', email: 'b@t.loc', password: 'hashed' },
    });
  });

  test('P2002 duplikat → "conflict"', async () => {
    bcrypt.hash.mockResolvedValue('hashed');
    mockPrisma.user.create.mockRejectedValue(Object.assign(new Error('duplicate'), { code: 'P2002' }));

    expect(await authService.registerUser({ username: 'bayu', email: 'b@t.loc', password: 'rahasia' })).toBe('conflict');
  });

  test('error lain dilempar ulang', async () => {
    bcrypt.hash.mockResolvedValue('hashed');
    mockPrisma.user.create.mockRejectedValue(new Error('db down'));

    await expect(authService.registerUser({ username: 'bayu', email: 'b@t.loc', password: 'rahasia' })).rejects.toThrow('db down');
  });
});

describe('loginUser', () => {
  test('email kosong/bukan string → "not_found" tanpa query', async () => {
    expect(await authService.loginUser({})).toBe('not_found');
    expect(mockPrisma.user.findUnique).not.toHaveBeenCalled();
  });

  test('email tidak terdaftar → "not_found" dan tetap menjalankan bcrypt compare dummy', async () => {
    mockPrisma.user.findUnique.mockResolvedValue(null);
    bcrypt.compare.mockResolvedValue(false);

    expect(await authService.loginUser({ email: 'x@t.loc', password: 'p' })).toBe('not_found');
    expect(mockPrisma.user.findUnique).toHaveBeenCalledWith({ where: { email: 'x@t.loc' } });
    expect(bcrypt.compare).toHaveBeenCalledWith('p', expect.stringMatching(/^\$2[aby]\$/));
  });

  test('email dinormalisasi lowercase saat lookup', async () => {
    mockPrisma.user.findUnique.mockResolvedValue(null);
    bcrypt.compare.mockResolvedValue(false);

    await authService.loginUser({ email: '  X@T.LOC ', password: 'p' });

    expect(mockPrisma.user.findUnique).toHaveBeenCalledWith({ where: { email: 'x@t.loc' } });
  });

  test('password salah → "invalid"', async () => {
    mockPrisma.user.findUnique.mockResolvedValue({ id: 9, email: 'x@t.loc', password: 'hashed-123' });
    bcrypt.compare.mockResolvedValue(false);

    expect(await authService.loginUser({ email: 'x@t.loc', password: 'salah' })).toBe('invalid');
    expect(bcrypt.compare).toHaveBeenCalledWith('salah', 'hashed-123');
  });

  test('password cocok → token JWT berisi {id,email} + iss/aud/jti', async () => {
    mockPrisma.user.findUnique.mockResolvedValue({ id: 9, email: 'x@t.loc', password: 'hashed-123' });
    bcrypt.compare.mockResolvedValue(true);

    const { token } = await authService.loginUser({ email: 'x@t.loc', password: 'benar' });

    const payload = JSON.parse(Buffer.from(token.split('.')[1], 'base64url').toString());
    expect(payload.id).toBe(9);
    expect(payload.email).toBe('x@t.loc');
    expect(payload.iss).toBe('ifishy-api');
    expect(payload.aud).toBe('ifishy-client');
    expect(typeof payload.jti).toBe('string');
    expect(payload.exp - payload.iat).toBe(2 * 24 * 60 * 60);
  });

  test('JWT_SECRET kosong saat sign → error', async () => {
    delete process.env.JWT_SECRET;
    mockPrisma.user.findUnique.mockResolvedValue({ id: 9, email: 'x@t.loc', password: 'hashed-123' });
    bcrypt.compare.mockResolvedValue(true);

    await expect(authService.loginUser({ email: 'x@t.loc', password: 'benar' })).rejects.toThrow('JWT_SECRET is missing');
  });
});
