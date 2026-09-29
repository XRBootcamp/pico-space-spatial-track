package uk.co.controlz.pico.museum.data.repository

import com.pico.spatial.core.math.EulerAngles
import uk.co.controlz.pico.museum.R
import uk.co.controlz.pico.museum.domain.model.Exhibit

object ExhibitRepository {
    val exhibits = listOf(
        Exhibit(
            "prime",
            R.string.exhibit_label_prime,
            R.string.exhibit_plaque_prime,
            R.string.exhibit_description_prime,
            R.drawable.exhibit_prime,
        ),
        Exhibit(
            "scooter",
            R.string.exhibit_label_scooter,
            R.string.exhibit_plaque_scooter,
            R.string.exhibit_description_scooter,
            R.drawable.exhibit_scooter,
        ),
        Exhibit(
            "gascan",
            R.string.exhibit_label_gascan,
            R.string.exhibit_plaque_gascan,
            R.string.exhibit_description_gascan,
            R.drawable.exhibit_gascan,
        ),
        Exhibit(
            "quencher",
            R.string.exhibit_label_quencher,
            R.string.exhibit_plaque_quencher,
            R.string.exhibit_description_quencher,
            R.drawable.exhibit_quencher,
        ),
        Exhibit(
            "cryptowallet",
            R.string.exhibit_label_cryptowallet,
            R.string.exhibit_plaque_cryptowallet,
            R.string.exhibit_description_cryptowallet,
            R.drawable.exhibit_cryptowallet,
            modelOrientation = EulerAngles(-90f, 180f, 0f),
        ),
        Exhibit(
            "qrcode",
            R.string.exhibit_label_qrcode,
            R.string.exhibit_plaque_qrcode,
            R.string.exhibit_description_qrcode,
            R.drawable.exhibit_qrcode,
            modelOrientation = EulerAngles(0f, 90f, 0f),
        ),
        Exhibit(
            "vacuum",
            R.string.exhibit_label_vacuum,
            R.string.exhibit_plaque_vacuum,
            R.string.exhibit_description_vacuum,
            R.drawable.exhibit_vacuum,
            modelOrientation = EulerAngles(0f, -90f, 0f),
        ),
        Exhibit(
            "rocket",
            R.string.exhibit_label_rocket,
            R.string.exhibit_plaque_rocket,
            R.string.exhibit_description_rocket,
            R.drawable.exhibit_rocket,
        ),
        Exhibit(
            "smartspeaker",
            R.string.exhibit_label_smartspeaker,
            R.string.exhibit_plaque_smartspeaker,
            R.string.exhibit_description_smartspeaker,
            R.drawable.exhibit_smartspeaker,
        ),
        Exhibit(
            "coffeepod",
            R.string.exhibit_label_coffeepod,
            R.string.exhibit_plaque_coffeepod,
            R.string.exhibit_description_coffeepod,
            R.drawable.exhibit_coffeepod,
            modelOrientation = EulerAngles(0f, -90f, 0f),
        ),
        Exhibit(
            "fidget",
            R.string.exhibit_label_fidget,
            R.string.exhibit_plaque_fidget,
            R.string.exhibit_description_fidget,
            R.drawable.exhibit_fidget,
            modelOrientation = EulerAngles(0f, 90f, 0f),
        ),
        Exhibit(
            "smartwatch",
            R.string.exhibit_label_smartwatch,
            R.string.exhibit_plaque_smartwatch,
            R.string.exhibit_description_smartwatch,
            R.drawable.exhibit_smartwatch,
            modelOrientation = EulerAngles(0f, -90f, 0f),
        ),
        Exhibit(
            "remote",
            R.string.exhibit_label_remote,
            R.string.exhibit_plaque_remote,
            R.string.exhibit_description_remote,
            R.drawable.exhibit_remote,
            modelOrientation = EulerAngles(0f, -90f, -90f),
        ),
        Exhibit(
            "doorbell",
            R.string.exhibit_label_doorbell,
            R.string.exhibit_plaque_doorbell,
            R.string.exhibit_description_doorbell,
            R.drawable.exhibit_doorbell,
            modelOrientation = EulerAngles(0f, -90f, 0f),
        ),
        Exhibit(
            "router",
            R.string.exhibit_label_router,
            R.string.exhibit_plaque_router,
            R.string.exhibit_description_router,
            R.drawable.exhibit_router,
            modelOrientation = EulerAngles(0f, -90f, 0f),
        ),
    )

    fun findById(id: String?): Exhibit? = exhibits.firstOrNull { it.id == id }
}