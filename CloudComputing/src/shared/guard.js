const logger = require('./logger');
const { fail } = require('./response');
const { mapError } = require('./errors');

const guard = (label, message, handler) =>
  async (req, res) => {
    try {
      await handler(req, res);
    } catch (error) {
      const mapped = mapError(error);
      if (mapped) {
        logger.warn({ err: error }, label);
        return fail(res, mapped.status, mapped.code, mapped.message);
      }
      logger.error({ err: error }, label);
      return fail(res, 500, 'INTERNAL_ERROR', message);
    }
  };

module.exports = guard;
