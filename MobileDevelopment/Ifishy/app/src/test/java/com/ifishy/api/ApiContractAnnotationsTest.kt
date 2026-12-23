package com.ifishy.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.PUT
import java.lang.reflect.Method

class ApiContractAnnotationsTest {

    @Test
    fun logout_matchesPostLogoutContract() {
        assertEndpoint("logout", "POST", "logout")
    }

    @Test
    fun deleteAccount_matchesDeleteDeleteContract() {
        assertEndpoint("deleteAccount", "DELETE", "delete")
    }

    @Test
    fun sharePost_matchesPostShareContract() {
        assertEndpoint("sharePost", "POST", "community/posts/{id}/share")
    }

    @Test
    fun removeUpvote_matchesDeleteUpvoteContract() {
        assertEndpoint("removeUpvote", "DELETE", "community/posts/{id}/upvote")
    }

    @Test
    fun removeDownVote_matchesDeleteDownvoteContract() {
        assertEndpoint("removeDownVote", "DELETE", "community/posts/{id}/downvote")
    }

    @Test
    fun updatePost_matchesPutCommunityPostContract() {
        assertEndpoint("updatePost", "PUT", "community/posts/{id}")
    }

    private fun assertEndpoint(methodName: String, httpMethod: String, path: String) {
        val method = endpointMethod(methodName)
        when (httpMethod) {
            "POST" -> {
                val annotation = method.getAnnotation(POST::class.java)
                assertNotNull("$methodName must be annotated with @POST", annotation)
                assertEquals(path, annotation!!.value)
                assertNull("$methodName must not also be annotated with @DELETE", method.getAnnotation(DELETE::class.java))
                assertNull("$methodName must not also be annotated with @PUT", method.getAnnotation(PUT::class.java))
            }
            "DELETE" -> {
                val annotation = method.getAnnotation(DELETE::class.java)
                assertNotNull("$methodName must be annotated with @DELETE", annotation)
                assertEquals(path, annotation!!.value)
                assertNull("$methodName must not also be annotated with @POST", method.getAnnotation(POST::class.java))
                assertNull("$methodName must not also be annotated with @PUT", method.getAnnotation(PUT::class.java))
            }
            "PUT" -> {
                val annotation = method.getAnnotation(PUT::class.java)
                assertNotNull("$methodName must be annotated with @PUT", annotation)
                assertEquals(path, annotation!!.value)
                assertNull("$methodName must not also be annotated with @POST", method.getAnnotation(POST::class.java))
                assertNull("$methodName must not also be annotated with @DELETE", method.getAnnotation(DELETE::class.java))
            }
            else -> error("Unsupported HTTP method: $httpMethod")
        }
    }

    private fun endpointMethod(methodName: String): Method =
        ApiService::class.java.declaredMethods.single { it.name == methodName }
}
