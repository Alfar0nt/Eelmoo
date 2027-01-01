package id.eelmoo.app.ui.legal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegalAcceptanceTest {
    @Test
    fun documentsExposeDistinctTitleAndBodyResources() {
        val docs = LegalDocument.entries
        assertEquals(2, docs.size)

        val titles = docs.map { legalTitleRes(it) }
        val bodies = docs.map { legalBodyRes(it) }

        assertEquals(docs.size, titles.distinct().size)
        assertEquals(docs.size, bodies.distinct().size)
        assertEquals(docs.size, docs.map { it.route }.distinct().size)
        assertNotEquals(titles, bodies)
    }

    @Test
    fun routesRoundTrip() {
        LegalDocument.entries.forEach { doc ->
            assertEquals(doc, legalDocumentFromRoute(doc.route))
        }
        assertNull(legalDocumentFromRoute("unknown"))
        assertNull(legalDocumentFromRoute(null))
    }
}
