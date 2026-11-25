package com.essai.Test.exception

/** iHela refused a call (success=false / HTTP error) or could not be reached. [code] is iHela's response_code when it answered. */
class IhelaException(message: String, cause: Throwable? = null, val code: String? = null) : RuntimeException(message, cause)
