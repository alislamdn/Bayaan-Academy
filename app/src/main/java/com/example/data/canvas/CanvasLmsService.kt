package com.example.data.canvas

import android.net.Uri
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class CanvasAssignmentDto(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "name") val name: String = "",
    @Json(name = "description") val description: String? = null,
    @Json(name = "due_at") val dueAt: String? = null,
    @Json(name = "points_possible") val pointsPossible: Double? = null,
    @Json(name = "html_url") val htmlUrl: String? = null
)

data class CanvasModuleItemDto(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "title") val title: String = "",
    @Json(name = "type") val type: String = "",
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "external_url") val externalUrl: String? = null
)

data class CanvasModuleDto(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "name") val name: String = "",
    @Json(name = "items") val items: List<CanvasModuleItemDto> = emptyList()
)

data class ParsedCanvasOrJoinLink(
    val classIdOrCode: String = "",
    val canvasCourseId: String = "",
    val canvasInstanceUrl: String = ""
)

interface CanvasApi {
    @GET("api/v1/courses/{courseId}/assignments")
    suspend fun getAssignments(
        @Path("courseId") courseId: String,
        @Header("Authorization") bearerAuth: String?,
        @Query("per_page") perPage: Int = 20
    ): List<CanvasAssignmentDto>

    @GET("api/v1/courses/{courseId}/modules")
    suspend fun getModules(
        @Path("courseId") courseId: String,
        @Header("Authorization") bearerAuth: String?,
        @Query("include[]") includeItems: String = "items",
        @Query("per_page") perPage: Int = 15
    ): List<CanvasModuleDto>
}

data class CanvasSyncedItem(
    val title: String,
    val description: String,
    val lessonContent: String,
    val isAssignment: Boolean,
    val resourceUrl: String,
    val dueDateLabel: String,
    val maxPoints: Long
)

object CanvasLmsClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun normalizeInstanceUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return "$withScheme/"
    }

    fun buildCanvasJoinDeepLink(
        classId: String,
        canvasCourseId: String = "",
        canvasInstanceUrl: String = ""
    ): String {
        val builder = Uri.Builder()
            .scheme("bayaanacademy")
            .authority("join")
            .appendQueryParameter("classId", classId)
        if (canvasCourseId.isNotBlank()) {
            builder.appendQueryParameter("courseId", canvasCourseId.trim())
        }
        if (canvasInstanceUrl.isNotBlank()) {
            builder.appendQueryParameter("canvasUrl", canvasInstanceUrl.trim())
        }
        return builder.build().toString()
    }

    fun parseCanvasOrJoinLink(rawInput: String): ParsedCanvasOrJoinLink {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ParsedCanvasOrJoinLink()

        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
        if (uri != null && !uri.scheme.isNullOrBlank()) {
            val classParam = uri.getQueryParameter("classId")
                ?: uri.getQueryParameter("join")
                ?: uri.getQueryParameter("code")
                ?: ""
            val courseParam = uri.getQueryParameter("courseId")
                ?: uri.getQueryParameter("course_id")
                ?: ""
            val canvasUrlParam = uri.getQueryParameter("canvasUrl").orEmpty()

            val segments = uri.pathSegments.orEmpty()
            val courseIdx = segments.indexOf("courses")
            val courseFromPath = if (courseIdx >= 0 && courseIdx + 1 < segments.size) {
                segments[courseIdx + 1]
            } else ""

            val resolvedCourse = courseParam.ifBlank { courseFromPath }
            val resolvedCanvasBase = canvasUrlParam.ifBlank {
                val host = uri.host.orEmpty()
                if (host.contains("instructure", ignoreCase = true) ||
                    host.contains("canvas", ignoreCase = true)
                ) {
                    "${uri.scheme}://$host"
                } else ""
            }
            return ParsedCanvasOrJoinLink(
                classIdOrCode = classParam.trim(),
                canvasCourseId = resolvedCourse.trim(),
                canvasInstanceUrl = resolvedCanvasBase.trim()
            )
        }

        // Plain Canvas numeric Course ID vs Bayaan class code
        return if (trimmed.all { it.isDigit() }) {
            ParsedCanvasOrJoinLink(canvasCourseId = trimmed)
        } else {
            ParsedCanvasOrJoinLink(classIdOrCode = trimmed)
        }
    }

    suspend fun fetchCourseContent(
        instanceUrl: String,
        courseId: String,
        apiToken: String
    ): Result<List<CanvasSyncedItem>> = withContext(Dispatchers.IO) {
        val baseUrl = normalizeInstanceUrl(instanceUrl)
        val cleanCourse = courseId.trim()
        if (baseUrl.isBlank() || cleanCourse.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid Canvas URL and Course ID."))
        }
        return@withContext try {
            val retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
            val api = retrofit.create(CanvasApi::class.java)
            val authHeader = apiToken.trim().takeIf { it.isNotEmpty() }?.let { "Bearer $it" }

            val assignments = runCatching { api.getAssignments(cleanCourse, authHeader) }.getOrNull().orEmpty()
            val modules = runCatching { api.getModules(cleanCourse, authHeader) }.getOrNull().orEmpty()

            if (assignments.isEmpty() && modules.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("No Canvas items returned. Verify your Canvas URL, Course ID, and API Access Token.")
                )
            }

            val synced = mutableListOf<CanvasSyncedItem>()
            assignments.take(15).forEach { dto ->
                val cleanDesc = stripHtml(dto.description.orEmpty()).ifBlank {
                    "Synced from Canvas Instructure assignment #${dto.id}."
                }
                synced += CanvasSyncedItem(
                    title = dto.name.ifBlank { "Canvas Assignment #${dto.id}" },
                    description = cleanDesc.take(400),
                    lessonContent = cleanDesc.take(2000),
                    isAssignment = true,
                    resourceUrl = dto.htmlUrl.orEmpty(),
                    dueDateLabel = dto.dueAt?.take(10) ?: "Canvas Due Date",
                    maxPoints = (dto.pointsPossible ?: 100.0).toLong().coerceIn(1L, 1000L)
                )
            }

            modules.take(6).forEach { mod ->
                mod.items.take(8).forEach { item ->
                    synced += CanvasSyncedItem(
                        title = "${mod.name}: ${item.title}".take(120),
                        description = "Canvas Instructure ${item.type} module item.",
                        lessonContent = "Module: ${mod.name}\nItem: ${item.title}\nType: ${item.type}",
                        isAssignment = item.type.equals("Assignment", ignoreCase = true),
                        resourceUrl = item.htmlUrl ?: item.externalUrl.orEmpty(),
                        dueDateLabel = "Canvas Module",
                        maxPoints = 100L
                    )
                }
            }
            Result.success(synced)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Canvas sync failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    private fun stripHtml(raw: String): String =
        raw.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()
}
