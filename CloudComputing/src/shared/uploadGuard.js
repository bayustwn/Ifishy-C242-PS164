const r2 = require('./r2');
const { fail } = require('./response');

const isUploadNotFound = (error) =>
  error?.name === 'NotFound' || error?.$metadata?.httpStatusCode === 404;

const ensureOwnedUpload = async (key, purpose, userId) => {
  if (!r2.isOwnedKey(key, purpose, userId)) {
    return { ok: false, error: 'Invalid imageKey' };
  }

  try {
    await r2.verifyUpload(key);
    return { ok: true };
  } catch {
    return { ok: false, error: 'Upload not found or invalid' };
  }
};

const validateOwnedUpload = async (res, key, purpose, userId) => {
  const result = await ensureOwnedUpload(key, purpose, userId);
  if (result.ok) return true;

  fail(res, 400, 'VALIDATION_ERROR', result.error);
  return false;
};

const ensureUserUploadKey = (res, key, userId) => {
  const info = r2.parseKey(key);
  if (!info) {
    fail(res, 400, 'VALIDATION_ERROR', 'Invalid upload key');
    return null;
  }
  if (info.userId !== userId) {
    fail(res, 403, 'FORBIDDEN', 'Upload does not belong to this user');
    return null;
  }
  return info;
};

const verifyUserUpload = async (res, key) => {
  try {
    const upload = await r2.verifyUpload(key);
    return { ok: true, upload };
  } catch (error) {
    if (error.code === 'INVALID_KEY') {
      fail(res, 400, 'VALIDATION_ERROR', 'Invalid upload key');
      return { ok: false };
    }
    if (error.code === 'INVALID_UPLOAD') {
      fail(res, 400, 'VALIDATION_ERROR', error.message);
      return { ok: false };
    }
    if (isUploadNotFound(error)) {
      fail(res, 404, 'NOT_FOUND', 'Upload not found');
      return { ok: false };
    }
    throw error;
  }
};

module.exports = {
  isUploadNotFound,
  ensureOwnedUpload,
  validateOwnedUpload,
  ensureUserUploadKey,
  verifyUserUpload,
};
