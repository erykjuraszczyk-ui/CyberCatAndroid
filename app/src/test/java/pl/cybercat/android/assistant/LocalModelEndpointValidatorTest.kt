package pl.cybercat.android.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalModelEndpointValidatorTest {

    @Test
    fun acceptsPrivateLanAndLoopbackOpenAiEndpoints() {
        assertTrue(LocalModelEndpointValidator.isAllowed("http://192.168.1.20:8080/v1/chat/completions"))
        assertTrue(LocalModelEndpointValidator.isAllowed("http://10.0.0.12/v1/chat/completions"))
        assertTrue(LocalModelEndpointValidator.isAllowed("http://172.20.1.5:1234/v1/chat/completions"))
        assertTrue(LocalModelEndpointValidator.isAllowed("http://127.0.0.1:8080/v1/chat/completions"))
        assertTrue(LocalModelEndpointValidator.isAllowed("http://localhost:8080/v1/chat/completions"))
    }

    @Test
    fun rejectsPublicHostsAndNonPrivateAddresses() {
        assertFalse(LocalModelEndpointValidator.isAllowed("https://example.com/v1/chat/completions"))
        assertFalse(LocalModelEndpointValidator.isAllowed("http://8.8.8.8:8080/v1/chat/completions"))
        assertFalse(LocalModelEndpointValidator.isAllowed("http://192.0.2.10:8080/v1/chat/completions"))
    }

    @Test
    fun rejectsUnexpectedPathsCredentialsAndQueryStrings() {
        assertFalse(LocalModelEndpointValidator.isAllowed("http://192.168.1.20:8080/api/chat"))
        assertFalse(LocalModelEndpointValidator.isAllowed("http://user:pass@192.168.1.20:8080/v1/chat/completions"))
        assertFalse(LocalModelEndpointValidator.isAllowed("http://192.168.1.20/v1/chat/completions?key=abc"))
        assertFalse(LocalModelEndpointValidator.isAllowed("http://192.168.1.20:8080/v1/chat/completions#fragment"))
    }

    @Test
    fun rejectsInvalidAndOversizedEndpoints() {
        assertFalse(LocalModelEndpointValidator.isAllowed(""))
        assertFalse(LocalModelEndpointValidator.isAllowed("http://999.1.1.1/v1/chat/completions"))
        assertFalse(LocalModelEndpointValidator.isAllowed("http://192.168.1.20:8080/"))
        assertFalse(LocalModelEndpointValidator.isAllowed("x".repeat(301)))
    }
}
