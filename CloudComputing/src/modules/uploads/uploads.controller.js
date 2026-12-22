const guard = require('../../shared/guard');
const { parseRequest } = require('../../shared/validation');
const { ok, fail } = require('../../shared/response');
const r2 = require('../../shared/r2');
const {
  isUploadNotFound,
  ensureUserUploadKey,
  verifyUserUpload,
} = require('../../shared/uploadGuard');
const uploadsService = require('./uploads.service');
const { presignSchema, keyBodySchema } = require('./uploads.schema');

const storageUnavailable = (res) =>
  fail(res, 503, 'STORAGE_UNAVAILABLE', 'Object storage is not configured');

const presignUpload = guard('Error creating upload URL', 'Failed to create upload URL', async (req, res) => {
  if (!r2.isConfigured()) return storageUnavailable(res);

  const data = parseRequest(presignSchema, req.body ?? {}, res);
  if (!data) return;

  const upload = await r2.presignUpload({ ...data, userId: req.user.id });
  return ok(res, upload, 'Upload URL created');
});

const completeUpload = guard('Error verifying upload', 'Failed to verify upload', async (req, res) => {
  if (!r2.isConfigured()) return storageUnavailable(res);

  const data = parseRequest(keyBodySchema, req.body ?? {}, res);
  if (!data) return;

  if (!ensureUserUploadKey(res, data.key, req.user.id)) return;

  const verified = await verifyUserUpload(res, data.key);
  if (!verified.ok) return;

  const url = await r2.resolveMediaUrl(data.key);
  return ok(
    res,
    { key: data.key, url, contentType: verified.upload.contentType, size: verified.upload.size },
    'Upload verified',
  );
});

const deleteUpload = guard('Error deleting upload', 'Failed to delete upload', async (req, res) => {
  if (!r2.isConfigured()) return storageUnavailable(res);

  const data = parseRequest(keyBodySchema, req.body ?? {}, res);
  if (!data) return;

  if (!ensureUserUploadKey(res, data.key, req.user.id)) return;

  const usage = await uploadsService.findUsage(data.key);
  if (usage) {
    return fail(res, 409, 'CONFLICT', `Upload is still used by ${usage}`);
  }

  try {
    await r2.deleteObject(data.key);
  } catch (error) {
    if (isUploadNotFound(error)) {
      return fail(res, 404, 'NOT_FOUND', 'Upload not found');
    }
    throw error;
  }

  return ok(res, null, 'Upload deleted');
});

module.exports = { presignUpload, completeUpload, deleteUpload };
