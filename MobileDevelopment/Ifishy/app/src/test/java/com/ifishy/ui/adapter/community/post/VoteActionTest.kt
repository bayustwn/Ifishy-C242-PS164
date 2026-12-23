package com.ifishy.ui.adapter.community.post

import org.junit.Assert.assertEquals
import org.junit.Test

class VoteActionTest {

    @Test
    fun upvoteTap_addsOrSwitchesVoteAndRemovesOnlyCurrentUpvote() {
        assertEquals(VoteAction.UPVOTE, resolveVoteAction(null, true))
        assertEquals(VoteAction.UPVOTE, resolveVoteAction("downvote", true))
        assertEquals(VoteAction.REMOVE_UPVOTE, resolveVoteAction("upvote", true))
    }

    @Test
    fun downvoteTap_addsOrSwitchesVoteAndRemovesOnlyCurrentDownvote() {
        assertEquals(VoteAction.DOWNVOTE, resolveVoteAction(null, false))
        assertEquals(VoteAction.DOWNVOTE, resolveVoteAction("upvote", false))
        assertEquals(VoteAction.REMOVE_DOWNVOTE, resolveVoteAction("downvote", false))
    }
}
