const express = require('express');
const { authLimit } = require('../../shared/rateLimit');
const { authenticateToken } = require('../../middleware/auth');
const { registerUser, loginUser, logoutUser } = require('./auth.controller');

const router = express.Router();

const AUTH_LIMIT_MESSAGE = 'Too many login/register attempts, try again later';

router.post('/register', authLimit(AUTH_LIMIT_MESSAGE), registerUser);
router.post('/login', authLimit(AUTH_LIMIT_MESSAGE), loginUser);
router.post('/logout', authenticateToken, logoutUser);

module.exports = router;
