const { z } = require('zod');
const { invalidTypeMessage } = require('../../shared/validation');

const newPasswordField = z.union([
  z.literal(''),
  z.string().min(8, 'newPassword must be at least 8 characters').max(128, 'newPassword is too long'),
]);

const updateUserSchema = z
  .object({
    username: z.string().trim().min(3, 'username must be at least 3 characters').max(100, 'username is too long').optional(),
    email: z.string().trim().toLowerCase().email('email is invalid').max(150, 'email is too long').optional(),
    password: z.string().max(128, 'password is too long').optional(),
    newPassword: newPasswordField.optional(),
  })
  .superRefine((data, ctx) => {
    if (data.newPassword && !data.password) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ['password'],
        message: 'password is required when setting newPassword',
      });
    }
    if (data.password && !data.newPassword) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ['newPassword'],
        message: 'newPassword is required when providing password',
      });
    }
  });

const photoKeySchema = z.object({
  imageKey: z
    .string({ error: invalidTypeMessage('imageKey is required') })
    .min(1, 'imageKey is required')
    .max(500, 'imageKey is too long'),
});

const emailParamsSchema = z.object({
  email: z.string().trim().toLowerCase().email(),
});

module.exports = { updateUserSchema, photoKeySchema, emailParamsSchema };
