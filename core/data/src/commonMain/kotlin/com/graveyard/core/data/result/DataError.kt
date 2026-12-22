package com.graveyard.core.data.result

sealed interface DataError {
    data object Network : DataError

    data object Timeout : DataError

    data class Http(val statusCode: Int) : DataError

    data class Business(val retCode: String?, val retMsg: String?) : DataError

    data object Parsing : DataError

    data object Unknown : DataError
}

/** 未登录（200002）或登录已失效（200022）。写操作遇到时应引导重新登录。 */
fun DataError.requiresLogin(): Boolean = (this as? DataError.Business)?.retCode.let {
    it == NotLoggedInCode || it == SessionExpiredCode
}

/** 登录已失效（200022）。TokenRefresher 会清除会话，调用方需等待 AuthRepository 发布游客态。 */
fun DataError.isSessionExpired(): Boolean = (this as? DataError.Business)?.retCode == SessionExpiredCode

private const val NotLoggedInCode = "200002"
private const val SessionExpiredCode = "200022"
