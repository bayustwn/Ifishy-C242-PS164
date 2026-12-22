const firstIssueMessage = (parsed) => parsed.error.issues[0].message;

const invalidTypeMessage = (message) => (issue) =>
  (issue.code === 'invalid_type' ? message : undefined);

firstIssueMessage.invalidTypeMessage = invalidTypeMessage;

module.exports = firstIssueMessage;
