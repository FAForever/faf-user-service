package com.faforever.userservice.ui.security

import com.vaadin.flow.internal.CurrentInstance
import com.vaadin.flow.server.ServiceInitEvent
import com.vaadin.flow.server.VaadinRequest
import com.vaadin.flow.server.VaadinRequestInterceptor
import com.vaadin.flow.server.VaadinService
import com.vaadin.flow.server.VaadinServletRequest
import com.vaadin.flow.server.VaadinServletService
import jakarta.servlet.http.HttpServletRequest
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.notNullValue
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.lang.ref.WeakReference
import java.lang.reflect.Proxy

class UcpNavigationAccessControlInitializerTest {

    @AfterEach
    fun clearCurrentInstances() = CurrentInstance.clearAll()

    @Test
    fun currentRequestSurvivesGarbageCollection() {
        val interceptor = registeredInterceptor()

        // No mocks here: Mockito would keep the wrapped request alive by remembering the invocations
        val service = object : VaadinServletService(null, null) {}
        val request = VaadinServletRequest(httpRequestWithAttributes(), service)

        interceptor.requestStart(request, null)
        forceGarbageCollection()

        assertThat(VaadinRequest.getCurrent(), notNullValue())
    }

    private fun httpRequestWithAttributes(): HttpServletRequest {
        val attributes = mutableMapOf<String, Any?>()
        return Proxy.newProxyInstance(
            javaClass.classLoader,
            arrayOf(HttpServletRequest::class.java),
        ) { _, method, args ->
            when (method.name) {
                "setAttribute" -> {
                    attributes[args[0] as String] = args[1]
                    null
                }
                "getAttribute" -> attributes[args[0] as String]
                else -> null
            }
        } as HttpServletRequest
    }

    private fun registeredInterceptor(): VaadinRequestInterceptor {
        val vaadinService = mock<VaadinService>()
        val event = mock<ServiceInitEvent>()
        whenever(event.source).thenReturn(vaadinService)
        UcpNavigationAccessControlInitializer().serviceInit(event)
        return argumentCaptor<VaadinRequestInterceptor>().run {
            verify(event).addVaadinRequestInterceptor(capture())
            firstValue
        }
    }

    private fun forceGarbageCollection() {
        val probe = WeakReference(Any())
        repeat(50) {
            System.gc()
            if (probe.get() == null) return
            Thread.sleep(10)
        }
        error("Garbage collection did not run")
    }
}
