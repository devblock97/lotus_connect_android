package devblock.tech.lotus_connect_android.feature.auth.data.dto

import com.google.gson.annotations.SerializedName

data class RefreshTokenResponseDto(
    @SerializedName("accessToken") val accessToken: String? = null,
    @SerializedName("refreshToken") val refreshToken: String? = null
)
