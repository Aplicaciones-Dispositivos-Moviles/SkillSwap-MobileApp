package com.innovify.skillswap.finaldemonstration.infrastructure

import com.innovify.skillswap.finaldemonstration.domain.FinalDemonstration
import com.innovify.skillswap.finaldemonstration.domain.StartDemonstrationRequest
import com.innovify.skillswap.shared.infrastructure.network.RetrofitClient
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface FinalDemonstrationApi {

    // Inicia ahora la demostración final de una ruta completada; el backend asigna un Verificador y devuelve
    // startedAt, dueAt (3 días o 24 horas después) e instructions.
    // 201 | 400 | 403 | 404 | 409 (ruta sin completar, sin Verificador libre o ya hay una en curso)
    @POST("api/v1/final-demonstrations")
    suspend fun startDemonstration(@Body body: StartDemonstrationRequest): Response<FinalDemonstration>

    // Las demostraciones del Estudiante, la más reciente primero
    @GET("api/v1/final-demonstrations/me")
    suspend fun getMyDemonstrations(): Response<List<FinalDemonstration>>

    // Cancela una demostración en curso mientras no tenga video. 200 | 403 | 404 | 409
    @PATCH("api/v1/final-demonstrations/{id}/cancel")
    suspend fun cancelDemonstration(@Path("id") id: Int): Response<FinalDemonstration>

    // Sube (o reemplaza) el video en la parte "file": MP4, WebM o QuickTime, hasta 25 MB, solo hasta dueAt.
    // 200 estado VideoSubmitted | 400 | 403 | 404 | 409 (revisada, cancelada o plazo vencido) | 413 | 415 | 502
    @Multipart
    @POST("api/v1/final-demonstrations/{id}/video")
    suspend fun uploadDemonstrationVideo(
        @Path("id") id: Int,
        @Part file: MultipartBody.Part
    ): Response<FinalDemonstration>

}

val finalDemonstrationApi: FinalDemonstrationApi by lazy { RetrofitClient.create(FinalDemonstrationApi::class.java) }
