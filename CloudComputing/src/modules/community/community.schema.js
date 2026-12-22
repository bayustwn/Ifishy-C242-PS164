const { z } = require('zod');
const { invalidTypeMessage } = require('../../shared/validation');

const MAX_POST_CONTENT = 5000;
const MAX_COMMENT_CONTENT = 2000;

const title = z
  .string({ error: invalidTypeMessage('Title is required') })
  .trim()
  .min(1, 'Title is required')
  .max(200, 'Title is too long');

const content = z
  .string({ error: invalidTypeMessage('Content is required') })
  .trim()
  .min(1, 'Content is required')
  .max(MAX_POST_CONTENT, 'Content is too long');

const commentContent = z
  .string({ error: invalidTypeMessage('Content is required') })
  .trim()
  .min(1, 'Content is required')
  .max(MAX_COMMENT_CONTENT, 'Comment is too long');

const replyContent = z
  .string({ error: invalidTypeMessage('Reply content is required') })
  .trim()
  .min(1, 'Reply content is required')
  .max(MAX_COMMENT_CONTENT, 'Reply is too long');

const imageKey = z
  .string()
  .min(1, 'Invalid imageKey')
  .max(500, 'imageKey is too long')
  .nullable()
  .optional();

const createPostSchema = z.object({ title, content, imageKey });

const updatePostSchema = z
  .object({ title: title.optional(), content: content.optional(), imageKey })
  .refine((body) => body.title !== undefined || body.content !== undefined || body.imageKey !== undefined, {
    message: 'No fields to update',
  });

const addCommentSchema = z.object({ content: commentContent });

const addReplySchema = z.object({ content: replyContent });

module.exports = {
  MAX_POST_CONTENT,
  MAX_COMMENT_CONTENT,
  createPostSchema,
  updatePostSchema,
  addCommentSchema,
  addReplySchema,
};
