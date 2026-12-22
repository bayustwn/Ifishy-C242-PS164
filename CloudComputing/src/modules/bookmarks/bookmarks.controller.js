const guard = require('../../shared/guard');
const { parsePagination } = require('../../shared/pagination');
const { parseRequest } = require('../../shared/validation');
const { ok, fail } = require('../../shared/response');
const bookmarkService = require('./bookmarks.service');
const { createBookmarkSchema, bookmarkIdSchema } = require('./bookmarks.schema');

const addBookmark = guard('Error handling bookmark', 'Failed to handle bookmark', async (req, res) => {
  const data = parseRequest(createBookmarkSchema, req.body, res, { message: 'Invalid input data' });
  if (!data) return;

  const outcome = await bookmarkService.addBookmark(req.user.id, data);
  if (outcome === 'not_found') {
    return fail(res, 404, 'NOT_FOUND', 'Item not found');
  }
  if (outcome === 'removed') {
    return ok(res, null, 'Bookmark removed successfully');
  }

  return ok(res, null, 'Bookmark added successfully', 201);
});

const removeBookmark = guard('Error removing bookmark', 'Failed to remove bookmark', async (req, res) => {
  const data = parseRequest(createBookmarkSchema, req.body, res, { message: 'Invalid input data' });
  if (!data) return;

  await bookmarkService.removeBookmark(req.user.id, data);
  return ok(res, null, 'Bookmark removed successfully');
});

const getBookmarks = guard('Error fetching bookmarks', 'Failed to retrieve bookmarks', async (req, res) => {
  const bookmarks = await bookmarkService.getBookmarks(req.user.id, parsePagination(req.query));
  return ok(res, bookmarks);
});

const getBookmarkById = guard('Error fetching bookmark', 'Failed to retrieve bookmark', async (req, res) => {
  const data = parseRequest(bookmarkIdSchema, req.params, res, { message: 'Bookmark ID is required' });
  if (!data) return;

  const bookmark = await bookmarkService.getBookmarkById(req.user.id, data.id);
  if (!bookmark) {
    return fail(res, 404, 'NOT_FOUND', 'Bookmark not found');
  }

  return ok(res, bookmark);
});

module.exports = { addBookmark, removeBookmark, getBookmarks, getBookmarkById };
