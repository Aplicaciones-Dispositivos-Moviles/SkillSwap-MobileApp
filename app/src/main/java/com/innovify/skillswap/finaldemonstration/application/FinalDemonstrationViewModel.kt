package com.innovify.skillswap.finaldemonstration.application

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.innovify.skillswap.R
import com.innovify.skillswap.finaldemonstration.domain.FinalDemonstration
import com.innovify.skillswap.finaldemonstration.domain.MAX_VIDEO_BYTES
import com.innovify.skillswap.finaldemonstration.domain.StartDemonstrationRequest
import com.innovify.skillswap.finaldemonstration.infrastructure.finalDemonstrationApi
import com.innovify.skillswap.iam.infrastructure.iamApi
import com.innovify.skillswap.learningpath.application.LearningPathViewModel
import com.innovify.skillswap.shared.application.SessionAwareViewModel
import com.innovify.skillswap.shared.application.SessionStore
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import java.io.File

// finaldemonstration: the final demonstration of the current path and its video (US28 and US29). It belongs to
// the path on screen, so it receives the LearningPathViewModel.
class FinalDemonstrationViewModel(
    session: SessionStore,
    private val learningPath: LearningPathViewModel
) : SessionAwareViewModel(session) {

    // ------------------------------------------------ DEMOSTRACIÓN FINAL (US28 y US29)
    // La demostración vigente de la ruta actual (null si no hay ninguna activa)
    var demonstration: FinalDemonstration? by mutableStateOf(null)

    // id que llega en el push (FinalDemonstrationApproved o Rejected); la pantalla lo usa una vez
    var selectedDemonstrationId: Int? = null

    // Public username of the assigned Verificador (null until it loads or if it cannot be read)
    var verifierUsername: String? by mutableStateOf(null)

    // Reads the public profile of the Verificador; a failure only leaves the generic "Assigned" label
    suspend fun loadVerifierUsername(verifierUserId: Int) {
        verifierUsername = try {
            iamApi.getPublicUser(verifierUserId).body()?.username
        } catch (e: Exception) {
            null
        }
    }

    // Carga las demostraciones del Estudiante y se queda con la del push o, si no, la de la ruta actual
    suspend fun loadDemonstration(): Boolean {
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.demo_error_offline)
            return false
        }
        return try {
            val response = finalDemonstrationApi.getMyDemonstrations()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val wanted = selectedDemonstrationId
                selectedDemonstrationId = null
                demonstration = body.firstOrNull { it.id == wanted }
                    ?: body.firstOrNull { it.learningPathId == learningPath.path?.id && it.status != "Cancelled" }
                true
            } else {
                errorMessage = messageFrom(response, text(R.string.demo_error_load_code, response.code()))
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // "Iniciar": la demostración empieza ahora y el plazo (dueAt) corre desde este momento
    suspend fun startDemonstration(modality: String): Boolean {
        val pathId = learningPath.path?.id
        if (pathId == null) {
            errorMessage = text(R.string.demo_error_needs_path)
            return false
        }
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.demo_start_offline)
            return false
        }
        return demonstrationCall {
            finalDemonstrationApi.startDemonstration(StartDemonstrationRequest(pathId, modality))
        }
    }

    suspend fun cancelDemonstration(): Boolean {
        val id = demonstration?.id ?: return false
        val ok = demonstrationCall { finalDemonstrationApi.cancelDemonstration(id) }
        if (ok) demonstration = null // cancelada: la ruta queda libre para iniciar otra
        return ok
    }

    // Sube (o reemplaza) el video grabado. true si el backend lo recibió (estado VideoSubmitted).
    suspend fun uploadDemonstrationVideo(file: File): Boolean {
        val id = demonstration?.id
        if (id == null) {
            errorMessage = text(R.string.demo_error_start_first)
            return false
        }
        if (demonstration?.canUploadVideo() == false && demonstration?.timeLeft()?.isZero == true) {
            errorMessage = text(R.string.demo_error_deadline_passed)
            return false
        }
        if (!connectivity.isOnline) {
            errorMessage = text(R.string.demo_error_video_offline)
            return false
        }
        if (!file.exists() || file.length() == 0L) {
            errorMessage = text(R.string.demo_error_video_missing)
            return false
        }
        if (file.length() > MAX_VIDEO_BYTES) {
            errorMessage = text(R.string.demo_error_video_too_large)
            return false
        }
        return try {
            val body = RequestBody.create(MediaType.parse("video/mp4"), file)
            val part = MultipartBody.Part.createFormData("file", file.name, body)
            val response = finalDemonstrationApi.uploadDemonstrationVideo(id, part)
            val result = response.body()
            if (response.isSuccessful && result != null) {
                demonstration = result
                true
            } else {
                errorMessage = when (response.code()) {
                    403 -> text(R.string.demo_error_not_yours)
                    409 -> messageFrom(
                        response,
                        text(
                            if (demonstration?.timeLeft()?.isZero == true) R.string.demo_error_deadline_passed
                            else R.string.demo_error_already_reviewed
                        )
                    )
                    413 -> text(R.string.demo_error_video_too_large)
                    415 -> text(R.string.demo_error_video_type)
                    502 -> text(R.string.demo_error_video_storage)
                    else -> messageFrom(response, text(R.string.demo_error_video_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }

    // Ejecuta una acción sobre la demostración y deja en demonstration la respuesta del backend
    private suspend fun demonstrationCall(call: suspend () -> Response<FinalDemonstration>): Boolean {
        return try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                demonstration = body
                true
            } else {
                errorMessage = when (response.code()) {
                    400 -> messageFrom(response, text(R.string.demo_error_invalid))
                    403 -> text(R.string.demo_error_not_yours)
                    404 -> messageFrom(response, text(R.string.demo_error_not_found))
                    else -> messageFrom(response, text(R.string.demo_error_action_code, response.code()))
                }
                false
            }
        } catch (e: Exception) {
            errorMessage = text(R.string.error_server_unreachable)
            false
        }
    }
}
