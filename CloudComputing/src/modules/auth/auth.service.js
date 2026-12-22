const bcrypt = require('bcrypt');
const prisma = require('../../shared/prisma');
const { signToken } = require('../../shared/token');
const { normalizeEmail } = require('../../shared/normalize');

// Bcrypt hash for a dummy password, used to keep login timing similar when email is unknown.
const DUMMY_PASSWORD_HASH = '$2b$10$Xhw7nwFkzMoOsaZz5auko.5jLSmsSHkilOadWOiAUcuA6SxE2cbo2';

const signJwt = (payload) => signToken(payload);

const registerUser = async ({ username, email, password }) => {
  const hashedPassword = await bcrypt.hash(password, 10);
  try {
    const user = await prisma.user.create({
      data: { username, email: normalizeEmail(email), password: hashedPassword },
    });
    return { id: user.id, username: user.username, email: user.email };
  } catch (error) {
    if (error.code === 'P2002') return 'conflict';
    throw error;
  }
};

const findUserByEmail = (email) => {
  const normalized = normalizeEmail(email);
  if (!normalized) return null;
  return prisma.user.findUnique({ where: { email: normalized } });
};

const loginUser = async ({ email, password }) => {
  const user = await findUserByEmail(email);
  if (!user) {
    await bcrypt.compare(password ?? '', DUMMY_PASSWORD_HASH);
    return 'not_found';
  }

  const isPasswordValid = await bcrypt.compare(password ?? '', user.password);
  if (!isPasswordValid) return 'invalid';

  return { token: await signJwt({ id: user.id, email: user.email }) };
};

module.exports = { signJwt, registerUser, loginUser };
