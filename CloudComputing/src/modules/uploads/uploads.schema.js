const { z } = require('zod');
const { PURPOSES } = require('../../shared/r2');
const { invalidTypeMessage } = require('../../shared/validation');

const presignSchema = z
  .object({
    purpose: z.enum(Object.keys(PURPOSES)),
    contentType: z
      .string({ error: invalidTypeMessage('contentType is required') })
      .min(1, 'contentType is required')
      .max(100, 'contentType is too long'),
    size: z.coerce
      .number({ error: invalidTypeMessage('size is required') })
      .int()
      .positive({ message: 'size must be a positive number of bytes' }),
  })
  .superRefine((data, ctx) => {
    const policy = PURPOSES[data.purpose];
    if (!policy.contentTypes.includes(data.contentType)) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ['contentType'],
        message: `contentType must be one of: ${policy.contentTypes.join(', ')}`,
      });
    }
    if (data.size > policy.maxSize) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ['size'],
        message: `size must not exceed ${Math.floor(policy.maxSize / (1024 * 1024))} MB`,
      });
    }
  });

const keyBodySchema = z.object({
  key: z
    .string({ error: invalidTypeMessage('key is required') })
    .min(1, 'key is required')
    .max(500, 'key is too long'),
});

module.exports = { presignSchema, keyBodySchema };
