package com.ifishy.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiseaseCatalogTest {

    @Test
    fun entries_matchModelOutputOrder() {
        assertEquals(
            listOf(
                "Penyakit Merah Bakteri",
                "Penyakit Bakteri - Aeromoniasis (Infeksi Aeromonas)",
                "Penyakit Insang Bakteri",
                "Penyakit Jamur - Saprolegniasis (Infeksi Kapang Air)",
                "Ikan Sehat",
                "Penyakit Parasit",
                "Penyakit Virus - Penyakit Ekor Putih"
            ),
            DiseaseCatalog.entries.map { it.name }
        )
    }

    @Test
    fun entries_haveMetadataForEveryClass() {
        DiseaseCatalog.entries.forEach { info ->
            assertTrue(info.cause.isNotBlank())
            assertTrue(info.treatment.isNotBlank())
            assertTrue(info.validation.isNotBlank())
        }
    }

    @Test
    fun toResponse_mapsPredictionToClassificationPayload() {
        val response = DiseaseCatalog.toResponse(4, 99.42f)

        assertEquals("Ikan Sehat", response.disease)
        assertEquals("99.42%", response.confidence)
        assertEquals("Tidak ada.", response.details.penyebab)
        assertEquals(
            "Tidak ada pengobatan yang diperlukan, lanjutkan perawatan normal.",
            response.details.rekomendasiPengobatan
        )
        assertEquals("Informasi ini aman dan pasti benar.", response.details.validasi)
    }
}
