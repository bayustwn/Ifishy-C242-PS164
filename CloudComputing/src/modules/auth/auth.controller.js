const guard = require('../../shared/guard');
const { parseRequest } = require('../../shared/validation');
const { ok, fail } = require('../../shared/response');
const { revokeToken } = require('../../shared/revocation');
const authService = require('./auth.service');
const { registerSchema, loginSchema } = require('./auth.schema');

const registerUser = guard('Error in registerUser', 'Failed to create user', async (req, res) => {
  const data = parseRequest(registerSchema, req.body, res);
  if (!data) return;

  const user = await authService.registerUser(data);
  if (user === 'conflict') {
    return fail(res, 409, 'CONFLICT', 'Email or username is already registered');
  }

  return ok(res, user, 'User successfully registered!', 201);
});

const loginUser = guard('Error in loginUser', 'Failed to login', async (req, res) => {
  const data = parseRequest(loginSchema, req.body, res, { message: 'Invalid input data' });
  if (!data) return;

  const result = await authService.loginUser(data);

  if (result === 'not_found' || result === 'invalid') {
    return fail(res, 401, 'INVALID_CREDENTIALS', 'Invalid credentials');
  }

  return ok(res, { token: result.token }, 'Login successful');
});

const logoutUser = guard('Error in logoutUser', 'Failed to logout', async (req, res) => {
  await revokeToken(req.user);
  return ok(res, null, 'Logout successful');
});

module.exports = { registerUser, loginUser, logoutUser };
