package com.ifishy.ui.adapter.community.post

enum class VoteAction {
    UPVOTE,
    REMOVE_UPVOTE,
    DOWNVOTE,
    REMOVE_DOWNVOTE
}

fun resolveVoteAction(voteStatus: String?, tappedUpvote: Boolean): VoteAction = when {
    tappedUpvote && voteStatus == "upvote" -> VoteAction.REMOVE_UPVOTE
    tappedUpvote -> VoteAction.UPVOTE
    voteStatus == "downvote" -> VoteAction.REMOVE_DOWNVOTE
    else -> VoteAction.DOWNVOTE
}

object VoteErrorCodes {
    val DESYNC = setOf(
        "ALREADY_UPVOTED",
        "ALREADY_DOWNVOTED",
        "NOT_UPVOTED",
        "NOT_DOWNVOTED"
    )
}
