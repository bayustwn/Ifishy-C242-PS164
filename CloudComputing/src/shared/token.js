const { randomUUID } = require('crypto');
const { SignJWT, jwtVerify } = require('jose');

const encoder = new TextEncoder();
const JWT_ALG = 'HS256';
const JWT_ISSUER = 'ifishy-api';
const JWT_AUDIENCE = 'ifishy-client';

const getSecret = () => {
  const secret = process.env.JWT_SECRET;
  if (!secret) throw new Error('JWT_SECRET is missing');
  return encoder.encode(secret);
};

const signToken = (payload, expiresIn = '2d') =>
  new SignJWT(payload)
    .setProtectedHeader({ alg: JWT_ALG })
    .setIssuedAt()
    .setIssuer(JWT_ISSUER)
    .setAudience(JWT_AUDIENCE)
    .setJti(randomUUID())
    .setExpirationTime(expiresIn)
    .sign(getSecret());

const verifyToken = async (token) => {
  const { payload } = await jwtVerify(token, getSecret(), {
    algorithms: [JWT_ALG],
    issuer: JWT_ISSUER,
    audience: JWT_AUDIENCE,
  });
  return payload;
};

module.exports = { JWT_ALG, JWT_ISSUER, JWT_AUDIENCE, signToken, verifyToken };
