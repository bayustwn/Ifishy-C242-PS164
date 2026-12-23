package com.ifishy.data.model

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.ifishy.data.model.bookmark.BookmarkResponse
import com.ifishy.data.model.comments.CommentsResponse
import com.ifishy.data.model.community.request.CreatePostRequest
import com.ifishy.data.model.community.request.UpdatePostRequest
import com.ifishy.data.model.community.response.AddPostResponse
import com.ifishy.data.model.community.response.CommunityResponse
import com.ifishy.data.model.profile.request.UpdatePhotoProfileRequest
import com.ifishy.data.model.profile.response.ProfileResponse
import com.ifishy.data.model.profile.response.UpdatePhotoProfileResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ContractModelsTest {

    private lateinit var gson: Gson

    @Before
    fun setUp() {
        gson = Gson()
    }

    @Test
    fun createPostRequest_serializesJsonBody() {
        val json = JsonParser.parseString(
            gson.toJson(
                CreatePostRequest(
                    title = "Judul",
                    content = "Isi postingan",
                    imageKey = "posts/user-id/post-id.jpg"
                )
            )
        ).asJsonObject

        assertEquals(setOf("title", "content", "imageKey"), json.keySet())
        assertEquals("Judul", json.get("title").asString)
        assertEquals("Isi postingan", json.get("content").asString)
        assertEquals("posts/user-id/post-id.jpg", json.get("imageKey").asString)
    }

    @Test
    fun addPostResponse_parsesUuidPostIdFromData() {
        val json = """
            {
                "success": true,
                "data": { "postId": "a6d0a9b3-4f3f-4b6a-9c2c-8e0a1b2c3d4e" },
                "message": "Post created successfully!"
            }
        """.trimIndent()

        val response = gson.fromJson(json, AddPostResponse::class.java)

        assertEquals(true, response.success)
        assertEquals("a6d0a9b3-4f3f-4b6a-9c2c-8e0a1b2c3d4e", response.data?.postId)
    }

    @Test
    fun updatePhotoProfileRequest_serializesImageKey() {
        val json = JsonParser.parseString(
            gson.toJson(UpdatePhotoProfileRequest("avatars/user-id/avatar-id.jpg"))
        ).asJsonObject

        assertEquals(setOf("imageKey"), json.keySet())
        assertEquals("avatars/user-id/avatar-id.jpg", json.get("imageKey").asString)
    }

    @Test
    fun updatePostRequest_serializesImageKeyWhenReplacementProvided() {
        val json = JsonParser.parseString(
            gson.toJson(
                UpdatePostRequest(
                    title = "Judul baru",
                    content = "Isi baru",
                    imageKey = "posts/user-id/new.jpg"
                )
            )
        ).asJsonObject

        assertEquals(setOf("title", "content", "imageKey"), json.keySet())
        assertEquals("Judul baru", json.get("title").asString)
        assertEquals("Isi baru", json.get("content").asString)
        assertEquals("posts/user-id/new.jpg", json.get("imageKey").asString)
    }

    @Test
    fun updatePostRequest_omitsImageKeyWhenNoReplacementProvided() {
        val json = JsonParser.parseString(
            gson.toJson(UpdatePostRequest(title = "Judul baru", content = "Isi baru"))
        ).asJsonObject

        assertEquals(setOf("title", "content"), json.keySet())
        assertEquals("Judul baru", json.get("title").asString)
        assertEquals("Isi baru", json.get("content").asString)
        assertFalse(json.has("imageKey"))
    }

    @Test
    fun profileAndPhotoResponses_parseUuidAndResolvedMedia() {
        val profileJson = """
            {
                "success": true,
                "data": {
                    "id": "7b86ce1b-2c82-4cc3-b49b-f87ece08398b",
                    "username": "tester",
                    "email": "tester@ifishy.com",
                    "profile_photo": "https://media.example.com/avatars/user-id/avatar-id.jpg"
                },
                "message": "User profile retrieved successfully"
            }
        """.trimIndent()
        val profile = gson.fromJson(profileJson, ProfileResponse::class.java)

        assertEquals("7b86ce1b-2c82-4cc3-b49b-f87ece08398b", profile.profile?.id)
        assertEquals(
            "https://media.example.com/avatars/user-id/avatar-id.jpg",
            profile.profile?.profilePhoto
        )

        val photoJson = """
            {
                "success": true,
                "data": { "imageUrl": "https://media.example.com/avatars/user-id/avatar-id.jpg" },
                "message": "Profile photo updated successfully!"
            }
        """.trimIndent()
        val photo = gson.fromJson(photoJson, UpdatePhotoProfileResponse::class.java)

        assertEquals(
            "https://media.example.com/avatars/user-id/avatar-id.jpg",
            photo.data?.imageUrl
        )
    }

    @Test
    fun listResponses_parseDataWrappersAndUuidIds() {
        val bookmarksJson = """
            {
                "success": true,
                "data": [
                    {
                        "id": "11111111-1111-4111-8111-111111111111",
                        "type": "post",
                        "item_id": "22222222-2222-4222-8222-222222222222",
                        "title": "Post",
                        "created_at": "2026-12-23T08:00:00.000Z"
                    }
                ],
                "message": "Bookmarks retrieved"
            }
        """.trimIndent()
        val bookmarks = gson.fromJson(bookmarksJson, BookmarkResponse::class.java)
        assertEquals(1, bookmarks.bookmarks?.size)
        assertEquals("22222222-2222-4222-8222-222222222222", bookmarks.bookmarks?.single()?.itemId)

        val commentsJson = """
            {
                "success": true,
                "data": [
                    {
                        "id": "33333333-3333-4333-8333-333333333333",
                        "content": "Komentar",
                        "created_at": "2026-12-23T08:00:00.000Z",
                        "username": "tester",
                        "profilePicture": "https://media.example.com/avatars/avatar.jpg",
                        "timeSinceCommented": "just now",
                        "likeCount": 0,
                        "userLiked": false,
                        "replies": []
                    }
                ],
                "message": "Comments retrieved"
            }
        """.trimIndent()
        val comments = gson.fromJson(commentsJson, CommentsResponse::class.java)
        assertEquals("33333333-3333-4333-8333-333333333333", comments.comments?.single()?.id)

        val postsJson = """
            {
                "success": true,
                "data": [
                    {
                        "id": "44444444-4444-4444-8444-444444444444",
                        "user_id": "55555555-5555-4555-8555-555555555555",
                        "title": "Post",
                        "content": "Isi",
                        "image_url": "https://media.example.com/posts/post.jpg",
                        "created_at": "2026-12-23T08:00:00.000Z",
                        "username": "tester",
                        "likeCount": 0,
                        "shareCount": 0,
                        "voteCount": 0,
                        "voteStatus": null,
                        "timeSincePosted": "just now",
                        "comments": []
                    }
                ],
                "message": "Posts retrieved"
            }
        """.trimIndent()
        val posts = gson.fromJson(postsJson, CommunityResponse::class.java)
        val post = posts.posts?.single()
        assertEquals("44444444-4444-4444-8444-444444444444", post?.id)
        assertEquals("55555555-5555-4555-8555-555555555555", post?.userId)
        assertNull(post?.voteStatus)
    }
}
