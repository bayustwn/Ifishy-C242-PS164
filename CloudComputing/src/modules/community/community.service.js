const prisma = require('../../shared/prisma');
const { isUuid } = require('../../shared/id');
const logger = require('../../shared/logger');
const { publicUrl } = require('../../shared/r2');
const { sliceArgs } = require('../../shared/pagination');

const COMMENT_PREVIEW_LIMIT = 50;

const minutesAgo = (createdAt) => {
  const timestamp = new Date(createdAt).getTime();
  if (!Number.isFinite(timestamp)) return 'just now';
  const minutes = Math.max(0, Math.floor((Date.now() - timestamp) / 60000));
  if (minutes < 1) return 'just now';
  if (minutes === 1) return '1 minute ago';
  return `${minutes} minutes ago`;
};

const profilePictures = async (userIds) => {
  const uniqueIds = [...new Set(userIds)];
  try {
    const rows = await prisma.user.findMany({
      where: { id: { in: uniqueIds } },
      select: { id: true, profilePhoto: true },
    });
    const pictureMap = new Map();
    for (const row of rows) pictureMap.set(row.id, publicUrl(row.profilePhoto) || '');
    return pictureMap;
  } catch (error) {
    logger.error({ err: error }, 'Error getting profile pictures from database');
    return new Map();
  }
};

const createPost = async (userId, { title, content }, imageUrl = null) => {
  const created = await prisma.post.create({
    data: { userId, title, content, imageUrl },
  });
  return created.id;
};

const findPostByIdAndUser = (postId, userId) =>
  prisma.post.findFirst({ where: { id: postId, userId } });

const updatePost = async (postId, userId, { title, content }, imageUrl) => {
  const data = {};
  if (title !== undefined) data.title = title;
  if (content !== undefined) data.content = content;
  if (imageUrl !== undefined) data.imageUrl = imageUrl;

  await prisma.post.update({ where: { id: postId }, data });
  return 'ok';
};

const POST_SELECT = {
  id: true,
  title: true,
  content: true,
  imageUrl: true,
  createdAt: true,
  userId: true,
  user: { select: { username: true } },
  _count: { select: { comments: true } },
};

const toPostCore = (p) => ({
  id: p.id,
  title: p.title,
  content: p.content,
  image_url: publicUrl(p.imageUrl),
  created_at: p.createdAt,
  user_id: p.userId,
  username: p.user.username,
});

const aggregateVotes = (voteGroups) => {
  const likeCounts = {};
  const voteCounts = {};
  for (const group of voteGroups) {
    const n = Number(group._count._all);
    voteCounts[group.postId] = (voteCounts[group.postId] ?? 0) + n;
    if (group.voteType === 'upvote') likeCounts[group.postId] = n;
  }
  return { likeCounts, voteCounts };
};

const toCommentPreview = (comment) => ({
  id: comment.id,
  content: comment.content,
  created_at: comment.createdAt,
  username: comment.user.username,
  post_id: comment.postId,
  timeSinceCommented: minutesAgo(comment.createdAt),
});

const getPosts = async (userId, opts = {}) => {
  const posts = await prisma.post.findMany({
    orderBy: { createdAt: 'desc' },
    select: POST_SELECT,
    ...sliceArgs(opts),
  });

  const postIds = posts.map((p) => p.id);
  if (postIds.length === 0) return [];

  const voteGroups = await prisma.postVote.groupBy({
    by: ['postId', 'voteType'],
    _count: { _all: true },
    where: { postId: { in: postIds } },
  });
  const shareGroups = await prisma.share.groupBy({ by: ['postId'], _count: { _all: true }, where: { postId: { in: postIds } } });
  const myVotes = await prisma.postVote.findMany({
    where: { userId, postId: { in: postIds } },
    select: { postId: true, voteType: true },
  });

  const { likeCounts, voteCounts } = aggregateVotes(voteGroups);
  const shareCounts = {};
  for (const group of shareGroups) shareCounts[group.postId] = Number(group._count._all);
  const myVoteStatus = {};
  for (const vote of myVotes) myVoteStatus[vote.postId] = vote.voteType;

  const commentGroups = await Promise.all(postIds.map((postId) => prisma.comment.findMany({
    where: { postId },
    orderBy: { createdAt: 'asc' },
    take: COMMENT_PREVIEW_LIMIT,
    select: { id: true, content: true, createdAt: true, postId: true, user: { select: { username: true } } },
  })));
  const commentsByPost = {};
  for (const comment of commentGroups.flat()) {
    (commentsByPost[comment.postId] ??= []).push(toCommentPreview(comment));
  }

  return posts.map((p) => {
    const postComments = commentsByPost[p.id] ?? [];
    return {
      ...toPostCore(p),
      likeCount: likeCounts[p.id] ?? 0,
      shareCount: shareCounts[p.id] ?? 0,
      voteCount: voteCounts[p.id] ?? 0,
      voteStatus: myVoteStatus[p.id] ?? null,
      commentCount: Number(p._count?.comments ?? postComments.length),
      comments: postComments,
      timeSincePosted: minutesAgo(p.createdAt),
    };
  });
};

const getPostById = async (postId, userId) => {
  const post = await prisma.post.findFirst({
    where: { id: postId },
    select: POST_SELECT,
  });
  if (!post) return null;

  const [comments, voteGroups, shareCount, myVote] = await Promise.all([
    prisma.comment.findMany({
      where: { postId },
      orderBy: { createdAt: 'asc' },
      take: COMMENT_PREVIEW_LIMIT,
      select: { id: true, content: true, createdAt: true, user: { select: { username: true } } },
    }),
    prisma.postVote.groupBy({ by: ['voteType'], _count: { _all: true }, where: { postId } }),
    prisma.share.count({ where: { postId } }),
    userId
      ? prisma.postVote.findFirst({ where: { postId, userId }, select: { voteType: true } })
      : Promise.resolve(null),
  ]);

  let likeCount = 0;
  let voteCount = 0;
  for (const group of voteGroups) {
    const count = Number(group._count._all);
    voteCount += count;
    if (group.voteType === 'upvote') likeCount += count;
  }

  return {
    ...toPostCore(post),
    comments: comments.map((c) => ({
      id: c.id,
      content: c.content,
      created_at: c.createdAt,
      username: c.user.username,
      timeSinceCommented: minutesAgo(c.createdAt),
    })),
    likeCount,
    shareCount,
    voteCount,
    voteStatus: myVote?.voteType ?? null,
    commentCount: Number(post._count?.comments ?? comments.length),
    timeSincePosted: minutesAgo(post.createdAt),
  };
};

const addShareToPost = async (postId, userId) => {
  try {
    return await prisma.$transaction(async (tx) => {
      const existingShare = await tx.share.findFirst({ where: { postId, userId } });
      if (existingShare) return 'already_shared';

      await tx.share.create({ data: { postId, userId } });
      return 'ok';
    });
  } catch (error) {
    if (error.code === 'P2002') return 'already_shared';
    if (error.code === 'P2003') return 'post_not_found';
    throw error;
  }
};

const addComment = async (postId, userId, content) => {
  try {
    await prisma.comment.create({ data: { postId, userId, content } });
    return 'ok';
  } catch (error) {
    if (error.code === 'P2003') return 'post_not_found';
    throw error;
  }
};

const toReplyShape = (r) => ({
  id: r.id,
  content: r.content,
  created_at: r.createdAt,
  username: r.user.username,
});

const getComments = async (postId, userId, opts = {}) => {
  const comments = await prisma.comment.findMany({
    where: { postId },
    orderBy: { createdAt: 'asc' },
    select: {
      id: true, content: true, createdAt: true, userId: true, user: { select: { username: true } },
      _count: { select: { likes: true } },
    },
    ...sliceArgs(opts),
  });

  const commentIds = comments.map((c) => c.id);
  const replies = commentIds.length
    ? await prisma.reply.findMany({
        where: { parentCommentId: { in: commentIds } },
        orderBy: { createdAt: 'asc' },
        select: { id: true, content: true, createdAt: true, parentCommentId: true, userId: true, user: { select: { username: true } } },
      })
    : [];

  const myLikes = commentIds.length
    ? await prisma.like.findMany({ where: { userId, commentId: { in: commentIds } }, select: { commentId: true } })
    : [];
  const likedSet = new Set(myLikes.map((l) => l.commentId));

  const pictureMap = await profilePictures([
    ...comments.map((c) => c.userId),
    ...replies.map((r) => r.userId),
  ]);

  const repliesByComment = {};
  for (const reply of replies) {
    (repliesByComment[reply.parentCommentId] ??= []).push({
      ...toReplyShape(reply),
      profilePicture: pictureMap.get(reply.userId) ?? '',
      timeSinceReplied: minutesAgo(reply.createdAt),
    });
  }

  return comments.map((c) => ({
    id: c.id,
    content: c.content,
    created_at: c.createdAt,
    user_id: c.userId,
    username: c.user.username,
    profilePicture: pictureMap.get(c.userId) ?? '',
    timeSinceCommented: minutesAgo(c.createdAt),
    likeCount: Number(c._count.likes),
    userLiked: likedSet.has(c.id),
    replies: repliesByComment[c.id] ?? [],
  }));
};

const getCommentsById = async (commentId, userId) => {
  const comment = await prisma.comment.findFirst({
    where: { id: commentId },
    select: {
      id: true, content: true, createdAt: true, userId: true, user: { select: { username: true } },
      _count: { select: { likes: true } },
    },
  });
  if (!comment) return null;

  const replies = await prisma.reply.findMany({
    where: { parentCommentId: commentId },
    orderBy: { createdAt: 'asc' },
    select: { id: true, content: true, createdAt: true, userId: true, user: { select: { username: true } } },
  });

  const replyIds = replies.map((r) => r.id);
  const countGroups = replyIds.length
    ? await prisma.like.groupBy({ by: ['commentId'], _count: { _all: true }, where: { commentId: { in: replyIds } } })
    : [];
  const replyLikeCounts = new Map();
  for (const group of countGroups) replyLikeCounts.set(group.commentId, Number(group._count._all));

  const myLikes = await prisma.like.findMany({
    where: { userId, commentId: { in: [commentId, ...replyIds] } },
    select: { commentId: true },
  });
  const likedSet = new Set(myLikes.map((l) => l.commentId));

  const pictureMap = await profilePictures([comment.userId, ...replies.map((r) => r.userId)]);

  return {
    id: comment.id,
    content: comment.content,
    created_at: comment.createdAt,
    username: comment.user.username,
    profilePicture: pictureMap.get(comment.userId) ?? '',
    timeSinceCommented: minutesAgo(comment.createdAt),
    likeCount: Number(comment._count.likes),
    userLiked: likedSet.has(comment.id),
    replies: replies.map((reply) => ({
      ...toReplyShape(reply),
      profilePicture: pictureMap.get(reply.userId) ?? '',
      timeSinceReplied: minutesAgo(reply.createdAt),
      likeCount: replyLikeCounts.get(reply.id) ?? 0,
      userLiked: likedSet.has(reply.id),
    })),
  };
};

const addReplyToComment = async (commentId, userId, content) => {
  try {
    await prisma.reply.create({ data: { parentCommentId: commentId, userId, content } });
    return 'ok';
  } catch (error) {
    if (error.code === 'P2003') return 'comment_not_found';
    throw error;
  }
};

const addLikeToComment = async (commentId, userId) => {
  try {
    return await prisma.$transaction(async (tx) => {
      const existingLike = await tx.like.findUnique({
        where: { commentId_userId: { commentId, userId } },
        select: { id: true },
      });
      if (existingLike) return 'already_liked';

      await tx.like.create({ data: { commentId, userId } });
      return 'ok';
    });
  } catch (error) {
    if (error.code === 'P2002') return 'already_liked';
    if (error.code === 'P2003') return 'comment_not_found';
    throw error;
  }
};

const removeLikeFromComment = async (commentId, userId) => {
  if (!isUuid(commentId)) return 'not_liked';
  return prisma.$transaction(async (tx) => {
    const existingLike = await tx.like.findUnique({
      where: { commentId_userId: { commentId, userId } },
      select: { id: true },
    });
    if (!existingLike) return 'not_liked';

    const deleted = await tx.like.deleteMany({ where: { commentId, userId } });
    return deleted.count === 0 ? 'not_liked' : 'ok';
  });
};

const getLikedCommentsByUser = async (userId, opts = {}) => {
  const rows = await prisma.like.findMany({
    where: { userId },
    orderBy: { comment: { createdAt: 'desc' } },
    ...sliceArgs(opts),
    select: {
      createdAt: true,
      comment: {
        select: {
          id: true, content: true, createdAt: true,
          _count: { select: { likes: true } },
          post: { select: { id: true, title: true } },
        },
      },
    },
  });

  return rows.map(({ comment, createdAt }) => ({
    id: comment.id,
    content: comment.content,
    created_at: comment.createdAt,
    like_count: Number(comment._count.likes),
    post_title: comment.post.title,
    post_id: comment.post.id,
    timeSinceLiked: minutesAgo(createdAt),
  }));
};

const findVote = (postId, userId) =>
  prisma.postVote.findFirst({
    where: { postId, userId },
    select: { voteType: true },
  });

const voteOnPost = async (postId, userId, voteType) => {
  const already = voteType === 'upvote' ? 'already_upvoted' : 'already_downvoted';

  try {
    return await prisma.$transaction(async (tx) => {
      const existingVote = await tx.postVote.findFirst({
        where: { postId, userId },
        select: { voteType: true },
      });
      if (existingVote?.voteType === voteType) return already;
      if (existingVote) {
        await tx.postVote.deleteMany({ where: { postId, userId } });
      }

      await tx.postVote.create({ data: { postId, userId, voteType } });
      return 'ok';
    });
  } catch (error) {
    if (error.code === 'P2002') return already;
    if (error.code === 'P2003') return 'post_not_found';
    throw error;
  }
};

const addUpvoteToPost = (postId, userId) => voteOnPost(postId, userId, 'upvote');

const addDownvoteToPost = (postId, userId) => voteOnPost(postId, userId, 'downvote');

const getVoteStatusById = async (postId, userId) => {
  if (!isUuid(postId)) return 'no vote';
  const existingVote = await findVote(postId, userId);
  return existingVote ? existingVote.voteType : 'no vote';
};

const removeVoteFromPost = async (postId, userId, type) => {
  if (!isUuid(postId)) return `not_${type}`;
  return prisma.$transaction(async (tx) => {
    const existingVote = await tx.postVote.findFirst({
      where: { postId, userId },
      select: { voteType: true },
    });
    if (!existingVote || existingVote.voteType !== type) return `not_${type}`;

    const deleted = await tx.postVote.deleteMany({ where: { postId, userId } });
    return deleted.count === 0 ? `not_${type}` : 'ok';
  });
};

module.exports = {
  COMMENT_PREVIEW_LIMIT,
  minutesAgo,
  createPost,
  findPostByIdAndUser,
  updatePost,
  getPosts,
  getPostById,
  addShareToPost,
  addComment,
  getComments,
  getCommentsById,
  addReplyToComment,
  addLikeToComment,
  removeLikeFromComment,
  getLikedCommentsByUser,
  addUpvoteToPost,
  addDownvoteToPost,
  getVoteStatusById,
  removeUpvoteFromPost: (postId, userId) => removeVoteFromPost(postId, userId, 'upvote'),
  removeDownvoteFromPost: (postId, userId) => removeVoteFromPost(postId, userId, 'downvote'),
};
