const express = require('express');
const { authenticateToken } = require('../../middleware/auth');
const { presignUpload, completeUpload, deleteUpload } = require('./uploads.controller');
const { uploadLimit } = require('../../shared/rateLimit');

const router = express.Router();

const UPLOAD_LIMIT_MESSAGE = 'Too many upload requests, try again later';

router.post(
  '/uploads/presign',
  authenticateToken,
  uploadLimit(UPLOAD_LIMIT_MESSAGE),
  presignUpload,
);
router.post('/uploads/complete', authenticateToken, completeUpload);
router.delete('/uploads', authenticateToken, deleteUpload);

module.exports = router;
