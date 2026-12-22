const { fail } = require('./response');

const firstIssueMessage = (parsed) => parsed.error.issues[0].message;

const invalidTypeMessage = (message) => (issue) =>
  (issue.code === 'invalid_type' ? message : undefined);

const parseRequest = (schema, input, res, options = {}) => {
  const parsed = schema.safeParse(input);
  if (parsed.success) return parsed.data;

  const {
    status = 400,
    code = 'VALIDATION_ERROR',
    message,
  } = options;
  fail(res, status, code, message ?? firstIssueMessage(parsed));
  return null;
};

firstIssueMessage.invalidTypeMessage = invalidTypeMessage;
firstIssueMessage.parseRequest = parseRequest;

module.exports = firstIssueMessage;
