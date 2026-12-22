jest.mock('../r2', () => {
  const actual = jest.requireActual('../r2');
  return { ...actual, verifyUpload: jest.fn() };
});

const r2 = require('../r2');
const {
  isUploadNotFound,
  ensureOwnedUpload,
  validateOwnedUpload,
  ensureUserUploadKey,
  verifyUserUpload,
} = require('../uploadGuard');

const USER_ID = '70000000-0000-4000-8000-000000000009';
const OTHER_USER_ID = '70000000-0000-4000-8000-000000000008';
const POST_KEY = `posts/${USER_ID}/a.jpg`;
const SCAN_KEY = `scans/${USER_ID}/a.jpg`;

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

beforeEach(() => {
  jest.resetAllMocks();
  r2.verifyUpload.mockResolvedValue({ contentType: 'image/jpeg', size: 1024 });
});

describe('isUploadNotFound', () => {
  test('detects NotFound name and 404 metadata', () => {
    expect(isUploadNotFound({ name: 'NotFound' })).toBe(true);
    expect(isUploadNotFound({ $metadata: { httpStatusCode: 404 } })).toBe(true);
    expect(isUploadNotFound(new Error('other'))).toBe(false);
    expect(isUploadNotFound(null)).toBe(false);
  });
});

describe('ensureOwnedUpload', () => {
  test('rejects wrong purpose or owner without verifying upload', async () => {
    await expect(ensureOwnedUpload(SCAN_KEY, 'post', USER_ID)).resolves.toEqual({
      ok: false,
      error: 'Invalid imageKey',
    });
    await expect(ensureOwnedUpload(`posts/${OTHER_USER_ID}/a.jpg`, 'post', USER_ID)).resolves.toEqual({
      ok: false,
      error: 'Invalid imageKey',
    });
    expect(r2.verifyUpload).not.toHaveBeenCalled();
  });

  test('returns ok when upload is owned and exists', async () => {
    await expect(ensureOwnedUpload(POST_KEY, 'post', USER_ID)).resolves.toEqual({ ok: true });
    expect(r2.verifyUpload).toHaveBeenCalledWith(POST_KEY);
  });

  test('maps verification failure to generic error', async () => {
    r2.verifyUpload.mockRejectedValue(new Error('not found'));

    await expect(ensureOwnedUpload(POST_KEY, 'post', USER_ID)).resolves.toEqual({
      ok: false,
      error: 'Upload not found or invalid',
    });
  });
});

describe('validateOwnedUpload', () => {
  test('returns true and does not touch response on success', async () => {
    const res = fakeRes();

    await expect(validateOwnedUpload(res, POST_KEY, 'post', USER_ID)).resolves.toBe(true);
    expect(res.statusCode).toBeNull();
    expect(res.body).toBeNull();
  });

  test('sends 400 VALIDATION_ERROR for wrong owner', async () => {
    const res = fakeRes();

    await expect(validateOwnedUpload(res, `posts/${OTHER_USER_ID}/a.jpg`, 'post', USER_ID)).resolves.toBe(false);
    expect(res.statusCode).toBe(400);
    expect(res.body).toEqual({
      success: false,
      error: { code: 'VALIDATION_ERROR', message: 'Invalid imageKey' },
    });
  });

  test('sends 400 VALIDATION_ERROR when upload verification fails', async () => {
    r2.verifyUpload.mockRejectedValue(new Error('not found'));
    const res = fakeRes();

    await expect(validateOwnedUpload(res, POST_KEY, 'post', USER_ID)).resolves.toBe(false);
    expect(res.statusCode).toBe(400);
    expect(res.body).toEqual({
      success: false,
      error: { code: 'VALIDATION_ERROR', message: 'Upload not found or invalid' },
    });
  });
});

describe('ensureUserUploadKey', () => {
  test('returns parsed key for valid owner', () => {
    const res = fakeRes();
    const info = ensureUserUploadKey(res, POST_KEY, USER_ID);

    expect(info).toMatchObject({ purpose: 'post', userId: USER_ID });
    expect(res.statusCode).toBeNull();
  });

  test('sends 400 for invalid key', () => {
    const res = fakeRes();
    expect(ensureUserUploadKey(res, 'bukan-key', USER_ID)).toBeNull();
    expect(res.statusCode).toBe(400);
    expect(res.body.error).toEqual({ code: 'VALIDATION_ERROR', message: 'Invalid upload key' });
  });

  test('sends 403 for another user key', () => {
    const res = fakeRes();
    expect(ensureUserUploadKey(res, `posts/${OTHER_USER_ID}/a.jpg`, USER_ID)).toBeNull();
    expect(res.statusCode).toBe(403);
    expect(res.body.error).toEqual({ code: 'FORBIDDEN', message: 'Upload does not belong to this user' });
  });
});

describe('verifyUserUpload', () => {
  test('returns upload on success', async () => {
    const res = fakeRes();
    const result = await verifyUserUpload(res, POST_KEY);

    expect(result).toEqual({ ok: true, upload: { contentType: 'image/jpeg', size: 1024 } });
    expect(res.statusCode).toBeNull();
  });

  test('maps INVALID_KEY to 400 Invalid upload key', async () => {
    r2.verifyUpload.mockRejectedValue(Object.assign(new Error('bad'), { code: 'INVALID_KEY' }));
    const res = fakeRes();

    await expect(verifyUserUpload(res, POST_KEY)).resolves.toEqual({ ok: false });
    expect(res.statusCode).toBe(400);
    expect(res.body.error).toEqual({ code: 'VALIDATION_ERROR', message: 'Invalid upload key' });
  });

  test('maps INVALID_UPLOAD to 400 with original message', async () => {
    r2.verifyUpload.mockRejectedValue(Object.assign(new Error('bad file'), { code: 'INVALID_UPLOAD' }));
    const res = fakeRes();

    await expect(verifyUserUpload(res, POST_KEY)).resolves.toEqual({ ok: false });
    expect(res.statusCode).toBe(400);
    expect(res.body.error).toEqual({ code: 'VALIDATION_ERROR', message: 'bad file' });
  });

  test('maps NotFound to 404', async () => {
    r2.verifyUpload.mockRejectedValue(Object.assign(new Error('missing'), {
      name: 'NotFound',
      $metadata: { httpStatusCode: 404 },
    }));
    const res = fakeRes();

    await expect(verifyUserUpload(res, POST_KEY)).resolves.toEqual({ ok: false });
    expect(res.statusCode).toBe(404);
    expect(res.body.error).toEqual({ code: 'NOT_FOUND', message: 'Upload not found' });
  });

  test('rethrows unexpected errors', async () => {
    r2.verifyUpload.mockRejectedValue(new Error('network down'));
    const res = fakeRes();

    await expect(verifyUserUpload(res, POST_KEY)).rejects.toThrow('network down');
    expect(res.statusCode).toBeNull();
  });
});
