package com.essai.Test

import com.essai.Test.dto.RegisterRequest
import com.essai.Test.exception.GlobalExceptionHandler
import com.essai.Test.exception.IhelaException
import jakarta.validation.Valid
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

class GlobalExceptionHandlerTest {
    @RestController
    class Boom {
        @PostMapping("/valid") fun valid(@Valid @RequestBody req: RegisterRequest) = "ok"
        @GetMapping("/ihela") fun ihela(): String = throw IhelaException("down")
        @GetMapping("/crash") fun crash(): String = throw IllegalStateException("secret internals")
    }

    private val mvc = MockMvcBuilders.standaloneSetup(Boom())
        .setControllerAdvice(GlobalExceptionHandler())
        .setValidator(LocalValidatorFactoryBean().apply { afterPropertiesSet() })
        .build()

    @Test
    fun `validation errors list each bad field`() {
        mvc.perform(post("/valid").contentType(MediaType.APPLICATION_JSON).content("""{"name":"A","phone":"123","password":"short"}"""))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.errors.phone").exists())
            .andExpect(jsonPath("$.errors.password").exists())
    }

    @Test
    fun `ihela failure is a 502`() {
        mvc.perform(get("/ihela")).andExpect(status().isBadGateway).andExpect(jsonPath("$.status").value(502))
    }

    @Test
    fun `unexpected errors hide internals`() {
        mvc.perform(get("/crash")).andExpect(status().isInternalServerError)
            .andExpect(jsonPath("$.detail").value("Something went wrong"))
    }
}
