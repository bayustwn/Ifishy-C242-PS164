const guard = require('../../shared/guard');
const { parseRequest } = require('../../shared/validation');
const { parsePagination } = require('../../shared/pagination');
const { ok, fail } = require('../../shared/response');
const r2 = require('../../shared/r2');
const scanService = require('./scan.service');
const { saveScanSchema, scanUserIdSchema } = require('./scan.schema');

const saveScanHistory = guard('Error saat menyimpan scan history', 'Terjadi kesalahan pada server.', async (req, res) => {
  const data = parseRequest(saveScanSchema, req.body ?? {}, res);
  if (!data) return;

  if (!r2.isOwnedKey(data.imageKey, 'scan', req.user.id)) {
    return fail(res, 400, 'VALIDATION_ERROR', 'Invalid imageKey');
  }

  try {
    await r2.verifyUpload(data.imageKey);
  } catch {
    return fail(res, 400, 'VALIDATION_ERROR', 'Upload not found or invalid');
  }

  const history = await scanService.saveScanHistory(req.user.id, {
    fishImage: data.imageKey,
    disease: data.disease,
    confidence: data.confidence,
    description: data.description,
    treatment: data.treatment,
    validation: data.validation,
  });

  return ok(res, history, 'Riwayat scan berhasil disimpan!', 201);
});

const getScanHistoryById = guard('Error saat mengambil scan history', 'Gagal mengambil scan history.', async (req, res) => {
  const data = parseRequest(scanUserIdSchema, req.params, res, { message: 'User ID diperlukan!' });
  if (!data) return;

  if (data.userId !== req.user.id) {
    return fail(res, 403, 'FORBIDDEN', 'You can only view your own scan history');
  }

  const histories = await scanService.getScanHistoriesByUserId(
    data.userId,
    parsePagination(req.query),
  );
  return ok(res, histories, 'Scan history berhasil diambil!');
});

module.exports = { saveScanHistory, getScanHistoryById };
